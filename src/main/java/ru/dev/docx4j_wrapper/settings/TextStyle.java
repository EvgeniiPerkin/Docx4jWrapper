package ru.dev.docx4j_wrapper.settings;

public class TextStyle {

    private final Double fontSize;
    private final String fontName;
    private final Boolean bold;
    private final Boolean italic;
    private final Boolean underline;
    private final String color;

    public TextStyle(
            Double fontSize,
            String fontName,
            Boolean bold,
            Boolean italic,
            Boolean underline,
            String color) {

        this.fontSize = fontSize;
        this.fontName = fontName;
        this.bold = bold;
        this.italic = italic;
        this.underline = underline;
        this.color = color;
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
}
