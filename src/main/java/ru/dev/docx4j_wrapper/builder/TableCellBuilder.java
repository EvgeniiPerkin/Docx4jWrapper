package ru.dev.docx4j_wrapper.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.content.ContentBlock;
import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.settings.CellMargins;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalAlignment;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalMerge;

public final class TableCellBuilder {

    private CellVerticalAlignment verticalAlignment;
    private final List<ContentBlock> content = new ArrayList<>();
    private Integer columnSpan;
    private CellVerticalMerge verticalMerge;
    private CellMargins margins;

    public TableCellBuilder add(ContentBlock block) {
        Objects.requireNonNull(block, "ContentBlock must not be null");
        content.add(block);
        return this;
    }

    public TableCellContent build() {
        return new TableCellContent(content, verticalAlignment, columnSpan, verticalMerge, margins);
    }

    public TableCellBuilder verticalAlignment(CellVerticalAlignment verticalAlignment) {

        this.verticalAlignment = Objects.requireNonNull(
                verticalAlignment,
                "CellVerticalAlignment must not be null");

        return this;
    }

    public TableCellBuilder columnSpan(int columnSpan) {

        if (columnSpan < 1) {
            throw new IllegalArgumentException("Column span must be greater than 0");
        }
        this.columnSpan = columnSpan;
        return this;
    }

    public TableCellBuilder verticalMerge(CellVerticalMerge verticalMerge) {
        this.verticalMerge = Objects.requireNonNull(verticalMerge, "verticalMerge");
        return this;
    }

    public TableCellBuilder margins(CellMargins margins) {
        this.margins = Objects.requireNonNull(margins, "margins");
        return this;
    }
}
