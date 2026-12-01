package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.RowHeightRule;

@DisplayName("RowHeight тесты")
public class RowHeightTest {

    @Test
    @DisplayName("Сохраняет переданные значение и правило")
    void shouldStoreValueAndRule() {
        RowHeight height = new RowHeight(
                BigInteger.valueOf(500),
                RowHeightRule.EXACT);

        assertEquals(BigInteger.valueOf(500), height.getValue());
        assertEquals(RowHeightRule.EXACT, height.getRule());
    }

    @Test
    @DisplayName("Поддерживает все варианты правила высоты")
    void shouldSupportAllRules() {
        BigInteger value = BigInteger.valueOf(300);

        assertEquals(RowHeightRule.AUTO,
                new RowHeight(value, RowHeightRule.AUTO).getRule());
        assertEquals(RowHeightRule.AT_LEAST,
                new RowHeight(value, RowHeightRule.AT_LEAST).getRule());
        assertEquals(RowHeightRule.EXACT,
                new RowHeight(value, RowHeightRule.EXACT).getRule());
    }

    @Test
    @DisplayName("Поддерживает нулевые и отрицательные значения")
    void shouldSupportZeroAndNegativeValues() {
        RowHeight zero = new RowHeight(BigInteger.ZERO, RowHeightRule.AUTO);
        RowHeight negative = new RowHeight(
                BigInteger.valueOf(-10),
                RowHeightRule.AT_LEAST);

        assertEquals(BigInteger.ZERO, zero.getValue());
        assertEquals(BigInteger.valueOf(-10), negative.getValue());
    }
}
