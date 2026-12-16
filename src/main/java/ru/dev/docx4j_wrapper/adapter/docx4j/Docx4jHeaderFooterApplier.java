package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.List;
import java.util.Objects;

import org.docx4j.openpackaging.exceptions.InvalidFormatException;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.DocumentSettingsPart;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.CTSettings;
import org.docx4j.wml.HdrFtrRef;
import org.docx4j.wml.SectPr;

import ru.dev.docx4j_wrapper.content.ContentBlock;
import ru.dev.docx4j_wrapper.content.FooterContent;
import ru.dev.docx4j_wrapper.content.HeaderContent;
import ru.dev.docx4j_wrapper.content.HeaderFooterContent;

/**
 * Применяет содержимое колонтитулов и подвалов к секции документа.
 *
 * <p>Отвечает за обработку {@code HeaderFooterContent}: выбор
 * FIRST/DEFAULT/EVEN вариантов, наполнение частей блоками содержимого
 * и установку {@code titlePg}/{@code evenAndOddHeaders}. Инфраструктурная
 * часть — создание частей, назначение {@code PartName}, регистрация в пакете,
 * создание relationship и добавление ссылок в {@code SectPr} — делегируется
 * {@link Docx4jHeaderFooterPartFactory}.</p>
 */
public final class Docx4jHeaderFooterApplier {

    private final Docx4jContentApplier contentApplier;
    private final Docx4jHeaderFooterPartFactory partFactory;

    /**
     * Legacy-путь без контекста документа.
     *
     * <p>Ограничения (унаследованы от {@link Docx4jContentApplier} без
     * контекста): проверка ссылок на стили отключена, изображения в
     * колонтитулах не поддерживаются, нумерация не применяется.</p>
     *
     * @deprecated используйте конструктор с
     *         {@link Docx4jContentApplier}, собранным для документа,
     *         или сборку через {@link Docx4jDocumentWiring}; конструктор
     *         оставлен только для обратной совместимости.
     */
    @Deprecated
    public Docx4jHeaderFooterApplier() {
        this(new Docx4jContentApplier());
    }

    /**
     * Создаёт applier с заданным content-applier'ом.
     *
     * @param contentApplier applier содержимого; должен быть создан
     *        через {@link Docx4jContentApplier#Docx4jContentApplier(
     *        ru.dev.docx4j_wrapper.core.DocumentContext, java.util.Set)},
     *        чтобы стили абзацев проходили проверку по реестру документа
     *        и работали изображения (счётчик id общий для документа)
     */
    public Docx4jHeaderFooterApplier(Docx4jContentApplier contentApplier) {
        this.contentApplier = Objects.requireNonNull(
            contentApplier, "ContentApplier must not be null");
        this.partFactory = new Docx4jHeaderFooterPartFactory();
    }

    /**
     * Создаёт {@link HeaderPart} и заполняет его блоками содержимого.
     *
     * @param content    содержимое колонтитула; блоки добавляются в порядке
     *                   списка
     * @param partName   имя части (например, {@code /word/header1.xml})
     * @return созданная и заполненная часть колонтитула
     */
    public HeaderPart createHeaderPart(
            HeaderContent content,
            PartName partName) {

        Objects.requireNonNull(content, "HeaderContent must not be null");
        Objects.requireNonNull(partName, "PartName must not be null");

        HeaderPart part = partFactory.createHeaderPart(partName);
        // Изображения колонтитула должны получить relationship
        // в самом HeaderPart, а не в MainDocumentPart.
        fillContent(part.getJaxbElement().getContent(),
                content.getBlocks(), part);
        return part;
    }

    /**
     * Создаёт {@link FooterPart} и заполняет его блоками содержимого.
     *
     * @param content    содержимое подвала; блоки добавляются в порядке
     *                   списка
     * @param partName   имя части (например, {@code /word/footer1.xml})
     * @return созданная и заполненная часть подвала
     */
    public FooterPart createFooterPart(
            FooterContent content,
            PartName partName) {

        Objects.requireNonNull(content, "FooterContent must not be null");
        Objects.requireNonNull(partName, "PartName must not be null");

        FooterPart part = partFactory.createFooterPart(partName);
        // Изображения подвала — relationship в самом FooterPart.
        fillContent(part.getJaxbElement().getContent(),
                content.getBlocks(), part);
        return part;
    }

    /**
     * Применяет набор колонтитулов и подвалов к секции документа.
     *
     * <p>Для каждого заданного (не {@code null}) варианта создаётся
     * соответствующая часть, добавляется в {@link MainDocumentPart}
     * через relationship, а ссылка на неё ({@code HeaderReference} или
     * {@code FooterReference}) добавляется в
     * {@link SectPr#getEGHdrFtrReferences()}. Варианты со значением
     * {@code null} пропускаются — части для них не создаются.</p>
     *
     * @param content          набор колонтитулов и подвалов
     * @param mainDocumentPart основная часть документа, к которой
     *                         привязываются созданные части
     * @param sectPr           свойства секции, в которые добавляются ссылки
     */
    public void apply(
            HeaderFooterContent content,
            MainDocumentPart mainDocumentPart,
            SectPr sectPr) {

        Objects.requireNonNull(content, "HeaderFooterContent must not be null");
        Objects.requireNonNull(mainDocumentPart, "MainDocumentPart must not be null");
        Objects.requireNonNull(sectPr, "SectPr must not be null");

        addHeaderIfPresent(content.getFirstPageHeader(),
                mainDocumentPart, sectPr, HdrFtrRef.FIRST);
        addFooterIfPresent(content.getFirstPageFooter(),
                mainDocumentPart, sectPr, HdrFtrRef.FIRST);

        addHeaderIfPresent(content.getDefaultHeader(),
                mainDocumentPart, sectPr, HdrFtrRef.DEFAULT);
        addFooterIfPresent(content.getDefaultFooter(),
                mainDocumentPart, sectPr, HdrFtrRef.DEFAULT);

        addHeaderIfPresent(content.getEvenHeader(),
                mainDocumentPart, sectPr, HdrFtrRef.EVEN);
        addFooterIfPresent(content.getEvenFooter(),
                mainDocumentPart, sectPr, HdrFtrRef.EVEN);

        applyTitlePg(content, sectPr);
        applyEvenAndOddHeaders(content, mainDocumentPart);
    }

    private void addHeaderIfPresent(
            HeaderContent content,
            MainDocumentPart mainDocumentPart,
            SectPr sectPr,
            HdrFtrRef type) {

        if (content == null) {
            return;
        }

        PartName partName = partFactory.nextAvailableHeaderPartName(mainDocumentPart);
        HeaderPart part = createHeaderPart(content, partName);
        partFactory.addHeaderPart(mainDocumentPart, part, sectPr, type);
    }

    private void addFooterIfPresent(
            FooterContent content,
            MainDocumentPart mainDocumentPart,
            SectPr sectPr,
            HdrFtrRef type) {

        if (content == null) {
            return;
        }

        PartName partName = partFactory.nextAvailableFooterPartName(mainDocumentPart);
        FooterPart part = createFooterPart(content, partName);
        partFactory.addFooterPart(mainDocumentPart, part, sectPr, type);
    }

    private void fillContent(
            List<Object> target,
            List<ContentBlock> blocks,
            org.docx4j.openpackaging.parts.Part targetPart) {

        Objects.requireNonNull(blocks, "blocks must not be null");
        for (ContentBlock block : blocks) {
            Objects.requireNonNull(block, "ContentBlock must not be null");
            target.add(contentApplier.apply(block, targetPart));
        }
    }

    /**
     * Устанавливает {@code w:titlePg} в {@link SectPr}, если задан хотя бы
     * один FIRST-вариант колонтитула или подвала.
     *
     * @param content набор колонтитулов и подвалов
     * @param sectPr   свойства секции
     */
    private void applyTitlePg(
            HeaderFooterContent content,
            SectPr sectPr) {

        boolean hasFirstPage = content.getFirstPageHeader() != null
                || content.getFirstPageFooter() != null;

        if (hasFirstPage) {
            sectPr.setTitlePg(new BooleanDefaultTrue());
        }
    }

    /**
     * Устанавливает {@code w:evenAndOddHeaders} в {@code SettingsPart},
     * если задан хотя бы один EVEN-вариант колонтитула или подвала.
     *
     * <p>Метод идемпотентен: повторный вызов не создаёт дубликаты
     * настроек и не сбрасывает уже установленные параметры.</p>
     *
     * @param content          набор колонтитулов и подвалов
     * @param mainDocumentPart основная часть документа
     */
    private void applyEvenAndOddHeaders(
            HeaderFooterContent content,
            MainDocumentPart mainDocumentPart) {

        boolean hasEvenPage = content.getEvenHeader() != null
                || content.getEvenFooter() != null;

        if (!hasEvenPage) {
            return;
        }

        DocumentSettingsPart settingsPart;
        try {
            settingsPart = mainDocumentPart.getDocumentSettingsPart(true);
        } catch (InvalidFormatException e) {
            throw new IllegalStateException(
                "Не удалось получить или создать SettingsPart", e);
        }

        CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
        settings.setEvenAndOddHeaders(new BooleanDefaultTrue());
    }
}
