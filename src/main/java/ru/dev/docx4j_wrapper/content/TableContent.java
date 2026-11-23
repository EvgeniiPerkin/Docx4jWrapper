package ru.dev.docx4j_wrapper.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class TableContent implements ContentBlock {
    
    private final List<TableRowContent> rows;

    public TableContent(List<TableRowContent> rows) {

        Objects.requireNonNull(rows, "Rows must not be null");

        if (rows.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Rows must not contain null elements");
        }

        this.rows = Collections.unmodifiableList(new ArrayList<>(rows));
    }

    public List<TableRowContent> getRows() {
        return rows;
    }
}
