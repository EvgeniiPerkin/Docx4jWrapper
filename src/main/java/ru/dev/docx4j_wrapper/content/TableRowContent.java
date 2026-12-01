package ru.dev.docx4j_wrapper.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.RowHeight;

public final class TableRowContent implements ContentBlock {

    private final List<TableCellContent> cells;
    private final RowHeight height;

    public TableRowContent(List<TableCellContent> cells) {
        this(cells, null);
    }

    public TableRowContent(List<TableCellContent> cells, RowHeight height) {

        Objects.requireNonNull(cells, "Cells must not be null");

        if (cells.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Cells must not contain null elements");
        }

        this.cells = Collections.unmodifiableList(new ArrayList<>(cells));
        this.height = height;
    }

    public List<TableCellContent> getCells() {
        return cells;
    }

    public RowHeight getHeight() {
        return height;
    }
}
