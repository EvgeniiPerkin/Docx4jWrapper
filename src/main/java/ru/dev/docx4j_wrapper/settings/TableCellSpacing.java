package ru.dev.docx4j_wrapper.settings;

import java.math.BigInteger;

/**
 * Интервал между ячейками таблицы.
 *
 * <p>Значение задаётся в twips (1/20 пункта) — расстояние между ячейками.
 * {@code null} означает «не задано» — интервал не применяется.</p>
 */
public class TableCellSpacing {

    private final BigInteger value;

    public TableCellSpacing(BigInteger value) {
        this.value = value;
    }

    public BigInteger getValue() {
        return value;
    }
}
