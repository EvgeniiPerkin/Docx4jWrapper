package ru.dev.docx4j_wrapper.settings;

/**
 * Цвет границ таблицы.
 *
 * <p>Каждая из шести сторон задаётся независимо. Значение — HEX RGB
 * (ровно 6 символов, без {@code #}). {@code null} означает
 * «цвет не задан» — граница наследует цвет по умолчанию.</p>
 *
 * <p>Модель не выполняет валидацию формата и нормализацию регистра —
 * значение сохраняется в исходном виде. Приведение к uppercase и проверка
 * формата выполняются в {@code TableBuilder}.</p>
 */
public final class BorderColor {

    private final String top;
    private final String bottom;
    private final String left;
    private final String right;
    private final String insideH;
    private final String insideV;

    public BorderColor(
            String top,
            String bottom,
            String left,
            String right,
            String insideH,
            String insideV) {
        this.top = top;
        this.bottom = bottom;
        this.left = left;
        this.right = right;
        this.insideH = insideH;
        this.insideV = insideV;
    }

    public String getTop() {
        return top;
    }

    public String getBottom() {
        return bottom;
    }

    public String getLeft() {
        return left;
    }

    public String getRight() {
        return right;
    }

    public String getInsideH() {
        return insideH;
    }

    public String getInsideV() {
        return insideV;
    }
}
