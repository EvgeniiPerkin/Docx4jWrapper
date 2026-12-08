package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.math.BigInteger;
import java.net.URI;
import java.util.Objects;

import jakarta.xml.bind.JAXBElement;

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
     * Вставляет поле {@code PAGE} в колонтитул или подвал секции.
     *
     * <p>Часть определяется по {@link PageNumberSettings#getPosition()}:
     * значения {@code HEADER_*} — в колонтитул, {@code FOOTER_*} — в подвал.
     * Используется только DEFAULT-вариант части; наследование
     * FIRST/EVEN-вариантов не учитывается.</p>
     *
     * <p>Если DEFAULT-часть уже существует (есть ссылка в {@code SectPr}),
     * поле добавляется в конец её содержимого. Если части нет — создаётся
     * новая часть, регистрируется в пакете и добавляется ссылка DEFAULT-типа.
     * Существующие абзацы не удаляются и не изменяются.</p>
     *
     * <p>Если нумерация отключена ({@code enabled == false}), метод ничего
     * не делает.</p>
     *
     * <p>Выравнивание абзаца с полем не устанавливается — это отдельная
     * итерация.</p>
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
            return;
        }

        PageNumberPosition position = Objects.requireNonNull(
                settings.getPosition(),
                "PageNumberPosition must not be null");

        P fieldParagraph = createPageNumberFieldParagraph();
        applyAlignment(fieldParagraph, position);

        if (isHeaderPosition(position)) {
            HeaderPart part = getOrCreateDefaultHeaderPart(mainDocumentPart, sectPr);
            part.getJaxbElement().getContent().add(fieldParagraph);
        } else {
            FooterPart part = getOrCreateDefaultFooterPart(mainDocumentPart, sectPr);
            part.getJaxbElement().getContent().add(fieldParagraph);
        }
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
     * Устанавливает выравнивание абзаца с полем {@code PAGE}.
     *
     * <p>Выравнивание определяется по {@link PageNumberPosition}:
     * {@code *_LEFT} → {@code LEFT}, {@code *_CENTER} → {@code CENTER},
     * {@code *_RIGHT} → {@code RIGHT}.</p>
     */
    private void applyAlignment(P paragraph, PageNumberPosition position) {
        ObjectFactory factory = Context.getWmlObjectFactory();

        PPr pPr = factory.createPPr();
        Jc jc = factory.createJc();
        jc.setVal(toJcEnumeration(position));
        pPr.setJc(jc);
        paragraph.setPPr(pPr);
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
