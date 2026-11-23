package ru.dev.docx4j_wrapper.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.content.ContentBlock;
import ru.dev.docx4j_wrapper.content.TableCellContent;

public final class TableCellBuilder {

    private final List<ContentBlock> content = new ArrayList<>();

    public TableCellBuilder add(ContentBlock block) {
        Objects.requireNonNull(block, "ContentBlock must not be null");
        content.add(block);
        return this;
    }

    public TableCellContent build() {
        return new TableCellContent(content);
    }
}
