package ru.dev.docx4j_wrapper.builder;

import java.util.Locale;
import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.TextStyle;

/**
 * Fluent-строитель {@link TextStyle}.
 *
 * <p>Все поля необязательны: неустановленные поля остаются
 * {@code null} («не задано»). {@code bold()}, {@code italic()}
 * и {@code underline()} принимают явные {@code true} и
 * {@code false}.</p>
 */
public final class TextStyleBuilder {

    private Double fontSize;
    private String fontName;
    private Boolean bold;
    private Boolean italic;
    private Boolean underline;
    private String color;

    /**
     * Задаёт размер шрифта в пунктах.
     *
     * @param fontSize размер шрифта; должен быть больше 0
     * @return этот builder
     * @throws IllegalArgumentException если значение не больше 0
     */
    public TextStyleBuilder fontSize(double fontSize) {
        if (fontSize <= 0) {
            throw new IllegalArgumentException(
                    "Font size must be greater than 0");
        }
        this.fontSize = fontSize;
        return this;
    }

    /**
     * Задаёт имя шрифта.
     *
     * @param fontName имя шрифта; не пустое
     * @return этот builder
     */
    public TextStyleBuilder fontName(String fontName) {
        Objects.requireNonNull(fontName, "fontName must not be null");
        if (fontName.isBlank()) {
            throw new IllegalArgumentException(
                    "Font name must not be blank");
        }
        this.fontName = fontName;
        return this;
    }

    /**
     * Включает полужирное начертание.
     *
     * @return этот builder
     */
    public TextStyleBuilder bold() {
        this.bold = true;
        return this;
    }

    /**
     * Задаёт полужирное начертание явно.
     *
     * @param bold {@code true} — включить, {@code false} — выключить
     * @return этот builder
     */
    public TextStyleBuilder bold(boolean bold) {
        this.bold = bold;
        return this;
    }

    /**
     * Включает курсив.
     *
     * @return этот builder
     */
    public TextStyleBuilder italic() {
        this.italic = true;
        return this;
    }

    /**
     * Задаёт курсив явно.
     *
     * @param italic {@code true} — включить, {@code false} — выключить
     * @return этот builder
     */
    public TextStyleBuilder italic(boolean italic) {
        this.italic = italic;
        return this;
    }

    /**
     * Включает подчёркивание.
     *
     * @return этот builder
     */
    public TextStyleBuilder underline() {
        this.underline = true;
        return this;
    }

    /**
     * Задаёт подчёркивание явно.
     *
     * @param underline {@code true} — включить, {@code false} — выключить
     * @return этот builder
     */
    public TextStyleBuilder underline(boolean underline) {
        this.underline = underline;
        return this;
    }

    /**
     * Задаёт цвет текста в формате HEX RGB (6 символов).
     *
     * @param color цвет; например, {@code "FF0000"}
     * @return этот builder
     * @throws IllegalArgumentException если значение не является
     *                                  6-значным HEX-числом
     */
    public TextStyleBuilder color(String color) {
        Objects.requireNonNull(color, "color must not be null");
        if (!color.matches("[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException(
                    "color must be a 6-digit hex value");
        }
        this.color = color.toUpperCase(Locale.ROOT);
        return this;
    }

    /**
     * Собирает {@link TextStyle}.
     *
     * @return неизменяемый стиль; неустановленные поля — {@code null}
     */
    public TextStyle build() {
        return new TextStyle(
                fontSize, fontName, bold, italic, underline, color);
    }
}