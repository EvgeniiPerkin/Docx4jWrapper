package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.List;
import java.util.Objects;

import org.docx4j.jaxb.Context;
import org.docx4j.openpackaging.exceptions.InvalidFormatException;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.wml.Ftr;
import org.docx4j.wml.Hdr;
import org.docx4j.wml.ObjectFactory;

import ru.dev.docx4j_wrapper.content.ContentBlock;
import ru.dev.docx4j_wrapper.content.FooterContent;
import ru.dev.docx4j_wrapper.content.HeaderContent;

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
}
