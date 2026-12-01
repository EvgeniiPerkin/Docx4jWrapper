package ru.dev.docx4j_wrapper.settings;

/**
 * Границы таблицы.
 *
 * <p>Каждая из шести сторон задаётся независимо. Трёхзначная семантика:</p>
 * <ul>
 *   <li>{@code true} — явно включить границу;</li>
 *   <li>{@code false} — явно отключить границу;</li>
 *   <li>{@code null} — не задавать эту границу (наследовать значение по умолчанию).</li>
 * </ul>
 */
public class TableBorders {

    private final Boolean top;
    private final Boolean bottom;
    private final Boolean left;
    private final Boolean right;
    private final Boolean insideH;
    private final Boolean insideV;

    public TableBorders(
            Boolean top,
            Boolean bottom,
            Boolean left,
            Boolean right,
            Boolean insideH,
            Boolean insideV) {
        this.top = top;
        this.bottom = bottom;
        this.left = left;
        this.right = right;
        this.insideH = insideH;
        this.insideV = insideV;
    }

    public Boolean getTop() {
        return top;
    }

    public Boolean getBottom() {
        return bottom;
    }

    public Boolean getLeft() {
        return left;
    }

    public Boolean getRight() {
        return right;
    }

    public Boolean getInsideH() {
        return insideH;
    }

    public Boolean getInsideV() {
        return insideV;
    }
}
