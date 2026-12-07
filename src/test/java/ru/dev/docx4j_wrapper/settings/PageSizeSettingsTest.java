package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.PageFormat;

@DisplayName("PageSizeSettings тесты")
public class PageSizeSettingsTest {

    // =====================================================================
    // 1. standardSize — стандартные форматы
    // =====================================================================

    @Test
    @DisplayName("standardSize возвращает размеры A3 в см")
    void shouldReturnA3Size() {
        PageSizeSettings size = PageSizeSettings.standardSize(PageFormat.A3);

        assertEquals(PageFormat.A3, size.getFormat());
        assertEquals(29.7, size.getWidth());
        assertEquals(42.0, size.getHeight());
    }

    @Test
    @DisplayName("standardSize возвращает размеры A4 в см")
    void shouldReturnA4Size() {
        PageSizeSettings size = PageSizeSettings.standardSize(PageFormat.A4);

        assertEquals(PageFormat.A4, size.getFormat());
        assertEquals(21.0, size.getWidth());
        assertEquals(29.7, size.getHeight());
    }

    @Test
    @DisplayName("standardSize возвращает размеры A5 в см")
    void shouldReturnA5Size() {
        PageSizeSettings size = PageSizeSettings.standardSize(PageFormat.A5);

        assertEquals(PageFormat.A5, size.getFormat());
        assertEquals(14.8, size.getWidth());
        assertEquals(21.0, size.getHeight());
    }

    @Test
    @DisplayName("standardSize возвращает размеры A6 в см")
    void shouldReturnA6Size() {
        PageSizeSettings size = PageSizeSettings.standardSize(PageFormat.A6);

        assertEquals(PageFormat.A6, size.getFormat());
        assertEquals(10.5, size.getWidth());
        assertEquals(14.8, size.getHeight());
    }

    @Test
    @DisplayName("standardSize возвращает размеры LETTER в см")
    void shouldReturnLetterSize() {
        PageSizeSettings size = PageSizeSettings.standardSize(PageFormat.LETTER);

        assertEquals(PageFormat.LETTER, size.getFormat());
        assertEquals(21.59, size.getWidth());
        assertEquals(27.94, size.getHeight());
    }

    @Test
    @DisplayName("standardSize возвращает размеры LEGAL в см")
    void shouldReturnLegalSize() {
        PageSizeSettings size = PageSizeSettings.standardSize(PageFormat.LEGAL);

        assertEquals(PageFormat.LEGAL, size.getFormat());
        assertEquals(21.59, size.getWidth());
        assertEquals(35.56, size.getHeight());
    }

    @Test
    @DisplayName("standardSize возвращает размеры TABLOID в см")
    void shouldReturnTabloidSize() {
        PageSizeSettings size = PageSizeSettings.standardSize(PageFormat.TABLOID);

        assertEquals(PageFormat.TABLOID, size.getFormat());
        assertEquals(27.94, size.getWidth());
        assertEquals(43.18, size.getHeight());
    }

    // =====================================================================
    // 2. standardSize — некорректный ввод
    // =====================================================================

    @Test
    @DisplayName("standardSize(CUSTOM) → IllegalArgumentException")
    void shouldThrowWhenFormatIsCustom() {
        assertThrows(IllegalArgumentException.class,
                () -> PageSizeSettings.standardSize(PageFormat.CUSTOM),
                "CUSTOM has no standard size");
    }

    @Test
    @DisplayName("standardSize(null) → NullPointerException")
    void shouldThrowWhenFormatIsNull() {
        assertThrows(NullPointerException.class,
                () -> PageSizeSettings.standardSize(null),
                "null format should throw NullPointerException");
    }
}
