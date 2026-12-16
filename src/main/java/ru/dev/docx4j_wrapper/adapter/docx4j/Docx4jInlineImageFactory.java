package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.concurrent.atomic.AtomicInteger;

import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.WordprocessingML.BinaryPartAbstractImage;
import org.docx4j.wml.Drawing;
import org.docx4j.wml.ObjectFactory;

import ru.dev.docx4j_wrapper.core.DocumentContext;

/**
 * Генерация inline-изображений для docx4j: image part, relationship
 * и {@code wp:inline} с корректными идентификаторами.
 *
 * <p>Компонмент общий для {@link Docx4jImageApplier} (самостоятельные
 * изображения) и {@link Docx4jParagraphApplier} (изображения внутри
 * абзаца). Счётчик {@code docPrId}/{@code cNvPrId} — на экземпляр
 * фабрики; при одном экземпляре на документ идентификаторы не
 * конфликтуют.</p>
 */
final class Docx4jInlineImageFactory {

    private final DocumentContext context;
    private final ObjectFactory factory = new ObjectFactory();

    /**
     * Счётчик идентификаторов на экземпляр фабрики.
     * Не static: каждый документ получает собственный экземпляр.
     */
    private final AtomicInteger idCounter = new AtomicInteger(1);

    /**
     * Создаёт фабрику.
     *
     * @param context контекст документа; не {@code null}
     * @throws NullPointerException если {@code context} — {@code null}
     */
    Docx4jInlineImageFactory(DocumentContext context) {
        if (context == null) {
            throw new NullPointerException("Context must not be null");
        }
        this.context = context;
    }

    /**
     * Создаёт image part и relationship в пакете документа.
     *
     * @param data бинарные данные изображения; не пустые
     * @return созданная часть изображения
     */
    BinaryPartAbstractImage createImagePart(byte[] data) {
        return createImagePart(data, null);
    }

    /**
     * Создаёт image part и relationship; relationship регистрируется
     * в {@code targetPart}.
     *
     * @param data       бинарные данные изображения; не пустые
     * @param targetPart часть-владелец relationship (например
     *                   {@code HeaderPart} для изображения в
     *                   колонтитуле); {@code null} — MainDocumentPart
     *                   (поведение по умолчанию)
     */
    BinaryPartAbstractImage createImagePart(byte[] data, Part targetPart) {
        if (targetPart != null && targetPart.getPackage() == null) {
            // Часть колонтитула может быть ещё не привязана к пакету;
            // для создания её relationshipsPart пакет нужен.
            targetPart.setPackage(context.getWordPackage());
        }
        try {
            return targetPart == null
                    ? BinaryPartAbstractImage.createImagePart(
                            context.getWordPackage(), data)
                    : BinaryPartAbstractImage.createImagePart(
                            context.getWordPackage(), targetPart, data);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to create image part", e);
        }
    }

    /**
     * Следующий идентификатор для {@code wp:docPr@id} и
     * {@code pic:cNvPr@id}.
     */
    int nextId() {
        return idCounter.getAndIncrement();
    }

    /**
     * Создаёт {@code wp:inline} со структурой
     * {@code w:drawing > wp:inline} по данным изображения.
     *
     * <p>Значения по умолчанию: имя — {@code "image"}, alt-текст —
     * имя (если не задано).</p>
     *
     * @param data     бинарные данные изображения
     * @param name     имя изображения; {@code null} = «image»
     * @param altText .alt-текст; {@code null} = имя
     * @param widthEmu ширина в EMU
     * @param heightEmu высота в EMU
     * @return {@code Drawing} с одним {@code wp:inline}
     */
    Drawing createInlineDrawing(
            byte[] data, String name, String altText,
            long widthEmu, long heightEmu) {
        return createInlineDrawing(
                data, name, altText, widthEmu, heightEmu, null);
    }

    /**
     * {@code wp:inline} с relationship, зарегистрированным в
     * {@code targetPart}; {@code null} — MainDocumentPart.
     */
    Drawing createInlineDrawing(
            byte[] data, String name, String altText,
            long widthEmu, long heightEmu, Part targetPart) {

        Inline inline = createInline(
                data, name, altText, widthEmu, heightEmu, targetPart);

        Drawing drawing = factory.createDrawing();
        drawing.getAnchorOrInline().add(inline);
        return drawing;
    }

    /**
     * Создаёт {@code wp:inline} (без обёртки {@code w:drawing}).
     */
    Inline createInline(
            byte[] data, String name, String altText,
            long widthEmu, long heightEmu) {
        return createInline(data, name, altText,
                widthEmu, heightEmu, nextId(), null);
    }

    /**
     * {@code wp:inline} сrelationship в {@code targetPart};
     * {@code null} — MainDocumentPart.
     */
    Inline createInline(
            byte[] data, String name, String altText,
            long widthEmu, long heightEmu, Part targetPart) {

        return createInline(data, name, altText,
                widthEmu, heightEmu, nextId(), targetPart);
    }

    /**
     * Создаёт {@code wp:inline} с явным идентификатором
     * ({@code wp:docPr@id} и {@code pic:cNvPr@id}).
     */
    Inline createInline(
            byte[] data, String name, String altText,
            long widthEmu, long heightEmu, int docPrId) {
        return createInline(
                data, name, altText, widthEmu, heightEmu, docPrId, null);
    }

    /**
     * {@code wp:inline} с явным идентификатором и relationship,
     * зарегистрированным в {@code targetPart} ({@code null} —
     * MainDocumentPart).
     */
    Inline createInline(
            byte[] data, String name, String altText,
            long widthEmu, long heightEmu, int docPrId, Part targetPart) {

        BinaryPartAbstractImage imagePart = createImagePart(data, targetPart);

        String resolvedName = name != null ? name : "image";
        String resolvedAltText = altText != null ? altText : resolvedName;

        try {
            return imagePart.createImageInline(
                    resolvedName,   // wp:docPr/@name
                    resolvedAltText, // wp:docPr/@descr
                    docPrId,        // wp:docPr/@id
                    docPrId,        // pic:cNvPr/@id
                    widthEmu,
                    heightEmu,
                    false           // embed, не link
            );
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to create inline drawing", e);
        }
    }
}