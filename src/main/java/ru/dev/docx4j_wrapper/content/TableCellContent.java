package ru.dev.docx4j_wrapper.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class TableCellContent implements ContentBlock {

    private final List<ContentBlock> content;

    public TableCellContent(List<ContentBlock> content) {
        
        Objects.requireNonNull(content, "Content must not be null");

        if (content.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Content must not contain null elements");
        }

        this.content = Collections.unmodifiableList(new ArrayList<>(content));
    }

    public List<ContentBlock> getContent() {
        return content;
    }
}
