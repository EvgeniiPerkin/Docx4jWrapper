package ru.dev.docx4j_wrapper.builder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;
import ru.dev.docx4j_wrapper.settings.BorderColor;
import ru.dev.docx4j_wrapper.settings.BorderSize;
import ru.dev.docx4j_wrapper.settings.TableBorders;
import ru.dev.docx4j_wrapper.settings.TableCellSpacing;
import ru.dev.docx4j_wrapper.settings.TableColumnSettings;
import ru.dev.docx4j_wrapper.settings.TableIndent;
import ru.dev.docx4j_wrapper.settings.TableSettings;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalMerge;
import ru.dev.docx4j_wrapper.settings.enums.TableAlignment;

public final class TableBuilder {
    private Double width;
    private TableAlignment alignment;
    private Boolean borders;
    private TableIndent indent;
    private TableCellSpacing cellSpacing;
    private TableBorders tableBorders;
    private BorderSize borderSize;
    private BorderColor borderColor;

    private final List<TableRowContent> rows = new ArrayList<>();
    private final List<TableColumnSettings> columns = new ArrayList<>();

    public TableBuilder add(TableRowContent row) {
        Objects.requireNonNull(row, "TableRowContent must not be null");
        rows.add(row);
        return this;
    }

    public TableBuilder width(double width) {
        if (width <= 0 || width > 100) {
            throw new IllegalArgumentException(
                "Table width must be greater than 0 and at most 100");
        }

        this.width = width;
        return this;
    }

    public TableBuilder alignment(TableAlignment alignment) {
        this.alignment = Objects.requireNonNull(
            alignment, "TableAlignment must not be null");
        return this;
    }

    public TableBuilder borders(boolean borders) {
        this.borders = borders;
        return this;
    }

    public TableBuilder indent(TableIndent indent) {
        this.indent = Objects.requireNonNull(indent, "indent");
        return this;
    }

    public TableBuilder cellSpacing(TableCellSpacing cellSpacing) {
        this.cellSpacing = Objects.requireNonNull(cellSpacing, "cellSpacing");
        return this;
    }

    public TableBuilder tableBorders(TableBorders tableBorders) {
        this.tableBorders = Objects.requireNonNull(tableBorders, "tableBorders");
        return this;
    }

    public TableBuilder borderSize(BorderSize borderSize) {
        this.borderSize = Objects.requireNonNull(borderSize, "borderSize must not be null");
        return this;
    }

    public TableBuilder borderColor(BorderColor borderColor) {
        Objects.requireNonNull(borderColor, "borderColor must not be null");

        this.borderColor = new BorderColor(
                normalizeColor(borderColor.getTop()),
                normalizeColor(borderColor.getBottom()),
                normalizeColor(borderColor.getLeft()),
                normalizeColor(borderColor.getRight()),
                normalizeColor(borderColor.getInsideH()),
                normalizeColor(borderColor.getInsideV())
        );

        return this;
    }

    private String normalizeColor(String color) {
        if (color == null) {
            return null;
        }

        if (!color.matches("[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException(
                    "color must be a 6-digit hex value");
        }

        return color.toUpperCase(Locale.ROOT);
    }

    public TableBuilder column(double width) {
        if (width <= 0 || width > 100) {
            throw new IllegalArgumentException(
                "Column width must be greater than 0 and at most 100");
        }

        columns.add(new TableColumnSettings(width));
        return this;
    }

    public TableContent build() {
        if (!columns.isEmpty()) {
            double totalWidth = columns.stream()
                    .mapToDouble(TableColumnSettings::getWidth)
                    .sum();

            if (Math.abs(totalWidth - 100.0) > 0.001) {
                throw new IllegalStateException(
                        "Total column width must equal 100%");
            }
        }

        if (!columns.isEmpty()) {
            for (TableRowContent row : rows) {
                int totalSpan = row.getCells().stream()
                        .mapToInt(
                                cell -> cell.getColumnSpan() == null
                                        ? 1
                                        : cell.getColumnSpan())
                        .sum();

                if (totalSpan != columns.size()) {
                    throw new IllegalStateException(
                            "Total cell column span must match the number of table columns");
                }
            }
        }

        validateVerticalMerges(rows);

        TableSettings settings = new TableSettings(
                width,
                alignment,
                borders,
                indent,
                cellSpacing,
                tableBorders,
                borderSize,
                borderColor
        );

        return new TableContent(rows, settings, columns);
    }

    private void validateVerticalMerges(List<TableRowContent> rows) {
        // Активные объединения предыдущей строки:
        // логическая начальная колонка -> columnSpan.
        // Донорами для CONTINUE могут быть только ячейки RESTART/CONTINUE
        // предыдущей строки, поэтому набор пересобирается на каждой строке.
        Map<Integer, Integer> activeMerges = new HashMap<>();

        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            List<TableCellContent> cells = rows.get(rowIndex).getCells();

            Map<Integer, Integer> currentMerges = new HashMap<>();
            int logicalColumn = 0;

            for (TableCellContent cell : cells) {
                int span = cell.getColumnSpan() == null
                        ? 1
                        : cell.getColumnSpan();
                CellVerticalMerge merge = cell.getVerticalMerge();

                if (merge == CellVerticalMerge.CONTINUE) {
                    Integer previousSpan = activeMerges.get(logicalColumn);

                    if (previousSpan == null || previousSpan != span) {
                        throw new IllegalStateException(
                                "CONTINUE cell at row " + rowIndex
                                        + ", column " + logicalColumn
                                        + " has no matching merge in the previous row");
                    }

                    currentMerges.put(logicalColumn, span);
                } else if (merge == CellVerticalMerge.RESTART) {
                    currentMerges.put(logicalColumn, span);
                }

                logicalColumn += span;
            }

            activeMerges = currentMerges;
        }
    }
}
