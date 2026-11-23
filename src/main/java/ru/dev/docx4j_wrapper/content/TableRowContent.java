package ru.dev.docx4j_wrapper.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class TableRowContent implements ContentBlock {

    private final List<TableCellContent> cells;

    public TableRowContent(List<TableCellContent> cells) {

        Objects.requireNonNull(cells, "Cells must not be null");

        if (cells.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Cells must not contain null elements");
        }

        this.cells = Collections.unmodifiableList(new ArrayList<>(cells));
    }

    public List<TableCellContent> getCells() {
        return cells;
    }
}
