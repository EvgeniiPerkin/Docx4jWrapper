package ru.dev.docx4j_wrapper.settings;

import ru.dev.docx4j_wrapper.settings.enums.TableAlignment;

public class TableSettings {

    private final Double width;
    private final TableAlignment alignment;
    private final Boolean borders;
    private final TableIndent indent;

    public TableSettings(
            Double width,
            TableAlignment alignment,
            Boolean borders) {
        this(width, alignment, borders, null);
    }

    public TableSettings(
            Double width,
            TableAlignment alignment,
            Boolean borders,
            TableIndent indent) {
        this.width = width;
        this.alignment = alignment;
        this.borders = borders;
        this.indent = indent;
    }

    public Double getWidth() {
        return width;
    }

    public TableAlignment getAlignment() {
        return alignment;
    }

    public Boolean getBorders() {
        return borders;
    }

    public TableIndent getIndent() {
        return indent;
    }
}
