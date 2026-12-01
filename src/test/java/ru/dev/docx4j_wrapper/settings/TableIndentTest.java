package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("TableIndent тесты")
public class TableIndentTest {

    @Test
    @DisplayName("Сохраняет переданное значение")
    void shouldStoreValue() {
        TableIndent indent = new TableIndent(BigInteger.valueOf(720));

        assertEquals(BigInteger.valueOf(720), indent.getValue());
    }

    @Test
    @DisplayName("Поддерживает нулевые и отрицательные значения")
    void shouldSupportZeroAndNegativeValues() {
        TableIndent zero = new TableIndent(BigInteger.ZERO);
        TableIndent negative = new TableIndent(BigInteger.valueOf(-10));

        assertEquals(BigInteger.ZERO, zero.getValue());
        assertEquals(BigInteger.valueOf(-10), negative.getValue());
    }
}
