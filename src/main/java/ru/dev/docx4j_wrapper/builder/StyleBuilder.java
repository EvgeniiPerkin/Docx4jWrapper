package ru.dev.docx4j_wrapper.builder;

import ru.dev.docx4j_wrapper.settings.TextStyle;

/**
 * Флюентный билдер символьного форматирования {@code TextStyle}.
 *
 * <p>Размер шрифта (pt), имя шрифта, bold/italic/underline, цвет
 * (hex-6).</p>
 */
public final class StyleBuilder {

    private Double fontSize;
    private String fontName;
    private Boolean bold;
    private Boolean italic;
    private Boolean underline;
    private String color;

    public StyleBuilder fontSize(double fontSize) {
        if (fontSize <= 0) {
            throw new IllegalArgumentException("Font size must be greater than zero");
        }

        this.fontSize = fontSize;
        return this;
    }

    public StyleBuilder fontName(String fontName) {
        if (fontName == null || fontName.trim().isEmpty()) {
            throw new IllegalArgumentException("Font name must not be null or empty");
        }

        this.fontName = fontName;
        return this;
    }

    public StyleBuilder bold() {
        return bold(true);
    }

    public StyleBuilder bold(boolean bold) {
        this.bold = bold;
        return this;
    }

    public StyleBuilder italic() {
        return italic(true);
    }

    public StyleBuilder italic(boolean italic) {
        this.italic = italic;
        return this;
    }

    public StyleBuilder underline() {
        return underline(true);
    }

    public StyleBuilder underline(boolean underline) {
        this.underline = underline;
        return this;
    }

    public StyleBuilder color(String color) {
        if (color == null || !color.matches("[0-9A-Fa-f]{6}")) {
            throw new IllegalArgumentException("Color must be a six-character hexadecimal RGB value");
        }

        this.color = color.toUpperCase();
        return this;
    }

    public TextStyle build() {
        return new TextStyle(
                fontSize,
                fontName,
                bold,
                italic,
                underline,
                color
        );
    }
}
