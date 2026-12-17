package ru.dev.docx4j_wrapper.settings;

import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;
import ru.dev.docx4j_wrapper.settings.enums.TextVerticalAlignment;
import ru.dev.docx4j_wrapper.settings.enums.UnderlineType;

/**
 * Символьное форматирование текста (свойства {@code w:rPr} run'а).
 *
 * <p>Неизменяемая модель. Все поля {@code nullable}: {@code null} —
 * «свойство не задано» (наследуется). Булевы поля ({@code bold},
 * {@code italic}, {@code underline}, {@code strikethrough},
 * {@code doubleStrikethrough}) имеют трёхзначную семантику:
 * {@code true} — включить, {@code false} — явно выключить,
 * {@code null} — не задавать.</p>
 */
public class TextStyle {

    private final Double fontSize;
    private final String fontName;
    private final Boolean bold;
    private final Boolean italic;
    private final Boolean underline;
    private final String color;
    private final Boolean strikethrough;
    private final Boolean doubleStrikethrough;
    private final String highlight;
    private final UnderlineType underlineType;
    private final TextVerticalAlignment verticalAlignment;

    /**
     * Конструктор базового формата (исторический контракт).
     *
     * <p>Расширенные свойства ({@code strikethrough},
     * {@code doubleStrikethrough}, {@code highlight},
     * {@code underlineType}, {@code verticalAlignment}) остаются
     * {@code null} («не задано»). Для полного набора свойств используйте
     * {@link #TextStyle(TextStyleBuilder)} или {@code TextStyleBuilder}.</p>
     *
     * @param fontSize размер шрифта в пунктах; {@code null} — не задан
     * @param fontName имя шрифта; {@code null} — не задан
     * @param bold полужирный; {@code null} — не задан
     * @param italic курсив; {@code null} — не задан
     * @param underline подчёркнутый; {@code null} — не задан
     * @param color цвет текста в HEX RGB (6 символов); {@code null} — не задан
     */
    public TextStyle(
            Double fontSize,
            String fontName,
            Boolean bold,
            Boolean italic,
            Boolean underline,
            String color) {

        this(fontSize, fontName, bold, italic, underline, color,
                null, null, null, null, null);
    }

    /**
     * Приватный конструктор полного набора свойств.
     */
    private TextStyle(
            Double fontSize,
            String fontName,
            Boolean bold,
            Boolean italic,
            Boolean underline,
            String color,
            Boolean strikethrough,
            Boolean doubleStrikethrough,
            String highlight,
            UnderlineType underlineType,
            TextVerticalAlignment verticalAlignment) {

        this.fontSize = fontSize;
        this.fontName = fontName;
        this.bold = bold;
        this.italic = italic;
        this.underline = underline;
        this.color = color;
        this.strikethrough = strikethrough;
        this.doubleStrikethrough = doubleStrikethrough;
        this.highlight = highlight;
        this.underlineType = underlineType;
        this.verticalAlignment = verticalAlignment;
    }

    /**
     * Копирует свойства из билдера.
     *
     * <p>Предпочтительный способ создания {@code TextStyle} с полным
     * набором свойств.</p>
     *
     * @param builder билдер, содержащий свойства формата
     * @throws NullPointerException если {@code builder} — {@code null}
     */
    public TextStyle(TextStyleBuilder builder) {
        this(builder.getFontSize(), builder.getFontName(),
                builder.getBold(), builder.getItalic(),
                builder.getUnderline(), builder.getColor(),
                builder.getStrikethrough(), builder.getDoubleStrikethrough(),
                builder.getHighlight(), builder.getUnderlineType(),
                builder.getVerticalAlignment());
    }

    public Double getFontSize() {
        return fontSize;
    }

    public String getFontName() {
        return fontName;
    }

    public Boolean getBold() {
        return bold;
    }

    public Boolean getItalic() {
        return italic;
    }

    public Boolean getUnderline() {
        return underline;
    }

    public String getColor() {
        return color;
    }

    public Boolean getStrikethrough() {
        return strikethrough;
    }

    public Boolean getDoubleStrikethrough() {
        return doubleStrikethrough;
    }

    public String getHighlight() {
        return highlight;
    }

    public UnderlineType getUnderlineType() {
        return underlineType;
    }

    public TextVerticalAlignment getVerticalAlignment() {
        return verticalAlignment;
    }
}
