package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.dev.docx4j_wrapper.content.ImageContent;
import ru.dev.docx4j_wrapper.content.InlineImage;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.ImagePlacement;
import ru.dev.docx4j_wrapper.settings.enums.WrapType;

/**
 * Тесты новых методов ParagraphBuilder (addText/addImage).
 *
 * Проверяем:
 * 1. Последовательность text → image → text.
 * 2. Несколько изображений и текстовых фрагментов.
 * 3. Сохранение TextStyle.
 * 4. Преобразование ImageContent(INLINE) в InlineImage.
 * 5. Запрет ImageContent(FLOATING).
 * 6. Валидацию null и пустых данных.
 * 7. Не-закрытие переданного InputStream.
 * 8. Обратную совместимость text(...).
 */
@DisplayName("Тесты inline-изображений в ParagraphBuilder")
class ParagraphBuilderInlineImageTest {

    private static final byte[] DATA = {1, 2, 3, 4, 5};
    private static final long WIDTH = 3810000L;
    private static final long HEIGHT = 2857500L;

    private static ImageContent imageContent(ImagePlacement placement) {
        return new ImageContent(
                DATA, "img.png", "Альт", WIDTH, HEIGHT, placement,
                placement == ImagePlacement.FLOATING ? 0L : null,
                placement == ImagePlacement.FLOATING ? 0L : null,
                placement == ImagePlacement.FLOATING ? WrapType.SQUARE : null);
    }

    // =====================================================================
    // Последовательность элементов
    // =====================================================================

    @Test
    @DisplayName("Последовательность text → image → text сохраняется")
    void sequence_textImageText_preserved() {
        ParagraphContent content = new ParagraphBuilder()
                .addText("До ")
                .addImage(DATA, WIDTH, HEIGHT)
                .addText(" после")
                .build();

        assertEquals(3, content.getElements().size());
        assertInstanceOf(TextRun.class, content.getElements().get(0));
        assertInstanceOf(InlineImage.class, content.getElements().get(1));
        assertInstanceOf(TextRun.class, content.getElements().get(2));
        assertEquals("До ", ((TextRun) content.getElements().get(0)).getText());
        assertEquals(" после", ((TextRun) content.getElements().get(2)).getText());
    }

    @Test
    @DisplayName("Несколько изображений и текстовых фрагментов в правильном порядке")
    void sequence_multipleElements_preserved() {
        ParagraphContent content = new ParagraphBuilder()
                .addText("A")
                .addImage(DATA, WIDTH, HEIGHT)
                .addText("B")
                .addImage(new InlineImage(DATA, "x.png", null, WIDTH, HEIGHT))
                .addText("C")
                .build();

        assertEquals(5, content.getElements().size());
        assertEquals(3, content.getRuns().size());
        assertEquals(2, content.getElements().stream()
                .filter(e -> e instanceof InlineImage).count());
    }

    @Test
    @DisplayName("TextStyle сохраняется у addText")
    void addText_preservesStyle() {
        TextStyle style = new StyleBuilder().bold().build();

        ParagraphContent content = new ParagraphBuilder()
                .addText("жирный", style)
                .build();

        TextRun run = content.getRuns().get(0);
        assertEquals("жирный", run.getText());
        assertEquals(style, run.getStyle());
    }

    // =====================================================================
    // addImage(InlineImage)
    // =====================================================================

    @Test
    @DisplayName("addImage(InlineImage) сохраняет все поля")
    void addImage_inlineImage_copiesFields() {
        InlineImage image = new InlineImage(DATA, "icon.png", "Иконка",
                WIDTH, HEIGHT);

        ParagraphContent content = new ParagraphBuilder()
                .addImage(image)
                .build();

        InlineImage result = (InlineImage) content.getElements().get(0);
        assertArrayEquals(DATA, result.getData());
        assertEquals("icon.png", result.getName());
        assertEquals("Иконка", result.getAltText());
        assertEquals(WIDTH, result.getWidthEmu());
        assertEquals(HEIGHT, result.getHeightEmu());
    }

    @Test
    @DisplayName("addImage(InlineImage) не принимает null")
    void addImage_inlineImage_rejectsNull() {
        assertThrows(NullPointerException.class,
                () -> new ParagraphBuilder().addImage((InlineImage) null));
    }

    // =====================================================================
    // addImage(ImageContent)
    // =====================================================================

    @Test
    @DisplayName("addImage(ImageContent INLINE) преобразует в InlineImage")
    void addImage_inlineContent_converts() {
        ParagraphContent content = new ParagraphBuilder()
                .addImage(imageContent(ImagePlacement.INLINE))
                .build();

        InlineImage result = (InlineImage) content.getElements().get(0);
        assertArrayEquals(DATA, result.getData());
        assertEquals("img.png", result.getName());
        assertEquals("Альт", result.getAltText());
        assertEquals(WIDTH, result.getWidthEmu());
        assertEquals(HEIGHT, result.getHeightEmu());
    }

    @Test
    @DisplayName("addImage(ImageContent FLOATING) отклоняется")
    void addImage_floatingContent_rejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new ParagraphBuilder()
                        .addImage(imageContent(ImagePlacement.FLOATING)));
        assertEquals(
                "Only INLINE placement is allowed inside a paragraph",
                ex.getMessage());
    }

    @Test
    @DisplayName("addImage(ImageContent) не принимает null")
    void addImage_imageContent_rejectsNull() {
        assertThrows(NullPointerException.class,
                () -> new ParagraphBuilder().addImage((ImageContent) null));
    }

    // =====================================================================
    // addImage(byte[] / InputStream)
    // =====================================================================

    @Test
    @DisplayName("addImage(byte[]) валидирует пустые данные")
    void addImage_bytes_rejectsEmptyData() {
        assertThrows(IllegalArgumentException.class,
                () -> new ParagraphBuilder()
                        .addImage(new byte[0], WIDTH, HEIGHT));
    }

    @Test
    @DisplayName("addImage(byte[]) валидирует отрицательные размеры")
    void addImage_bytes_rejectsNegativeSizes() {
        assertThrows(IllegalArgumentException.class,
                () -> new ParagraphBuilder()
                        .addImage(DATA, 0L, HEIGHT));
    }

    @Test
    @DisplayName("addImage(InputStream) читает данные")
    void addImage_inputStream_readsData() {
        ParagraphContent content = new ParagraphBuilder()
                .addImage(new ByteArrayInputStream(DATA), WIDTH, HEIGHT)
                .build();

        InlineImage result = (InlineImage) content.getElements().get(0);
        assertArrayEquals(DATA, result.getData());
        assertNull(result.getName());
    }

    @Test
    @DisplayName("addImage(InputStream) не закрывает переданный поток")
    void addImage_inputStream_doesNotCloseStream() {
        TrackingInputStream stream =
                new TrackingInputStream(new ByteArrayInputStream(DATA));

        new ParagraphBuilder().addImage(stream, WIDTH, HEIGHT);

        assertEquals(0, stream.closeCount);
    }

    @Test
    @DisplayName("addImage(InputStream) не принимает null")
    void addImage_inputStream_rejectsNull() {
        assertThrows(NullPointerException.class,
                () -> new ParagraphBuilder()
                        .addImage((InputStream) null, WIDTH, HEIGHT));
    }

    @Test
    @DisplayName("addImage(InputStream) при ошибке чтения — IllegalArgumentException")
    void addImage_inputStream_readFailure_throwsIllegalArgument() {
        InputStream broken = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("broken");
            }
        };

        assertThrows(IllegalArgumentException.class,
                () -> new ParagraphBuilder().addImage(broken, WIDTH, HEIGHT));
    }

    // =====================================================================
    // Обратная совместимость
    // =====================================================================

    @Test
    @DisplayName("Старый text(...) работает и смешивается с addImage")
    void legacy_text_stillWorks() {
        ParagraphContent content = new ParagraphBuilder()
                .text("Обычный ")
                .text("жирный", new StyleBuilder().bold().build())
                .addImage(DATA, WIDTH, HEIGHT)
                .build();

        assertEquals(3, content.getElements().size());
        assertEquals(2, content.getRuns().size());
    }

    @Test
    @DisplayName("addImage(Path) читает файл сразу и сохраняет данные")
    void addImage_path_readsImmediately(@TempDir Path tempDir)
            throws IOException {
        Path file = tempDir.resolve("img.bin");
        Files.write(file, DATA);

        ParagraphContent content = new ParagraphBuilder()
                .addText("До ")
                .addImage(file, WIDTH, HEIGHT)
                .addText(" после")
                .build();

        assertEquals(3, content.getElements().size());
        InlineImage image = (InlineImage) content.getElements().get(1);
        assertArrayEquals(DATA, image.getData());

        // Данные скопированы: изменение файла не влияет на модель.
        Files.write(file, new byte[] {9, 9});
        assertArrayEquals(DATA, image.getData());
    }

    @Test
    @DisplayName("addImage(Path): ошибки чтения -> IllegalArgumentException")
    void addImage_path_missingFile_throwsIllegalArgument(
            @TempDir Path tempDir) {
        Path missing = tempDir.resolve("missing.bin");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new ParagraphBuilder().addImage(missing, WIDTH, HEIGHT));

        assertTrue(exception.getMessage().contains("missing.bin"));
        assertInstanceOf(java.io.IOException.class, exception.getCause());
    }

    @Test
    @DisplayName("addImage(Path): null path -> NullPointerException")
    void addImage_path_null_throwsNpe() {
        assertThrows(NullPointerException.class,
                () -> new ParagraphBuilder().addImage(
                        (Path) null, WIDTH, HEIGHT));
    }

    /**
     * Поток, считающий вызовы close().
     */
    private static final class TrackingInputStream extends InputStream {
        private final InputStream delegate;
        int closeCount = 0;

        TrackingInputStream(InputStream delegate) {
            this.delegate = delegate;
        }

        @Override
        public int read() throws IOException {
            return delegate.read();
        }

        @Override
        public byte[] readAllBytes() throws IOException {
            return delegate.readAllBytes();
        }

        @Override
        public void close() throws IOException {
            closeCount++;
            delegate.close();
        }
    }
}