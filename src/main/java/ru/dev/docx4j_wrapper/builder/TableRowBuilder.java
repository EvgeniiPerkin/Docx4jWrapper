package ru.dev.docx4j_wrapper.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;

public final class TableRowBuilder {

    private final List<TableCellContent> cells = new ArrayList<>();

    public TableRowBuilder add(TableCellContent cell) {
        Objects.requireNonNull(cell, "TableCellContent must not be null");
        cells.add(cell);
        return this;
    }

    public TableRowContent build() {
        return new TableRowContent(cells);
    }    
}
