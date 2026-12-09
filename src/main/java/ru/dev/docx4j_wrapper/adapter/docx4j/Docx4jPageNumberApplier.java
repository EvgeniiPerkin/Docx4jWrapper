package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.math.BigInteger;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.xml.bind.JAXBElement;

import org.docx4j.XmlUtils;

import org.docx4j.jaxb.Context;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.relationships.Relationship;
import org.docx4j.wml.CTPageNumber;
import org.docx4j.wml.CTRel;
import org.docx4j.wml.FldChar;
import org.docx4j.wml.FooterReference;
import org.docx4j.wml.HdrFtrRef;
import org.docx4j.wml.HeaderReference;
import org.docx4j.wml.Jc;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.NumberFormat;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.R;
import org.docx4j.wml.SectPr;
import org.docx4j.wml.STFldCharType;
import org.docx4j.wml.Text;

import ru.dev.docx4j_wrapper.settings.PageNumberSettings;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberPosition;

/**
 * Применение нумерации страниц к секции.
 *
 * <p>Преобразует модель {@link PageNumberSettings} в два элемента:
 * {@code w:pgNumType} внутри {@code w:sectPr} (формат и начальный номер)
 * и поле {@code PAGE} в колонтитуле или подвале (отображение номера).</p>
 *
 * <p>Формат нумерации преобразуется через {@code NumberFormat.fromValue(...)},
 * начальный номер — в {@code BigInteger}.</p>
 */
public class Docx4jPageNumberApplier {

    private final Docx4jHeaderFooterPartFactory partFactory;

    public Docx4jPageNumberApplier() {
        this.partFactory = new Docx4jHeaderFooterPartFactory();
    }

    /**
     * Применяет формат и начальный номер нумерации страниц к SectPr.
     *
     * <p>Если нумерация отключена ({@code enabled == false}), SectPr не
     * изменяется. Если SectPr уже содержит {@code w:pgNumType}, он
     * заменяется значениями модели целиком. Остальные свойства SectPr
     * не затрагиваются.</p>
     */
    public void applyPgNumType(PageNumberSettings settings, SectPr sectPr) {
        Objects.requireNonNull(settings, "PageNumberSettings must not be null");
        Objects.requireNonNull(sectPr, "SectPr must not be null");

        if (!settings.isEnabled()) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        CTPageNumber pgNumType = factory.createCTPageNumber();
        pgNumType.setFmt(NumberFormat.fromValue(settings.getFormat().getValue()));
        pgNumType.setStart(BigInteger.valueOf(settings.getStartFrom()));

        sectPr.setPgNumType(pgNumType);
    }

    /**
     * Синхронизирует отображение номера страницы (поле {@code PAGE})
     * с моделью {@link PageNumberSettings}.
     *
     * <p>После вызова в документе гарантируется ровно одно поле {@code PAGE}
     * в каждом собственном варианте (DEFAULT, FIRST, EVEN) части, заданной
     * {@link PageNumberSettings#getPosition()} (значения {@code HEADER_*} —
     * колонтитул, {@code FOOTER_*} — подвал), с выравниванием, соответствующим
     * позиции. Обработка затрагивает только части, на которые ссылается
     * собственный {@code SectPr} секции; наследуемые части предыдущих секций
     * не изменяются.</p>
     *
     * <p>Синхронизация выполняется так:</p>
     * <ul>
     *   <li>из всех собственных вариантов «другой» позиции (не той, что задана
     *       {@code position}) все поля {@code PAGE} удаляются;</li>
     *   <li>в каждом собственном варианте целевой позиции: если поле уже есть —
     *       его выравнивание обновляется in-place (тот же инстанс абзаца, другие
     *       свойства не затрагиваются), если полей несколько — сохраняется первое,
     *       остальные удаляются; если поля нет — создаётся новое с нужным
     *       выравниванием.</li>
     * </ul>
     *
     * <p>Отсутствующие FIRST/EVEN-части не создаются: если в {@code SectPr}
     * нет ссылки на FIRST или EVEN вариант, соответствующая часть не
     * создаётся и не синхронизируется. DEFAULT-часть создаётся, если отсутствует.</p>
     *
     * <p>Поиск поля идёт по инструкции {@code w:instrText} со значением
     * {@code PAGE} (без учёта пробелов), а не по обычному тексту {@code w:t}.
     * Обычный текст {@code PAGE} полем не считается. Пользовательские абзацы
     * (не являющиеся полем {@code PAGE}) не удаляются и не изменяются.</p>
     *
     * <p>Если нумерация отключена ({@code enabled == false}), поля {@code PAGE}
     * удаляются из всех собственных вариантов обеих позиций (колонтитула и
     * подвала). Элемент {@code w:pgNumType} в {@code SectPr} не затрагивается —
     * он управляется отдельно методом {@link #applyPgNumType}.</p>
     *
     * @param settings         модель нумерации страниц; не может быть {@code null}
     * @param mainDocumentPart основная часть документа; не может быть {@code null}
     * @param sectPr           свойства секции; не может быть {@code null}
     * @throws NullPointerException если любой аргумент равен {@code null}
     */
    public void applyPageNumberField(
            PageNumberSettings settings,
            MainDocumentPart mainDocumentPart,
            SectPr sectPr) {

        Objects.requireNonNull(settings, "PageNumberSettings must not be null");
        Objects.requireNonNull(mainDocumentPart, "MainDocumentPart must not be null");
        Objects.requireNonNull(sectPr, "SectPr must not be null");

        if (!settings.isEnabled()) {
            removePageFieldsFromAllOwnParts(mainDocumentPart, sectPr);
            return;
        }

        PageNumberPosition position = Objects.requireNonNull(
                settings.getPosition(),
                "PageNumberPosition must not be null");

        boolean targetIsHeader = isHeaderPosition(position);

        if (targetIsHeader) {
            // Создаём DEFAULT-колонтитул, если отсутствует.
            getOrCreateDefaultHeaderPart(mainDocumentPart, sectPr);
            // Синхронизируем PAGE во всех собственных колонтитулах.
            for (HeaderPart part : findOwnHeaderParts(mainDocumentPart, sectPr)) {
                syncPageFieldInPart(part.getJaxbElement().getContent(), position);
            }
            // Удаляем PAGE из всех собственных подвалов.
            for (FooterPart part : findOwnFooterParts(mainDocumentPart, sectPr)) {
                removePageFieldParagraphs(part.getJaxbElement().getContent());
            }
        } else {
            // Создаём DEFAULT-подвал, если отсутствует.
            getOrCreateDefaultFooterPart(mainDocumentPart, sectPr);
            // Синхронизируем PAGE во всех собственных подвалах.
            for (FooterPart part : findOwnFooterParts(mainDocumentPart, sectPr)) {
                syncPageFieldInPart(part.getJaxbElement().getContent(), position);
            }
            // Удаляем PAGE из всех собственных колонтитулов.
            for (HeaderPart part : findOwnHeaderParts(mainDocumentPart, sectPr)) {
                removePageFieldParagraphs(part.getJaxbElement().getContent());
            }
        }
    }

    /**
     * Синхронизирует содержимое целевой части: в ней должно быть ровно одно
     * поле {@code PAGE} с выравниванием, соответствующим позиции.
     *
     * <p>Если полей нет — создаётся новое. Если есть одно или несколько —
     * сохраняется первое (его выравнивание обновляется in-place), остальные
     * удаляются. Пользовательские абзацы не затрагиваются.</p>
     *
     * @param content  содержимое части ({@code w:hdr} или {@code w:ftr})
     * @param position позиция нумерации (определяет выравнивание абзаца)
     */
    private void syncPageFieldInPart(List<Object> content, PageNumberPosition position) {
        List<P> fieldParagraphs = findPageFieldParagraphs(content);

        if (fieldParagraphs.isEmpty()) {
            P fieldParagraph = createPageNumberFieldParagraph();
            applyAlignment(fieldParagraph, position);
            content.add(fieldParagraph);
            return;
        }

        // Сохраняем первое поле, обновляем его выравнивание in-place.
        P kept = fieldParagraphs.get(0);
        applyAlignment(kept, position);

        // Удаляем остальные поля.
        for (int i = 1; i < fieldParagraphs.size(); i++) {
            content.remove(fieldParagraphs.get(i));
        }
    }

    /**
     * Удаляет из содержимого части все абзацы с полем {@code PAGE}.
     *
     * <p>Пользовательские абзацы (не являющиеся полем {@code PAGE})
     * не удаляются.</p>
     *
     * @param content содержимое части ({@code w:hdr} или {@code w:ftr})
     */
    private void removePageFieldParagraphs(List<Object> content) {
        for (P paragraph : findPageFieldParagraphs(content)) {
            content.remove(paragraph);
        }
    }

    /**
     * Возвращает все собственные части колонтитула, на которые ссылается
     * {@code SectPr} секции (DEFAULT, FIRST, EVEN — все, что есть).
     *
     * <p>Наследуемые ссылки предыдущих секций не учитываются: обрабатываются
     * только ссылки, присутствующие в собственном {@code SectPr}.</p>
     *
     * @param mainDocumentPart основная часть документа
     * @param sectPr           свойства секции
     * @return список собственных частей колонтитула (может быть пустым)
     */
    private List<HeaderPart> findOwnHeaderParts(
            MainDocumentPart mainDocumentPart,
            SectPr sectPr) {
        List<HeaderPart> parts = new ArrayList<>();
        for (Object ref : sectPr.getEGHdrFtrReferences()) {
            if (ref instanceof HeaderReference hr) {
                Part part = resolveReference(mainDocumentPart, hr.getId());
                if (part instanceof HeaderPart headerPart) {
                    parts.add(headerPart);
                }
            }
        }
        return parts;
    }

    /**
     * Возвращает все собственные части подвала, на которые ссылается
     * {@code SectPr} секции (DEFAULT, FIRST, EVEN — все, что есть).
     *
     * <p>Наследуемые ссылки предыдущих секций не учитываются: обрабатываются
     * только ссылки, присутствующие в собственном {@code SectPr}.</p>
     *
     * @param mainDocumentPart основная часть документа
     * @param sectPr           свойства секции
     * @return список собственных частей подвала (может быть пустым)
     */
    private List<FooterPart> findOwnFooterParts(
            MainDocumentPart mainDocumentPart,
            SectPr sectPr) {
        List<FooterPart> parts = new ArrayList<>();
        for (Object ref : sectPr.getEGHdrFtrReferences()) {
            if (ref instanceof FooterReference fr) {
                Part part = resolveReference(mainDocumentPart, fr.getId());
                if (part instanceof FooterPart footerPart) {
                    parts.add(footerPart);
                }
            }
        }
        return parts;
    }

    /**
     * Удаляет поля {@code PAGE} из всех собственных частей обеих позиций
     * (колонтитула и подвала), если они существуют.
     */
    private void removePageFieldsFromAllOwnParts(
            MainDocumentPart mainDocumentPart,
            SectPr sectPr) {
        for (HeaderPart part : findOwnHeaderParts(mainDocumentPart, sectPr)) {
            removePageFieldParagraphs(part.getJaxbElement().getContent());
        }
        for (FooterPart part : findOwnFooterParts(mainDocumentPart, sectPr)) {
            removePageFieldParagraphs(part.getJaxbElement().getContent());
        }
    }

    /**
     * Находит все абзацы с полем {@code PAGE} в содержимом части, в порядке
     * их следования.
     *
     * <p>Поиск идёт по инструкции поля: элементу {@code w:instrText} со
     * значением {@code PAGE} (без учёта пробелов). Обычный текст {@code PAGE}
     * в элементе {@code w:t} полем не считается.</p>
     *
     * @param content содержимое части ({@code w:hdr} или {@code w:ftr})
     * @return список абзацев с полем {@code PAGE} (может быть пустым)
     */
    private List<P> findPageFieldParagraphs(List<Object> content) {
        List<P> result = new ArrayList<>();
        for (Object element : content) {
            Object unwrapped = XmlUtils.unwrap(element);
            if (unwrapped instanceof P paragraph && paragraphHasPageField(paragraph)) {
                result.add(paragraph);
            }
        }
        return result;
    }

    /**
     * Проверяет, содержит ли абзац run с инструкцией поля {@code PAGE}.
     */
    private boolean paragraphHasPageField(P paragraph) {
        for (Object element : paragraph.getContent()) {
            Object unwrapped = XmlUtils.unwrap(element);
            if (unwrapped instanceof R run && runHasPageFieldInstruction(run)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Проверяет, содержит ли run инструкцию поля {@code PAGE}.
     *
     * <p>Инструкция поля — это элемент {@code w:instrText} (в модели docx4j
     * — {@code JAXBElement} с именем {@code instrText}), а не обычный текст
     * {@code w:t}. Поэтому абзац с текстом {@code "PAGE"} без поля не
     * распознаётся как поле.</p>
     */
    private boolean runHasPageFieldInstruction(R run) {
        for (Object element : run.getContent()) {
            if (element instanceof JAXBElement<?> jaxbElement
                    && jaxbElement.getName() != null
                    && "instrText".equals(jaxbElement.getName().getLocalPart())
                    && jaxbElement.getValue() instanceof Text text
                    && text.getValue() != null
                    && "PAGE".equals(text.getValue().trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Определяет, является ли позиция позицией колонтитула.
     */
    private boolean isHeaderPosition(PageNumberPosition position) {
        return position == PageNumberPosition.HEADER_LEFT
                || position == PageNumberPosition.HEADER_CENTER
                || position == PageNumberPosition.HEADER_RIGHT;
    }

    /**
     * Возвращает существующую DEFAULT-часть колонтитула или создаёт новую.
     */
    private HeaderPart getOrCreateDefaultHeaderPart(
            MainDocumentPart mainDocumentPart,
            SectPr sectPr) {

        HeaderReference existing = findDefaultReference(sectPr, HeaderReference.class);
        if (existing != null) {
            Part part = resolveReference(mainDocumentPart, existing.getId());
            if (part instanceof HeaderPart headerPart) {
                return headerPart;
            }
            throw new IllegalStateException(
                    "Ссылка на колонтитул указывает на часть другого типа: "
                            + existing.getId());
        }

        PartName partName = partFactory.nextAvailableHeaderPartName(mainDocumentPart);
        HeaderPart part = partFactory.createHeaderPart(partName);
        partFactory.addHeaderPart(mainDocumentPart, part, sectPr, HdrFtrRef.DEFAULT);
        return part;
    }

    /**
     * Возвращает существующую DEFAULT-часть подвала или создаёт новую.
     */
    private FooterPart getOrCreateDefaultFooterPart(
            MainDocumentPart mainDocumentPart,
            SectPr sectPr) {

        FooterReference existing = findDefaultReference(sectPr, FooterReference.class);
        if (existing != null) {
            Part part = resolveReference(mainDocumentPart, existing.getId());
            if (part instanceof FooterPart footerPart) {
                return footerPart;
            }
            throw new IllegalStateException(
                    "Ссылка на подвал указывает на часть другого типа: "
                            + existing.getId());
        }

        PartName partName = partFactory.nextAvailableFooterPartName(mainDocumentPart);
        FooterPart part = partFactory.createFooterPart(partName);
        partFactory.addFooterPart(mainDocumentPart, part, sectPr, HdrFtrRef.DEFAULT);
        return part;
    }

    /**
     * Ищет DEFAULT-ссылку заданного типа в {@code SectPr}.
     *
     * @param sectPr           свойства секции
     * @param referenceClass   класс ссылки ({@code HeaderReference} или {@code FooterReference})
     * @return найденная ссылка или {@code null}, если отсутствует
     */
    private <T extends CTRel> T findDefaultReference(
            SectPr sectPr,
            Class<T> referenceClass) {

        return sectPr.getEGHdrFtrReferences().stream()
                .filter(referenceClass::isInstance)
                .map(referenceClass::cast)
                .filter(this::isDefaultReference)
                .findFirst()
                .orElse(null);
    }

    /**
     * Определяет, является ли ссылка ссылкой DEFAULT-типа.
     */
    private boolean isDefaultReference(CTRel rel) {
        if (rel instanceof HeaderReference hr) {
            return HdrFtrRef.DEFAULT == hr.getType();
        }
        if (rel instanceof FooterReference fr) {
            return HdrFtrRef.DEFAULT == fr.getType();
        }
        return false;
    }

    /**
     * Разрешает идентификатор relationship в часть пакета.
     */
    private Part resolveReference(MainDocumentPart mainDocumentPart, String refId) {
        Relationship rel = mainDocumentPart.getRelationshipsPart()
                .getRelationshipByID(refId);
        if (rel == null) {
            throw new IllegalStateException(
                    "Relationship not found for id: " + refId);
        }
        try {
            URI base = mainDocumentPart.getPartName().getURI();
            URI target = base.resolve(rel.getTarget());
            PartName partName = new PartName(target, true);
            return mainDocumentPart.getPackage().getParts().get(partName);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to resolve part for id: " + refId, e);
        }
    }

    /**
     * Создаёт абзац с полем {@code PAGE}.
     *
     * <p>Структура поля: {@code w:fldChar(BEGIN)} → {@code w:instrText(" PAGE ")}
     * → {@code w:fldChar(SEPARATE)} → {@code w:t("1")} → {@code w:fldChar(END)}.
     * Кэшированный результат {@code "1"} задаёт начальное отображаемое значение
     * до пересчёта поля Word.</p>
     */
    private P createPageNumberFieldParagraph() {
        ObjectFactory factory = Context.getWmlObjectFactory();

        P paragraph = factory.createP();

        R run = factory.createR();
        run.getContent().add(createFldChar(factory, STFldCharType.BEGIN));
        run.getContent().add(createInstrText(factory, " PAGE "));
        run.getContent().add(createFldChar(factory, STFldCharType.SEPARATE));
        run.getContent().add(createCachedResult(factory, "1"));
        run.getContent().add(createFldChar(factory, STFldCharType.END));

        paragraph.getContent().add(run);
        return paragraph;
    }

    /**
     * Создаёт элемент {@code w:fldChar} заданного типа.
     */
    private FldChar createFldChar(ObjectFactory factory, STFldCharType type) {
        FldChar fldChar = factory.createFldChar();
        fldChar.setFldCharType(type);
        return fldChar;
    }

    /**
     * Создаёт элемент {@code w:instrText} с заданной инструкцией поля.
     *
     * <p>Устанавливается {@code xml:space="preserve"}, чтобы сохранить
     * пробелы в инструкции.</p>
     */
    private JAXBElement<Text> createInstrText(ObjectFactory factory, String instruction) {
        Text text = factory.createText();
        text.setValue(instruction);
        text.setSpace("preserve");
        return factory.createRInstrText(text);
    }

    /**
     * Создаёт кэшированный результат поля ({@code w:t}) с заданным значением.
     *
     * <p>Задаёт начальное отображаемое значение до пересчёта поля Word.</p>
     */
    private JAXBElement<Text> createCachedResult(ObjectFactory factory, String value) {
        Text text = factory.createText();
        text.setValue(value);
        text.setSpace("preserve");
        return factory.createRT(text);
    }

    /**
     * Устанавливает выравнивание абзаца с полем {@code PAGE} in-place.
     *
     * <p>Выравнивание определяется по {@link PageNumberPosition}:
     * {@code *_LEFT} → {@code LEFT}, {@code *_CENTER} → {@code CENTER},
     * {@code *_RIGHT} → {@code RIGHT}.</p>
     *
     * <p>Обновляется только {@code w:jc}: существующий {@code w:pPr} и его
     * остальные свойства (межстрочный интервал, отступы и т.п.) сохраняются.
     * Если {@code w:pPr} или {@code w:jc} отсутствуют — создаются.</p>
     */
    private void applyAlignment(P paragraph, PageNumberPosition position) {
        ObjectFactory factory = Context.getWmlObjectFactory();

        PPr pPr = paragraph.getPPr();
        if (pPr == null) {
            pPr = factory.createPPr();
            paragraph.setPPr(pPr);
        }

        Jc jc = pPr.getJc();
        if (jc == null) {
            jc = factory.createJc();
            pPr.setJc(jc);
        }
        jc.setVal(toJcEnumeration(position));
    }

    /**
     * Преобразует {@link PageNumberPosition} в {@link JcEnumeration}.
     */
    private JcEnumeration toJcEnumeration(PageNumberPosition position) {
        return switch (position) {
            case FOOTER_LEFT, HEADER_LEFT -> JcEnumeration.LEFT;
            case FOOTER_CENTER, HEADER_CENTER -> JcEnumeration.CENTER;
            case FOOTER_RIGHT, HEADER_RIGHT -> JcEnumeration.RIGHT;
        };
    }
}
