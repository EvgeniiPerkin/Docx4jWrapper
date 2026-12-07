package ru.dev.docx4j_wrapper.settings;

import java.util.Locale;

/**
 * Цвет границ таблицы.
 *
 * <p>Каждая из шести сторон задаётся независимо. Значение — HEX RGB
 * (ровно 6 символов, без {@code #}). {@code null} означает
 * «цвет не задан» — граница наследует цвет по умолчанию.</p>
 *
 * <p>Конструктор проверяет формат каждого значения и приводит его к
 * uppercase: {@code null} сохраняется как есть, корректный шестизначный
 * HEX приводится к верхнему регистру, любое другое значение вызывает
 * {@link IllegalArgumentException}.</p>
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
        this.top = normalize(top);
        this.bottom = normalize(bottom);
        this.left = normalize(left);
        this.right = normalize(right);
        this.insideH = normalize(insideH);
        this.insideV = normalize(insideV);
    }

    private static String normalize(String color) {
        if (color == null) {
            return null;
        }

        if (!color.matches("[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException(
                    "color must be a 6-digit hex value");
        }

        return color.toUpperCase(Locale.ROOT);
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
