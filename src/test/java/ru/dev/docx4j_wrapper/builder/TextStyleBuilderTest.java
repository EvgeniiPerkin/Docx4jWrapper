package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.TextVerticalAlignment;
import ru.dev.docx4j_wrapper.settings.enums.UnderlineType;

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
        assertNull(style.getStrikethrough());
        assertNull(style.getDoubleStrikethrough());
        assertNull(style.getHighlight());
        assertNull(style.getUnderlineType());
        assertNull(style.getVerticalAlignment());
    }

    @Test
    @DisplayName("Старый конструктор: новые свойства null")
    void legacyConstructor_newPropertiesNull() {
        TextStyle style = new TextStyle(
                14.0, "Arial", true, false, null, "000000");

        assertEquals(14.0, style.getFontSize());
        assertEquals("Arial", style.getFontName());
        assertTrue(style.getBold());
        assertFalse(style.getItalic());
        assertNull(style.getUnderline());
        assertEquals("000000", style.getColor());
        assertNull(style.getStrikethrough());
        assertNull(style.getDoubleStrikethrough());
        assertNull(style.getHighlight());
        assertNull(style.getUnderlineType());
        assertNull(style.getVerticalAlignment());
    }

    @Test
    @DisplayName("Новые свойства передаются из builder в TextStyle")
    void shouldBuildExtendedStyle() {
        TextStyle style = new TextStyleBuilder()
                .strikethrough()
                .doubleStrikethrough()
                .highlight("yellow")
                .underlineType(UnderlineType.DOUBLE)
                .verticalAlignment(TextVerticalAlignment.SUPERSCRIPT)
                .build();

        assertTrue(style.getStrikethrough());
        assertTrue(style.getDoubleStrikethrough());
        assertEquals("yellow", style.getHighlight());
        assertEquals(UnderlineType.DOUBLE, style.getUnderlineType());
        assertEquals(TextVerticalAlignment.SUPERSCRIPT,
                style.getVerticalAlignment());
    }

    @Test
    @DisplayName("Явные true и false для strikethrough/doubleStrikethrough")
    void shouldSupportExplicitBooleansExtended() {
        TextStyle style = new TextStyleBuilder()
                .strikethrough(false)
                .doubleStrikethrough(true)
                .build();

        assertFalse(style.getStrikethrough());
        assertTrue(style.getDoubleStrikethrough());
    }

    @Test
    @DisplayName("highlight принимает допустимые значения без учёта регистра")
    void highlight_caseInsensitive() {
        assertEquals("yellow",
                new TextStyleBuilder().highlight("YELLOW").build().getHighlight());
        assertEquals("darkblue",
                new TextStyleBuilder().highlight("DarkBlue").build().getHighlight());
        assertEquals("none",
                new TextStyleBuilder().highlight("NONE").build().getHighlight());
    }

    @Test
    @DisplayName("highlight отклоняет недопустимые значения")
    void highlight_rejectsInvalid() {
        assertThrows(IllegalArgumentException.class,
                () -> new TextStyleBuilder().highlight("orange"));
        assertThrows(IllegalArgumentException.class,
                () -> new TextStyleBuilder().highlight(""));
        assertThrows(IllegalArgumentException.class,
                () -> new TextStyleBuilder().highlight("FF0000"));
    }

    @Test
    @DisplayName("null в highlight → NullPointerException")
    void highlight_rejectsNull() {
        assertThrows(NullPointerException.class,
                () -> new TextStyleBuilder().highlight(null));
    }

    @Test
    @DisplayName("underlineType и verticalAlignment сохраняют переданные enum")
    void enumsPreserved() {
        for (UnderlineType type : UnderlineType.values()) {
            assertEquals(type, new TextStyleBuilder()
                    .underlineType(type).build().getUnderlineType());
        }
        for (TextVerticalAlignment align : TextVerticalAlignment.values()) {
            assertEquals(align, new TextStyleBuilder()
                    .verticalAlignment(align).build().getVerticalAlignment());
        }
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