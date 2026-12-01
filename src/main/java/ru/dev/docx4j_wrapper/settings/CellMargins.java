package ru.dev.docx4j_wrapper.settings;

import java.math.BigInteger;

/**
 * Отступы содержимого внутри ячейки таблицы.
 *
 * <p>Значения задаются в twips (1/20 пункта). {@code null} означает
 * «не задано» — соответствующая сторона не затрагивается.</p>
 */
public class CellMargins {

    private final BigInteger top;
    private final BigInteger right;
    private final BigInteger bottom;
    private final BigInteger left;

    public CellMargins(
            BigInteger top,
            BigInteger right,
            BigInteger bottom,
            BigInteger left) {
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.left = left;
    }

    public BigInteger getTop() {
        return top;
    }

    public BigInteger getRight() {
        return right;
    }

    public BigInteger getBottom() {
        return bottom;
    }

    public BigInteger getLeft() {
        return left;
    }
}
