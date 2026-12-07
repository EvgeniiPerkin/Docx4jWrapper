package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.docx4j.jaxb.Context;
import org.docx4j.openpackaging.exceptions.InvalidFormatException;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.DocumentSettingsPart;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.relationships.Relationship;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.CTSettings;
import org.docx4j.wml.Ftr;
import org.docx4j.wml.FooterReference;
import org.docx4j.wml.Hdr;
import org.docx4j.wml.HdrFtrRef;
import org.docx4j.wml.HeaderReference;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.SectPr;

import ru.dev.docx4j_wrapper.content.ContentBlock;
import ru.dev.docx4j_wrapper.content.FooterContent;
import ru.dev.docx4j_wrapper.content.HeaderContent;
import ru.dev.docx4j_wrapper.content.HeaderFooterContent;

/**
 * Создаёт части колонтитулов и подвалов docx4j и заполняет их содержимым.
 *
 * <p>Методы {@link #createHeaderPart(HeaderContent, PartName)} и
 * {@link #createFooterPart(FooterContent, PartName)} создают
 * {@link HeaderPart} / {@link FooterPart}, а каждый блок
 * {@link ContentBlock} преобразуют через
 * {@link Docx4jContentApplier#apply(ContentBlock)} и добавляют в
 * {@link Hdr#getContent()} / {@link Ftr#getContent()} в исходном порядке.</p>
 *
 * <p>Привязка частей к документу (relationships и ссылки в {@code SectPr})
 * выполняется отдельно и не входит в обязанности этого класса.</p>
 */
public final class Docx4jHeaderFooterApplier {

    private static final String HEADER_PART_PREFIX = "/word/header";
    private static final String FOOTER_PART_PREFIX = "/word/footer";

    private final Docx4jContentApplier contentApplier;

    public Docx4jHeaderFooterApplier() {
        this(new Docx4jContentApplier());
    }

    public Docx4jHeaderFooterApplier(Docx4jContentApplier contentApplier) {
        this.contentApplier = Objects.requireNonNull(
            contentApplier, "ContentApplier must not be null");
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

        ObjectFactory factory = Context.getWmlObjectFactory();
        Hdr hdr = factory.createHdr();

        HeaderPart part;
        try {
            part = new HeaderPart(partName);
        } catch (InvalidFormatException e) {
            throw new IllegalStateException(
                "Failed to create header part: " + partName, e);
        }
        part.setJaxbElement(hdr);

        fillContent(hdr.getContent(), content.getBlocks());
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

        ObjectFactory factory = Context.getWmlObjectFactory();
        Ftr ftr = factory.createFtr();

        FooterPart part;
        try {
            part = new FooterPart(partName);
        } catch (InvalidFormatException e) {
            throw new IllegalStateException(
                "Failed to create footer part: " + partName, e);
        }
        part.setJaxbElement(ftr);

        fillContent(ftr.getContent(), content.getBlocks());
        return part;
    }

    private void fillContent(
            List<Object> target,
            List<ContentBlock> blocks) {

        Objects.requireNonNull(blocks, "blocks must not be null");
        for (ContentBlock block : blocks) {
            Objects.requireNonNull(block, "ContentBlock must not be null");
            target.add(contentApplier.apply(block));
        }
    }

    /**
     * Применяет набор колонтитулов и подвалов к секции документа.
     *
     * <p>Для каждого заданного (не {@code null}) варианта создаётся
     * соответствующая часть, добавляется в {@link MainDocumentPart}
     * через relationship, а ссылка на неё ({@link HeaderReference} или
     * {@link FooterReference}) добавляется в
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

    /**
     * Устанавливает {@code w:titlePg} в {@link SectPr}, если задан хотя бы
     * один FIRST-вариант колонтитула или подвала.
     *
     * <p>Флаг {@code w:titlePg} на уровне секции сообщает Word, что первая
     * страница секции использует отдельные колонтитулы. Без этого флага
     * ссылки {@code w:headerReference w:type="first"} и
     * {@code w:footerReference w:type="first"} игнорируются.</p>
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
     * <p>Флаг {@code w:evenAndOddHeaders} на уровне документа сообщает Word,
     * что чётные и нечётные страницы используют разные колонтитулы.
     * Без этого флага ссылки
     * {@code w:headerReference w:type="even"} и
     * {@code w:footerReference w:type="even"} игнорируются.</p>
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
                "Failed to get or create SettingsPart", e);
        }

        CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
        settings.setEvenAndOddHeaders(new BooleanDefaultTrue());
    }

    private void addHeaderIfPresent(
            HeaderContent content,
            MainDocumentPart mainDocumentPart,
            SectPr sectPr,
            HdrFtrRef type) {

        if (content == null) {
            return;
        }

        PartName partName = nextAvailablePartName(
                HEADER_PART_PREFIX, mainDocumentPart);
        HeaderPart part = createHeaderPart(content, partName);
        Relationship relationship = addTargetPart(mainDocumentPart, part);

        HeaderReference reference = new HeaderReference();
        reference.setId(relationship.getId());
        reference.setType(type);
        sectPr.getEGHdrFtrReferences().add(reference);
    }

    private void addFooterIfPresent(
            FooterContent content,
            MainDocumentPart mainDocumentPart,
            SectPr sectPr,
            HdrFtrRef type) {

        if (content == null) {
            return;
        }

        PartName partName = nextAvailablePartName(
                FOOTER_PART_PREFIX, mainDocumentPart);
        FooterPart part = createFooterPart(content, partName);
        Relationship relationship = addTargetPart(mainDocumentPart, part);

        FooterReference reference = new FooterReference();
        reference.setId(relationship.getId());
        reference.setType(type);
        sectPr.getEGHdrFtrReferences().add(reference);
    }

    private Relationship addTargetPart(
            MainDocumentPart mainDocumentPart,
            Part part) {

        try {
            return mainDocumentPart.addTargetPart(part);
        } catch (InvalidFormatException e) {
            throw new IllegalStateException(
                "Failed to add part: " + part.getPartName(), e);
        }
    }

    /**
     * Возвращает первое свободное имя части вида {@code prefix + N + ".xml"}
     * (N начинается с 1), не занятное в пакете.
     */
    private PartName nextAvailablePartName(
            String prefix,
            MainDocumentPart mainDocumentPart) {

        Set<PartName> existing = mainDocumentPart.getPackage()
                .getParts().getParts().keySet();
        int n = 1;
        while (true) {
            PartName candidate;
            try {
                candidate = new PartName(prefix + n + ".xml");
            } catch (InvalidFormatException e) {
                throw new IllegalStateException(
                    "Failed to create PartName: " + prefix + n + ".xml", e);
            }
            if (!existing.contains(candidate)) {
                return candidate;
            }
            n++;
        }
    }
}
