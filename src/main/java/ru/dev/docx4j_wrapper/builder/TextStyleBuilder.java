package ru.dev.docx4j_wrapper.builder;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.TextVerticalAlignment;
import ru.dev.docx4j_wrapper.settings.enums.UnderlineType;

/**
 * Fluent-строитель {@link TextStyle}.
 *
 * <p>Все поля необязательны: неустановленные поля остаются
 * {@code null} («не задано»). {@code bold()}, {@code italic()}
 * и {@code underline()} принимают явные {@code true} и
 * {@code false}.</p>
 */
public final class TextStyleBuilder {

    /** Допустимые имена подсветки ({@code w:highlight}), OOXML ST_Highlight. */
    private static final Set<String> HIGHLIGHT_COLORS = Set.of(
            "black", "blue", "cyan", "darkblue", "darkcyan",
            "darkgray", "darkgreen", "darkmagenta", "darkred",
            "darkyellow", "green", "lightgray", "magenta", "none",
            "red", "white", "yellow");

    private Double fontSize;
    private String fontName;
    private Boolean bold;
    private Boolean italic;
    private Boolean underline;
    private String color;
    private Boolean strikethrough;
    private Boolean doubleStrikethrough;
    private String highlight;
    private UnderlineType underlineType;
    private TextVerticalAlignment verticalAlignment;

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
     * Включает зачёркивание.
     *
     * @return этот builder
     */
    public TextStyleBuilder strikethrough() {
        this.strikethrough = true;
        return this;
    }

    /**
     * Задаёт зачёркивание явно ({@code w:strike}).
     *
     * @param strikethrough {@code true} — включить, {@code false} — выключить
     * @return этот builder
     */
    public TextStyleBuilder strikethrough(boolean strikethrough) {
        this.strikethrough = strikethrough;
        return this;
    }

    /**
     * Включает двойное зачёркивание ({@code w:dstrike}).
     *
     * <p>Отдельное свойство от {@link #strikethrough()}: в OOXML это
     * разные элементы; {@code w:dstrike} имеет приоритет над
     * {@code w:strike}.</p>
     *
     * @return этот builder
     */
    public TextStyleBuilder doubleStrikethrough() {
        this.doubleStrikethrough = true;
        return this;
    }

    /**
     * Задаёт двойное зачёркивание явно ({@code w:dstrike}).
     *
     * @param doubleStrikethrough {@code true} — включить,
     *        {@code false} — выключить
     * @return этот builder
     */
    public TextStyleBuilder doubleStrikethrough(boolean doubleStrikethrough) {
        this.doubleStrikethrough = doubleStrikethrough;
        return this;
    }

    /**
     * Задаёт цвет подсветки текста ({@code w:highlight}).
     *
     * <p>Допустимые значения — имена OOXML ST_Highlight: {@code black},
     * {@code blue}, {@code cyan}, {@code darkBlue}, {@code darkCyan},
     * {@code darkGray}, {@code darkGreen}, {@code darkMagenta},
     * {@code darkRed}, {@code darkYellow}, {@code green},
     * {@code lightGray}, {@code magenta}, {@code none}, {@code red},
     * {@code white}, {@code yellow}. Регистр не важен.
     *
     * @param highlight имя цвета подсветки; не пустое
     * @return этот builder
     * @throws IllegalArgumentException если значение не входит в список
     *         допустимых имён
     */
    public TextStyleBuilder highlight(String highlight) {
        Objects.requireNonNull(highlight, "highlight must not be null");
        String normalized = highlight.toLowerCase(Locale.ROOT);
        if (!HIGHLIGHT_COLORS.contains(normalized)) {
            throw new IllegalArgumentException(
                    "highlight must be a valid ST_Highlight color name");
        }
        this.highlight = normalized;
        return this;
    }

    /**
     * Задаёт тип подчёркивания ({@code w:u/@w:val}).
     *
     * <p>Имеет приоритет над {@link #underline()}/{@link #underline(boolean)}:
     * если задан {@code underlineType}, он определяет результат
     * независимо от {@code underline}.</p>
     *
     * @param underlineType тип подчёркивания; {@code null} — «не задано»
     * @return этот builder
     */
    public TextStyleBuilder underlineType(UnderlineType underlineType) {
        this.underlineType = underlineType;
        return this;
    }

    /**
     * Задаёт вертикальное выравнивание текста ({@code w:vertAlign}).
     *
     * @param verticalAlignment выравнивание; {@code null} — «не задано»
     * @return этот builder
     */
    public TextStyleBuilder verticalAlignment(
            TextVerticalAlignment verticalAlignment) {

        this.verticalAlignment = verticalAlignment;
        return this;
    }

    /** @return размер шрифта или {@code null}, если не задан */
    public Double getFontSize() {
        return fontSize;
    }

    /** @return имя шрифта или {@code null}, если не задано */
    public String getFontName() {
        return fontName;
    }

    /** @return полужирное начертание или {@code null}, если не задано */
    public Boolean getBold() {
        return bold;
    }

    /** @return курсив или {@code null}, если не задан */
    public Boolean getItalic() {
        return italic;
    }

    /** @return подчёркивание или {@code null}, если не задано */
    public Boolean getUnderline() {
        return underline;
    }

    /** @return цвет текста или {@code null}, если не задан */
    public String getColor() {
        return color;
    }

    /** @return зачёркивание или {@code null}, если не задано */
    public Boolean getStrikethrough() {
        return strikethrough;
    }

    /** @return двойное зачёркивание или {@code null}, если не задано */
    public Boolean getDoubleStrikethrough() {
        return doubleStrikethrough;
    }

    /** @return цвет подсветки или {@code null}, если не задан */
    public String getHighlight() {
        return highlight;
    }

    /** @return тип подчёркивания или {@code null}, если не задан */
    public UnderlineType getUnderlineType() {
        return underlineType;
    }

    /** @return вертикальное выравнивание или {@code null}, если не задано */
    public TextVerticalAlignment getVerticalAlignment() {
        return verticalAlignment;
    }

    /**
     * Собирает {@link TextStyle}.
     *
     * @return неизменяемый стиль; неустановленные поля — {@code null}
     */
    public TextStyle build() {
        return new TextStyle(this);
    }
}