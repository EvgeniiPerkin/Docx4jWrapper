package ru.dev.docx4j_wrapper.settings;

import ru.dev.docx4j_wrapper.settings.enums.TableAlignment;

/**
 * Настройки таблицы.
 *
 * <p>Ширина (проценты или см — {@code widthCm} взаимоисключающи),
 * выравнивание, общие границы, индивидуальные границы и их толщина,
 * отступ и интервал ячеек.</p>
 */
public class TableSettings {

    private final Double width;
    private final Double widthCm;
    private final TableAlignment alignment;
    private final Boolean borders;
    private final TableIndent indent;
    private final TableCellSpacing cellSpacing;
    private final TableBorders tableBorders;
    private final BorderSize borderSize;
    private final BorderColor borderColor;
    private final TablePosition position;

    public TableSettings(
            Double width,
            TableAlignment alignment,
            Boolean borders) {
        this(width, alignment, borders, null, null, null, null);
    }

    public TableSettings(
            Double width,
            TableAlignment alignment,
            Boolean borders,
            TableIndent indent) {
        this(width, alignment, borders, indent, null, null, null);
    }

    public TableSettings(
            Double width,
            TableAlignment alignment,
            Boolean borders,
            TableIndent indent,
            TableCellSpacing cellSpacing) {
        this(width, alignment, borders, indent, cellSpacing, null, null);
    }

    public TableSettings(
            Double width,
            TableAlignment alignment,
            Boolean borders,
            TableIndent indent,
            TableCellSpacing cellSpacing,
            TableBorders tableBorders) {
        this(width, alignment, borders, indent, cellSpacing, tableBorders, null);
    }

    public TableSettings(
            Double width,
            TableAlignment alignment,
            Boolean borders,
            TableIndent indent,
            TableCellSpacing cellSpacing,
            TableBorders tableBorders,
            BorderSize borderSize) {
        this(width, alignment, borders, indent, cellSpacing, tableBorders, borderSize, null);
    }

    public TableSettings(
            Double width,
            TableAlignment alignment,
            Boolean borders,
            TableIndent indent,
            TableCellSpacing cellSpacing,
            TableBorders tableBorders,
            BorderSize borderSize,
            BorderColor borderColor) {
        this(width, alignment, borders, indent, cellSpacing,
                tableBorders, borderSize, borderColor, null);
    }

    public TableSettings(
            Double width,
            TableAlignment alignment,
            Boolean borders,
            TableIndent indent,
            TableCellSpacing cellSpacing,
            TableBorders tableBorders,
            BorderSize borderSize,
            BorderColor borderColor,
            Double widthCm) {
        this(width, alignment, borders, indent, cellSpacing,
                tableBorders, borderSize, borderColor, widthCm, null);
    }

    public TableSettings(
            Double width,
            TableAlignment alignment,
            Boolean borders,
            TableIndent indent,
            TableCellSpacing cellSpacing,
            TableBorders tableBorders,
            BorderSize borderSize,
            BorderColor borderColor,
            Double widthCm,
            TablePosition position) {
        this.width = width;
        this.widthCm = widthCm;
        this.alignment = alignment;
        this.borders = borders;
        this.indent = indent;
        this.cellSpacing = cellSpacing;
        this.tableBorders = tableBorders;
        this.borderSize = borderSize;
        this.borderColor = borderColor;
        this.position = position;
    }

    public Double getWidth() {
        return width;
    }

    public Double getWidthCm() {
        return widthCm;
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

    public TableCellSpacing getCellSpacing() {
        return cellSpacing;
    }

    public TableBorders getTableBorders() {
        return tableBorders;
    }

    public BorderSize getBorderSize() {
        return borderSize;
    }

    public BorderColor getBorderColor() {
        return borderColor;
    }

    public TablePosition getPosition() {
        return position;
    }
}
