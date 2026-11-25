package ru.dev.docx4j_wrapper.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.enums.CellVerticalAlignment;

public final class TableCellContent implements ContentBlock {

    private final List<ContentBlock> content;
    private final CellVerticalAlignment verticalAlignment;
    private final Integer columnSpan;

    public TableCellContent(List<ContentBlock> content) {
        this(content, null, null);
    }

    public TableCellContent(
        List<ContentBlock> content,
        CellVerticalAlignment verticalAlignment) {

        this(content, verticalAlignment, null);
    }

    public TableCellContent(
            List<ContentBlock> content,
            CellVerticalAlignment verticalAlignment,
            Integer columnSpan) {
        
        Objects.requireNonNull(content, "Content must not be null");

        if (content.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Content must not contain null elements");
        }

        this.content = Collections.unmodifiableList(new ArrayList<>(content));
        this.verticalAlignment = verticalAlignment;
        this.columnSpan = columnSpan;
    }

    public List<ContentBlock> getContent() {
        return content;
    }

    public CellVerticalAlignment getVerticalAlignment() {
        return verticalAlignment;
    }
    
    public Integer getColumnSpan() {
        return columnSpan;
    }
}
