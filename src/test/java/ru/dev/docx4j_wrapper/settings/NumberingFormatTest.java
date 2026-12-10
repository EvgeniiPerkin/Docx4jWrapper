package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.docx4j.wml.NumberFormat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.NumberingFormat;

@DisplayName("NumberingFormat тесты")
public class NumberingFormatTest {

    // =====================================================================
    // 1. Состав enum'а
    // =====================================================================

    @Test
    @DisplayName("состав enum'а — ровно 7 значений в заданном порядке")
    void shouldContainExactlySevenValuesInOrder() {
        List<NumberingFormat> expected = List.of(
                NumberingFormat.DECIMAL,
                NumberingFormat.DECIMAL_ZERO,
                NumberingFormat.UPPER_ROMAN,
                NumberingFormat.LOWER_ROMAN,
                NumberingFormat.UPPER_LETTER,
                NumberingFormat.LOWER_LETTER,
                NumberingFormat.BULLET);

        assertEquals(expected, Arrays.asList(NumberingFormat.values()));
    }

    // =====================================================================
    // 2. Строковые значения OOXML
    // =====================================================================

    @Test
    @DisplayName("getValue возвращает канонические значения OOXML")
    void shouldReturnOoxmlValues() {
        assertEquals("decimal", NumberingFormat.DECIMAL.getValue());
        assertEquals("decimalZero", NumberingFormat.DECIMAL_ZERO.getValue());
        assertEquals("upperRoman", NumberingFormat.UPPER_ROMAN.getValue());
        assertEquals("lowerRoman", NumberingFormat.LOWER_ROMAN.getValue());
        assertEquals("upperLetter", NumberingFormat.UPPER_LETTER.getValue());
        assertEquals("lowerLetter", NumberingFormat.LOWER_LETTER.getValue());
        assertEquals("bullet", NumberingFormat.BULLET.getValue());
    }

    // =====================================================================
    // 3. Маппинг в docx4j NumberFormat
    // =====================================================================

    @Test
    @DisplayName("каждое значение маппится на корректный docx4j NumberFormat")
    void shouldMapToCorrectDocx4jNumberFormat() {
        assertEquals(NumberFormat.DECIMAL,
                NumberFormat.fromValue(NumberingFormat.DECIMAL.getValue()));
        assertEquals(NumberFormat.DECIMAL_ZERO,
                NumberFormat.fromValue(NumberingFormat.DECIMAL_ZERO.getValue()));
        assertEquals(NumberFormat.UPPER_ROMAN,
                NumberFormat.fromValue(NumberingFormat.UPPER_ROMAN.getValue()));
        assertEquals(NumberFormat.LOWER_ROMAN,
                NumberFormat.fromValue(NumberingFormat.LOWER_ROMAN.getValue()));
        assertEquals(NumberFormat.UPPER_LETTER,
                NumberFormat.fromValue(NumberingFormat.UPPER_LETTER.getValue()));
        assertEquals(NumberFormat.LOWER_LETTER,
                NumberFormat.fromValue(NumberingFormat.LOWER_LETTER.getValue()));
        assertEquals(NumberFormat.BULLET,
                NumberFormat.fromValue(NumberingFormat.BULLET.getValue()));
    }
}
