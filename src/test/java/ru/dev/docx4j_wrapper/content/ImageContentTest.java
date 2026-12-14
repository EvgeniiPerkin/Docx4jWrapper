package ru.dev.docx4j_wrapper.content;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.ImagePlacement;

/**
 * Тесты модели ImageContent.
 *
 * Проверяем:
 * 1. Обязательность data и placement (NullPointerException).
 * 2. Пустые данные и неотрицательные размеры (IllegalArgumentException).
 * 3. Defensive copy массива в обе стороны.
 * 4. Nullable-семантику name и altText.
 * 5. Геттеры размеров и placement.
 */
@DisplayName("Тесты модели ImageContent")
class ImageContentTest {

    private static final byte[] DATA = {1, 2, 3, 4, 5};
    private static final long WIDTH = 3810000L;
    private static final long HEIGHT = 2857500L;

    private static ImageContent valid() {
        return new ImageContent(DATA, "logo.png", "Логотип", WIDTH, HEIGHT,
                ImagePlacement.INLINE);
    }

    // =====================================================================
    // Обязательные поля
    // =====================================================================

    @Test
    @DisplayName("Конструктор не принимает null вместо данных")
    void constructor_rejectsNullData() {
        assertThrows(NullPointerException.class,
                () -> new ImageContent(null, "logo.png", null, WIDTH, HEIGHT,
                        ImagePlacement.INLINE));
    }

    @Test
    @DisplayName("Конструктор не принимает пустой массив данных")
    void constructor_rejectsEmptyData() {
        assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(new byte[0], "logo.png", null,
                        WIDTH, HEIGHT, ImagePlacement.INLINE));
    }

    @Test
    @DisplayName("Конструктор не принимает null вместо placement")
    void constructor_rejectsNullPlacement() {
        assertThrows(NullPointerException.class,
                () -> new ImageContent(DATA, "logo.png", null, WIDTH, HEIGHT,
                        null));
    }

    // =====================================================================
    // Размеры
    // =====================================================================

    @Test
    @DisplayName("Конструктор не принимает нулевую ширину")
    void constructor_rejectsZeroWidth() {
        assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(DATA, null, null, 0L, HEIGHT,
                        ImagePlacement.INLINE));
    }

    @Test
    @DisplayName("Конструктор не принимает отрицательную ширину")
    void constructor_rejectsNegativeWidth() {
        assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(DATA, null, null, -1L, HEIGHT,
                        ImagePlacement.INLINE));
    }

    @Test
    @DisplayName("Конструктор не принимает нулевую высоту")
    void constructor_rejectsZeroHeight() {
        assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(DATA, null, null, WIDTH, 0L,
                        ImagePlacement.INLINE));
    }

    @Test
    @DisplayName("Конструктор не принимает отрицательную высоту")
    void constructor_rejectsNegativeHeight() {
        assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(DATA, null, null, WIDTH, -1L,
                        ImagePlacement.INLINE));
    }

    // =====================================================================
    // Defensive copy
    // =====================================================================

    @Test
    @DisplayName("Модификация исходного массива не меняет модель")
    void sourceArrayModification_doesNotAffectModel() {
        byte[] source = {1, 2, 3};
        ImageContent content = new ImageContent(source, null, null,
                WIDTH, HEIGHT, ImagePlacement.INLINE);

        source[0] = 99;

        assertArrayEquals(new byte[] {1, 2, 3}, content.getData());
    }

    @Test
    @DisplayName("Модификация результата геттера не меняет модель")
    void getterResultModification_doesNotAffectModel() {
        ImageContent content = valid();

        byte[] retrieved = content.getData();
        retrieved[0] = 99;

        assertArrayEquals(DATA, content.getData());
    }

    @Test
    @DisplayName("Геттер возвращает новый массив при каждом вызове")
    void getter_returnsNewArrayEachCall() {
        ImageContent content = valid();

        assertNotEquals(content.getData(), content.getData());
        assertArrayEquals(content.getData(), content.getData());
    }

    // =====================================================================
    // Nullable-поля
    // =====================================================================

    @Test
    @DisplayName("name и altText могут быть null")
    void nullableFields_acceptNull() {
        ImageContent content = new ImageContent(DATA, null, null,
                WIDTH, HEIGHT, ImagePlacement.INLINE);

        assertNull(content.getName());
        assertNull(content.getAltText());
    }

    // =====================================================================
    // Геттеры
    // =====================================================================

    @Test
    @DisplayName("Геттеры возвращают переданные значения")
    void getters_returnConstructorValues() {
        ImageContent content = valid();

        assertNotNull(content.getData());
        assertArrayEquals(DATA, content.getData());
        assertEquals("logo.png", content.getName());
        assertEquals("Логотип", content.getAltText());
        assertEquals(WIDTH, content.getWidthEmu());
        assertEquals(HEIGHT, content.getHeightEmu());
        assertEquals(ImagePlacement.INLINE, content.getPlacement());
    }
}