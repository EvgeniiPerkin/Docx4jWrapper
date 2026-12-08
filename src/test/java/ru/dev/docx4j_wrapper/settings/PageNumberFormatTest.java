package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.docx4j.wml.NumberFormat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.PageNumberFormat;

@DisplayName("PageNumberFormat тесты")
public class PageNumberFormatTest {

    // =====================================================================
    // 1. Состав enum'а
    // =====================================================================

    @Test
    @DisplayName("состав enum'а — ровно 5 значений в заданном порядке")
    void shouldContainExactlyFiveValuesInOrder() {
        List<PageNumberFormat> expected = List.of(
                PageNumberFormat.DECIMAL,
                PageNumberFormat.UPPER_ROMAN,
                PageNumberFormat.LOWER_ROMAN,
                PageNumberFormat.UPPER_LETTER,
                PageNumberFormat.LOWER_LETTER);

        assertEquals(expected, Arrays.asList(PageNumberFormat.values()));
    }

    // =====================================================================
    // 2. Строковые значения OOXML
    // =====================================================================

    @Test
    @DisplayName("getValue возвращает канонические значения OOXML")
    void shouldReturnOoxmlValues() {
        assertEquals("decimal", PageNumberFormat.DECIMAL.getValue());
        assertEquals("upperRoman", PageNumberFormat.UPPER_ROMAN.getValue());
        assertEquals("lowerRoman", PageNumberFormat.LOWER_ROMAN.getValue());
        assertEquals("upperLetter", PageNumberFormat.UPPER_LETTER.getValue());
        assertEquals("lowerLetter", PageNumberFormat.LOWER_LETTER.getValue());
    }

    // =====================================================================
    // 3. Маппинг в docx4j NumberFormat
    // =====================================================================

    @Test
    @DisplayName("каждое значение маппится на корректный docx4j NumberFormat")
    void shouldMapToCorrectDocx4jNumberFormat() {
        assertEquals(NumberFormat.DECIMAL,
                NumberFormat.fromValue(PageNumberFormat.DECIMAL.getValue()));
        assertEquals(NumberFormat.UPPER_ROMAN,
                NumberFormat.fromValue(PageNumberFormat.UPPER_ROMAN.getValue()));
        assertEquals(NumberFormat.LOWER_ROMAN,
                NumberFormat.fromValue(PageNumberFormat.LOWER_ROMAN.getValue()));
        assertEquals(NumberFormat.UPPER_LETTER,
                NumberFormat.fromValue(PageNumberFormat.UPPER_LETTER.getValue()));
        assertEquals(NumberFormat.LOWER_LETTER,
                NumberFormat.fromValue(PageNumberFormat.LOWER_LETTER.getValue()));
    }
}
