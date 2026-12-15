package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;

/**
 * Тесты фабрики inline-изображений.
 *
 * Проверяем: структуру wp:inline, размеры, name/altText с defaults,
 * уникальность id, создание image part и отклонение null-контекста.
 */
@DisplayName("Тесты Docx4jInlineImageFactory")
class Docx4jInlineImageFactoryTest {

    private DocumentContext context;
    private Docx4jInlineImageFactory factory;

    /** Валидный PNG 1x1. */
    private static final byte[] PNG_1X1 =
            java.util.Base64.getDecoder().decode(
                    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJ"
                    + "AAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    @BeforeEach
    void setUp() throws Exception {
        context = DocumentFactory.create();
        factory = new Docx4jInlineImageFactory(context);
    }

    @Test
    @DisplayName("createInlineDrawing возвращает Drawing с wp:inline")
    void createInlineDrawing_returnsDrawingWithInline() {
        var drawing = factory.createInlineDrawing(
                PNG_1X1, "logo.png", "Логотип", 3810000L, 2857500L);

        assertEquals(1, drawing.getAnchorOrInline().size());
        Object element = drawing.getAnchorOrInline().get(0);
        Inline inline = element instanceof jakarta.xml.bind.JAXBElement<?> jaxb
                ? (Inline) jaxb.getValue()
                : (Inline) element;

        assertEquals(3810000L, inline.getExtent().getCx());
        assertEquals(2857500L, inline.getExtent().getCy());
        assertEquals("logo.png", inline.getDocPr().getName());
        assertEquals("Логотип", inline.getDocPr().getDescr());
    }

    @Test
    @DisplayName("Без name и altText — значения по умолчанию")
    void createInline_usesDefaults() {
        Inline inline = factory.createInline(
                PNG_1X1, null, null, 1000L, 2000L);

        assertEquals("image", inline.getDocPr().getName());
        assertEquals("image", inline.getDocPr().getDescr());
    }

    @Test
    @DisplayName("Несколько изображений — id уникальны")
    void createInline_uniqueIds() {
        Inline first = factory.createInline(PNG_1X1, "a.png", null, 1L, 1L);
        Inline second = factory.createInline(PNG_1X1, "b.png", null, 1L, 1L);

        assertEquals(first.getDocPr().getId() + 1, second.getDocPr().getId());
    }

    @Test
    @DisplayName("createImagePart добавляет media-часть в пакет")
    void createImagePart_addsPartToPackage() {
        factory.createImagePart(PNG_1X1);

        long mediaParts = context.getWordPackage().getParts().getParts()
                .values().stream()
                .filter(part -> part.getPartName().toString()
                        .startsWith("/word/media/"))
                .count();
        assertEquals(1L, mediaParts);
    }

    @Test
    @DisplayName("Конструктор не принимает null-контекст")
    void constructor_rejectsNullContext() {
        assertThrows(NullPointerException.class,
                () -> new Docx4jInlineImageFactory(null));
    }

    @Test
    @DisplayName("nextId монотонно возрастает")
    void nextId_increments() {
        int first = factory.nextId();
        int second = factory.nextId();
        assertEquals(first + 1, second);
        assertNotNull(context);
    }
}