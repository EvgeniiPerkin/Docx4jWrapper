package ru.dev.docx4j_wrapper.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;

public final class TableBuilder {

    private final List<TableRowContent> rows = new ArrayList<>();

    public TableBuilder add(TableRowContent row) {
        Objects.requireNonNull(row, "TableRowContent must not be null");
        rows.add(row);
        return this;
    }

    public TableContent build() {
        return new TableContent(rows);
    }
}
