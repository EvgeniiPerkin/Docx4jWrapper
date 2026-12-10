package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.NumberSuffix;

@DisplayName("NumberSuffix тесты")
public class NumberSuffixTest {

    // =====================================================================
    // 1. Состав enum'а
    // =====================================================================

    @Test
    @DisplayName("состав enum'а — ровно 3 значения в заданном порядке")
    void shouldContainExactlyThreeValuesInOrder() {
        List<NumberSuffix> expected = List.of(
                NumberSuffix.TAB,
                NumberSuffix.SPACE,
                NumberSuffix.NOTHING);

        assertEquals(expected, Arrays.asList(NumberSuffix.values()));
    }

    // =====================================================================
    // 2. Строковые значения OOXML
    // =====================================================================

    @Test
    @DisplayName("getValue возвращает канонические значения OOXML")
    void shouldReturnOoxmlValues() {
        assertEquals("tab", NumberSuffix.TAB.getValue());
        assertEquals("space", NumberSuffix.SPACE.getValue());
        assertEquals("nothing", NumberSuffix.NOTHING.getValue());
    }
}
