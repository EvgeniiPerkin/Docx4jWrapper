package ru.dev.docx4j_wrapper.settings;

import java.math.BigInteger;

/**
 * Отступ таблицы слева.
 *
 * <p>Значение задаётся в twips (1/20 пункта) — расстояние от левого поля
 * до таблицы. {@code null} означает «не задано» — отступ не применяется.</p>
 */
public class TableIndent {

    private final BigInteger value;

    public TableIndent(BigInteger value) {
        this.value = value;
    }

    public BigInteger getValue() {
        return value;
    }
}
