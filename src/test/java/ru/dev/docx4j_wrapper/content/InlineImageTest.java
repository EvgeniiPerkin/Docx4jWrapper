package ru.dev.docx4j_wrapper.content;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Тесты модели InlineImage.
 *
 * Проверяем:
 * 1. Обязательность data (NullPointerException).
 * 2. Пустые данные и неотрицательные размеры (IllegalArgumentException).
 * 3. Defensive copy массива в обе стороны.
 * 4. Nullable-семантику name и altText.
 * 5. Геттеры размеров.
 */
@DisplayName("Тесты модели InlineImage")
class InlineImageTest {

    private static final byte[] DATA = {1, 2, 3, 4, 5};
    private static final long WIDTH = 3810000L;
    private static final long HEIGHT = 2857500L;

    private static InlineImage valid() {
        return new InlineImage(DATA, "icon.png", "Иконка", WIDTH, HEIGHT);
    }

    // =====================================================================
    // Обязательные поля
    // =====================================================================

    @Test
    @DisplayName("Конструктор не принимает null вместо данных")
    void constructor_rejectsNullData() {
        assertThrows(NullPointerException.class,
                () -> new InlineImage(null, "icon.png", null, WIDTH, HEIGHT));
    }

    @Test
    @DisplayName("Конструктор не принимает пустой массив данных")
    void constructor_rejectsEmptyData() {
        assertThrows(IllegalArgumentException.class,
                () -> new InlineImage(new byte[0], "icon.png", null,
                        WIDTH, HEIGHT));
    }

    // =====================================================================
    // Размеры
    // =====================================================================

    @Test
    @DisplayName("Конструктор не принимает нулевую ширину")
    void constructor_rejectsZeroWidth() {
        assertThrows(IllegalArgumentException.class,
                () -> new InlineImage(DATA, null, null, 0L, HEIGHT));
    }

    @Test
    @DisplayName("Конструктор не принимает отрицательную ширину")
    void constructor_rejectsNegativeWidth() {
        assertThrows(IllegalArgumentException.class,
                () -> new InlineImage(DATA, null, null, -1L, HEIGHT));
    }

    @Test
    @DisplayName("Конструктор не принимает нулевую высоту")
    void constructor_rejectsZeroHeight() {
        assertThrows(IllegalArgumentException.class,
                () -> new InlineImage(DATA, null, null, WIDTH, 0L));
    }

    @Test
    @DisplayName("Конструктор не принимает отрицательную высоту")
    void constructor_rejectsNegativeHeight() {
        assertThrows(IllegalArgumentException.class,
                () -> new InlineImage(DATA, null, null, WIDTH, -1L));
    }

    // =====================================================================
    // Defensive copy
    // =====================================================================

    @Test
    @DisplayName("Модификация исходного массива не меняет модель")
    void sourceArrayModification_doesNotAffectModel() {
        byte[] source = {1, 2, 3};
        InlineImage image = new InlineImage(source, null, null,
                WIDTH, HEIGHT);

        source[0] = 99;

        assertArrayEquals(new byte[] {1, 2, 3}, image.getData());
    }

    @Test
    @DisplayName("Модификация результата геттера не меняет модель")
    void getterResultModification_doesNotAffectModel() {
        InlineImage image = valid();

        byte[] retrieved = image.getData();
        retrieved[0] = 99;

        assertArrayEquals(DATA, image.getData());
    }

    @Test
    @DisplayName("Геттер возвращает новый массив при каждом вызове")
    void getter_returnsNewArrayEachCall() {
        InlineImage image = valid();

        assertNotEquals(image.getData(), image.getData());
        assertArrayEquals(image.getData(), image.getData());
    }

    // =====================================================================
    // Nullable-поля
    // =====================================================================

    @Test
    @DisplayName("name и altText могут быть null")
    void nullableFields_acceptNull() {
        InlineImage image = new InlineImage(DATA, null, null,
                WIDTH, HEIGHT);

        assertNull(image.getName());
        assertNull(image.getAltText());
    }

    // =====================================================================
    // Геттеры
    // =====================================================================

    @Test
    @DisplayName("Геттеры возвращают переданные значения")
    void getters_returnConstructorValues() {
        InlineImage image = valid();

        assertNotNull(image.getData());
        assertArrayEquals(DATA, image.getData());
        assertEquals("icon.png", image.getName());
        assertEquals("Иконка", image.getAltText());
        assertEquals(WIDTH, image.getWidthEmu());
        assertEquals(HEIGHT, image.getHeightEmu());
    }
}