package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("TableCellSpacing тесты")
public class TableCellSpacingTest {

    @Test
    @DisplayName("Сохраняет переданное значение")
    void shouldStoreValue() {
        TableCellSpacing spacing = new TableCellSpacing(BigInteger.valueOf(100));

        assertEquals(BigInteger.valueOf(100), spacing.getValue());
    }

    @Test
    @DisplayName("Поддерживает нулевые и отрицательные значения")
    void shouldSupportZeroAndNegativeValues() {
        TableCellSpacing zero = new TableCellSpacing(BigInteger.ZERO);
        TableCellSpacing negative = new TableCellSpacing(BigInteger.valueOf(-10));

        assertEquals(BigInteger.ZERO, zero.getValue());
        assertEquals(BigInteger.valueOf(-10), negative.getValue());
    }
}
