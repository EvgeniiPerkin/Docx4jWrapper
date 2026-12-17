package ru.dev.docx4j_wrapper.settings;

/**
 * Толщина границ таблицы в пунктах (pt).
 *
 * <p>Шесть независимых {@code Double}-значений; {@code null} = «не задано».
 * Значения должны быть больше нуля (иначе {@code IllegalArgumentException}).</p>
 */
public final class BorderSize {

    private final Double top;
    private final Double bottom;
    private final Double left;
    private final Double right;
    private final Double insideH;
    private final Double insideV;

    public BorderSize(
            Double top,
            Double bottom,
            Double left,
            Double right,
            Double insideH,
            Double insideV) {
        this.top = requirePositive(top, "top");
        this.bottom = requirePositive(bottom, "bottom");
        this.left = requirePositive(left, "left");
        this.right = requirePositive(right, "right");
        this.insideH = requirePositive(insideH, "insideH");
        this.insideV = requirePositive(insideV, "insideV");
    }

    private static Double requirePositive(Double value, String name) {
        if (value != null && value <= 0) {
            throw new IllegalArgumentException(name + " must be greater than zero");
        }
        return value;
    }

    public Double getTop() {
        return top;
    }

    public Double getBottom() {
        return bottom;
    }

    public Double getLeft() {
        return left;
    }

    public Double getRight() {
        return right;
    }

    public Double getInsideH() {
        return insideH;
    }

    public Double getInsideV() {
        return insideV;
    }
}
