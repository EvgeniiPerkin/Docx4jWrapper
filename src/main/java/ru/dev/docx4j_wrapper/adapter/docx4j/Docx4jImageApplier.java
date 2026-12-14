package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.concurrent.atomic.AtomicInteger;

import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.docx4j.openpackaging.parts.WordprocessingML.BinaryPartAbstractImage;
import org.docx4j.wml.Drawing;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;

import ru.dev.docx4j_wrapper.content.ImageContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;

/**
 * Превращает {@link ImageContent} в wml-структуру docx4j.
 *
 * <p>Порядок:</p>
 * <ol>
 *   <li>{@code ImageContent} — модель с {@code byte[]}, размерами в EMU,
 *       именем и alt-текстом;</li>
 *   <li>создание {@code ImagePart} через
 *       {@code BinaryPartAbstractImage.createImagePart} — docx4j сам
 *       определяет формат (PNG/JPG), добавляет part в пакет
 *       ({@code word/media/imageN.ext}) и регистрирует relationship;</li>
 *   <li>создание {@code wp:inline} штатным API docx4j
 *       ({@code createImageInline}) с {@code r:embed} из relationship;</li>
 *   <li>обёртывание в {@code w:r} и {@code w:p}.</li>
 * </ol>
 *
 * <p>Поддерживается только inline-размещение ({@link
 * org.docx4j_wrapper.settings.enums.ImagePlacement#INLINE}). Floating,
 * обтекание и позиционирование — будущие этапы.</p>
 *
 * <p><b>Идентификаторы.</b> {@code wp:docPr@id} и {@code pic:cNvPr@id}
 * генерируются счётчиком на уровне экземпляра applier'а (не глобальный
 * static): при одном applier'е на документ идентификаторы уникальны и
 * не конфликтуют между изображениями. Глобальное состояние JVM
 * используется только для начального смещения (см. {@link #nextId()}).</p>
 */
public final class Docx4jImageApplier {

    private final DocumentContext context;
    private final ObjectFactory factory = new ObjectFactory();

    /**
     * Счётчик идентификаторов на экземпляр applier'а.
     * Не static: каждый документ получает собственный applier.
     */
    private final AtomicInteger idCounter = new AtomicInteger(1);

    /**
     * Создаёт applier.
     *
     * @param context контекст документа; не {@code null}
     * @throws NullPointerException если {@code context} — {@code null}
     */
    public Docx4jImageApplier(DocumentContext context) {
        if (context == null) {
            throw new NullPointerException("Context must not be null");
        }
        this.context = context;
    }

    /**
     * Применяет изображение к документу: создаёт image part,
     * relationship, inline drawing и возвращает готовый абзац
     * со структурой {@code w:p > w:r > w:drawing > wp:inline}.
     *
     * @param content модель изображения; не {@code null}
     * @return абзац {@code w:p} с изображением
     * @throws NullPointerException     если {@code content} — {@code null}
     * @throws IllegalArgumentException если {@code content} не поддерживает
     *                                  INLINE-размещение
     * @throws IllegalStateException    если создание image part или inline
     *                                  завершилось ошибкой
     */
    public P apply(ImageContent content) {
        if (content == null) {
            throw new NullPointerException("Content must not be null");
        }

        if (content.getPlacement()
                != ru.dev.docx4j_wrapper.settings.enums.ImagePlacement.INLINE) {
            throw new IllegalArgumentException(
                    "Only ImagePlacement.INLINE is supported");
        }

        try {
            // 1. ImagePart + relationship (docx4j определяет формат сам).
            BinaryPartAbstractImage imagePart =
                    BinaryPartAbstractImage.createImagePart(
                            context.getWordPackage(), content.getData());

            // 2. wp:inline штатным API; r:embed — из relationship.
            String name = content.getName() != null
                    ? content.getName()
                    : "image";
            String altText = content.getAltText() != null
                    ? content.getAltText()
                    : name;

            int docPrId = idCounter.getAndIncrement();
            Inline inline = imagePart.createImageInline(
                    name,      // wp:docPr/@name
                    altText,   // wp:docPr/@descr
                    docPrId,   // wp:docPr/@id
                    docPrId,   // pic:cNvPr/@id
                    content.getWidthEmu(),
                    content.getHeightEmu(),
                    false      // embed, не link
            );

            // 3. w:r > w:drawing > wp:inline.
            Drawing drawing = factory.createDrawing();
            drawing.getAnchorOrInline().add(inline);

            // У R нет прямого сеттера drawing — добавляем
            // JAXBElement<w:drawing> через ObjectFactory.createRDrawing.
            R run = factory.createR();
            run.getContent().add(factory.createRDrawing(drawing));
            P paragraph = factory.createP();
            paragraph.getContent().add(run);

            return paragraph;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to apply image to document", e);
        }
    }
}