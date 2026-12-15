package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.TextStyle;

@DisplayName("TextStyleBuilder")
class TextStyleBuilderTest {

    @Test
    @DisplayName("Все поля заполнены")
    void shouldBuildFullStyle() {
        TextStyle style = new TextStyleBuilder()
                .fontSize(12)
                .fontName("Arial")
                .bold()
                .italic()
                .underline()
                .color("FF0000")
                .build();

        assertEquals(12.0, style.getFontSize());
        assertEquals("Arial", style.getFontName());
        assertTrue(style.getBold());
        assertTrue(style.getItalic());
        assertTrue(style.getUnderline());
        assertEquals("FF0000", style.getColor());
    }

    @Test
    @DisplayName("Частично заполненный стиль: остальные поля null")
    void shouldBuildPartialStyle() {
        TextStyle style = new TextStyleBuilder()
                .fontSize(10)
                .bold()
                .build();

        assertEquals(10.0, style.getFontSize());
        assertTrue(style.getBold());
        assertNull(style.getFontName());
        assertNull(style.getItalic());
        assertNull(style.getUnderline());
        assertNull(style.getColor());
    }

    @Test
    @DisplayName("Явные true и false для Boolean-полей")
    void shouldSupportExplicitBooleans() {
        TextStyle style = new TextStyleBuilder()
                .bold(false)
                .italic(true)
                .underline(false)
                .build();

        assertFalse(style.getBold());
        assertTrue(style.getItalic());
        assertFalse(style.getUnderline());
    }

    @Test
    @DisplayName("Полностью пустой стиль: все поля null")
    void shouldBuildEmptyStyle() {
        TextStyle style = new TextStyleBuilder().build();

        assertNull(style.getFontSize());
        assertNull(style.getFontName());
        assertNull(style.getBold());
        assertNull(style.getItalic());
        assertNull(style.getUnderline());
        assertNull(style.getColor());
    }

    @Test
    @DisplayName("Некорректные значения: отрицательный размер, пустой шрифт, плохой цвет")
    void shouldRejectInvalidValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new TextStyleBuilder().fontSize(0));
        assertThrows(IllegalArgumentException.class,
                () -> new TextStyleBuilder().fontSize(-1));
        assertThrows(IllegalArgumentException.class,
                () -> new TextStyleBuilder().fontName(""));
        assertThrows(IllegalArgumentException.class,
                () -> new TextStyleBuilder().fontName("   "));
        assertThrows(IllegalArgumentException.class,
                () -> new TextStyleBuilder().color("FFF"));
        assertThrows(IllegalArgumentException.class,
                () -> new TextStyleBuilder().color("GGGGGG"));
    }

    @Test
    @DisplayName("null в fontName/color → NullPointerException")
    void shouldRejectNulls() {
        assertThrows(NullPointerException.class,
                () -> new TextStyleBuilder().fontName(null));
        assertThrows(NullPointerException.class,
                () -> new TextStyleBuilder().color(null));
    }

    @Test
    @DisplayName("Цвет нормализуется в верхний регистр")
    void shouldNormalizeColor() {
        TextStyle style = new TextStyleBuilder()
                .color("a1b2c3")
                .build();

        assertEquals("A1B2C3", style.getColor());
    }
}