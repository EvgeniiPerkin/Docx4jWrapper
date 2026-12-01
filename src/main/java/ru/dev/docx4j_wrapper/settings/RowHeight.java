package ru.dev.docx4j_wrapper.settings;

import java.math.BigInteger;

import ru.dev.docx4j_wrapper.settings.enums.RowHeightRule;

/**
 * Высота строки таблицы.
 *
 * <p>Значение задаётся в twips (1/20 пункта). {@code null} означает
 * «не задано» — высота строки не фиксируется.</p>
 */
public class RowHeight {

    private final BigInteger value;
    private final RowHeightRule rule;

    public RowHeight(BigInteger value, RowHeightRule rule) {
        this.value = value;
        this.rule = rule;
    }

    public BigInteger getValue() {
        return value;
    }

    public RowHeightRule getRule() {
        return rule;
    }
}
