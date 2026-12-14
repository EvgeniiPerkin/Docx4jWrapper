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
import ru.dev.docx4j_wrapper.settings.enums.WrapType;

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
                ImagePlacement.INLINE, null, null, null);
    }

    // =====================================================================
    // Обязательные поля
    // =====================================================================

    @Test
    @DisplayName("Конструктор не принимает null вместо данных")
    void constructor_rejectsNullData() {
        assertThrows(NullPointerException.class,
                () -> new ImageContent(null, "logo.png", null, WIDTH, HEIGHT,
                        ImagePlacement.INLINE, null, null, null));
    }

    @Test
    @DisplayName("Конструктор не принимает пустой массив данных")
    void constructor_rejectsEmptyData() {
        assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(new byte[0], "logo.png", null,
                        WIDTH, HEIGHT, ImagePlacement.INLINE, null, null, null));
    }

    @Test
    @DisplayName("Конструктор не принимает null вместо placement")
    void constructor_rejectsNullPlacement() {
        assertThrows(NullPointerException.class,
                () -> new ImageContent(DATA, "logo.png", null, WIDTH, HEIGHT,
                        null, null, null, null));
    }

    // =====================================================================
    // Размеры
    // =====================================================================

    @Test
    @DisplayName("Конструктор не принимает нулевую ширину")
    void constructor_rejectsZeroWidth() {
        assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(DATA, null, null, 0L, HEIGHT,
                        ImagePlacement.INLINE, null, null, null));
    }

    @Test
    @DisplayName("Конструктор не принимает отрицательную ширину")
    void constructor_rejectsNegativeWidth() {
        assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(DATA, null, null, -1L, HEIGHT,
                        ImagePlacement.INLINE, null, null, null));
    }

    @Test
    @DisplayName("Конструктор не принимает нулевую высоту")
    void constructor_rejectsZeroHeight() {
        assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(DATA, null, null, WIDTH, 0L,
                        ImagePlacement.INLINE, null, null, null));
    }

    @Test
    @DisplayName("Конструктор не принимает отрицательную высоту")
    void constructor_rejectsNegativeHeight() {
        assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(DATA, null, null, WIDTH, -1L,
                        ImagePlacement.INLINE, null, null, null));
    }

    // =====================================================================
    // Defensive copy
    // =====================================================================

    @Test
    @DisplayName("Модификация исходного массива не меняет модель")
    void sourceArrayModification_doesNotAffectModel() {
        byte[] source = {1, 2, 3};
        ImageContent content = new ImageContent(source, null, null,
                WIDTH, HEIGHT, ImagePlacement.INLINE, null, null, null);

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
                WIDTH, HEIGHT, ImagePlacement.INLINE, null, null, null);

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
        assertNull(content.getHorizontalPositionEmu());
        assertNull(content.getVerticalPositionEmu());
        assertNull(content.getWrapType());
    }

    // =====================================================================
    // FLOATING: корректная конфигурация
    // =====================================================================

    private static ImageContent floating(WrapType wrap) {
        return new ImageContent(DATA, "bg.png", null, WIDTH, HEIGHT,
                ImagePlacement.FLOATING, 914400L, 457200L, wrap);
    }

    @Test
    @DisplayName("FLOATING хранит координаты и wrap для всех пяти типов")
    void floating_acceptsAllWrapTypes() {
        for (WrapType wrap : WrapType.values()) {
            ImageContent content = floating(wrap);

            assertEquals(ImagePlacement.FLOATING, content.getPlacement());
            assertEquals(914400L, content.getHorizontalPositionEmu());
            assertEquals(457200L, content.getVerticalPositionEmu());
            assertEquals(wrap, content.getWrapType());
        }
    }

    // =====================================================================
    // FLOATING: некорректные комбинации
    // =====================================================================

    @Test
    @DisplayName("FLOATING не принимает null вместо горизонтальной координаты")
    void floating_rejectsNullHorizontal() {
        assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(DATA, null, null, WIDTH, HEIGHT,
                        ImagePlacement.FLOATING, null, 457200L,
                        WrapType.SQUARE));
    }

    @Test
    @DisplayName("FLOATING не принимает null вместо вертикальной координаты")
    void floating_rejectsNullVertical() {
        assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(DATA, null, null, WIDTH, HEIGHT,
                        ImagePlacement.FLOATING, 914400L, null,
                        WrapType.SQUARE));
    }

    @Test
    @DisplayName("FLOATING не принимает null вместо wrap")
    void floating_rejectsNullWrap() {
        assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(DATA, null, null, WIDTH, HEIGHT,
                        ImagePlacement.FLOATING, 914400L, 457200L, null));
    }

    // =====================================================================
    // INLINE: смешанные конфигурации отклоняются
    // =====================================================================

    @Test
    @DisplayName("INLINE не принимает координаты")
    void inline_rejectsCoordinates() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(DATA, null, null, WIDTH, HEIGHT,
                        ImagePlacement.INLINE, 914400L, null, null));
        assertEquals(
                "Position and wrap must not be set for INLINE placement",
                ex.getMessage());
    }

    @Test
    @DisplayName("INLINE не принимает wrap")
    void inline_rejectsWrap() {
        assertThrows(IllegalArgumentException.class,
                () -> new ImageContent(DATA, null, null, WIDTH, HEIGHT,
                        ImagePlacement.INLINE, null, null, WrapType.SQUARE));
    }
}