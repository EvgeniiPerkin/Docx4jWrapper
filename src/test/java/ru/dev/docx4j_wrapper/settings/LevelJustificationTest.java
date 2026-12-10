package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.docx4j.wml.JcEnumeration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.LevelJustification;

@DisplayName("LevelJustification тесты")
public class LevelJustificationTest {

    // =====================================================================
    // 1. Состав enum'а
    // =====================================================================

    @Test
    @DisplayName("состав enum'а — ровно 3 значения в заданном порядке")
    void shouldContainExactlyThreeValuesInOrder() {
        List<LevelJustification> expected = List.of(
                LevelJustification.LEFT,
                LevelJustification.CENTER,
                LevelJustification.RIGHT);

        assertEquals(expected, Arrays.asList(LevelJustification.values()));
    }

    // =====================================================================
    // 2. Строковые значения OOXML
    // =====================================================================

    @Test
    @DisplayName("getValue возвращает канонические значения OOXML")
    void shouldReturnOoxmlValues() {
        assertEquals("left", LevelJustification.LEFT.getValue());
        assertEquals("center", LevelJustification.CENTER.getValue());
        assertEquals("right", LevelJustification.RIGHT.getValue());
    }

    // =====================================================================
    // 3. Маппинг в docx4j JcEnumeration
    // =====================================================================

    @Test
    @DisplayName("каждое значение маппится на корректный docx4j JcEnumeration")
    void shouldMapToCorrectDocx4jJcEnumeration() {
        assertEquals(JcEnumeration.LEFT,
                JcEnumeration.fromValue(LevelJustification.LEFT.getValue()));
        assertEquals(JcEnumeration.CENTER,
                JcEnumeration.fromValue(LevelJustification.CENTER.getValue()));
        assertEquals(JcEnumeration.RIGHT,
                JcEnumeration.fromValue(LevelJustification.RIGHT.getValue()));
    }
}
