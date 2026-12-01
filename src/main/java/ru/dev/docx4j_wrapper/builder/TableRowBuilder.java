package ru.dev.docx4j_wrapper.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;
import ru.dev.docx4j_wrapper.settings.RowHeight;

public final class TableRowBuilder {

    private final List<TableCellContent> cells = new ArrayList<>();
    private RowHeight height;
    private Boolean repeatHeader;
    private Boolean cantSplit;

    public TableRowBuilder add(TableCellContent cell) {
        Objects.requireNonNull(cell, "TableCellContent must not be null");
        cells.add(cell);
        return this;
    }

    public TableRowBuilder height(RowHeight height) {
        this.height = Objects.requireNonNull(height, "height");
        return this;
    }

    public TableRowBuilder repeatHeader(boolean repeatHeader) {
        this.repeatHeader = repeatHeader;
        return this;
    }

    public TableRowBuilder cantSplit(boolean cantSplit) {
        this.cantSplit = cantSplit;
        return this;
    }

    public TableRowContent build() {
        return new TableRowContent(cells, height, repeatHeader, cantSplit);
    }
}
