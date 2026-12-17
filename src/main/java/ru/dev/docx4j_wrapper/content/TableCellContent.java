package ru.dev.docx4j_wrapper.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.CellMargins;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalAlignment;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalMerge;

/**
 * Содержимое ячейки таблицы: вложенные блоки, вертикальное выравнивание,
 * вертикальное объединение, columnSpan, отступы и заливка.
 *
 * <p>Заливка — hex-цвет ({@code w:shd}).</p>
 */
public final class TableCellContent implements ContentBlock {

    private final List<ContentBlock> content;
    private final CellVerticalAlignment verticalAlignment;
    private final CellVerticalMerge verticalMerge;
    private final Integer columnSpan;
    private final CellMargins margins;
    private final String backgroundColor;

    public TableCellContent(List<ContentBlock> content) {
        this(content, null, null, null);
    }

    public TableCellContent(
        List<ContentBlock> content,
        CellVerticalAlignment verticalAlignment) {

        this(content, verticalAlignment, null, null);
    }

    public TableCellContent(
            List<ContentBlock> content,
            CellVerticalAlignment verticalAlignment,
            Integer columnSpan) {
        this(content, verticalAlignment, columnSpan, null);
    }

    public TableCellContent(
            List<ContentBlock> content,
            CellVerticalAlignment verticalAlignment,
            Integer columnSpan,
            CellVerticalMerge verticalMerge) {
        this(content, verticalAlignment, columnSpan, verticalMerge, null);
    }

    public TableCellContent(
            List<ContentBlock> content,
            CellVerticalAlignment verticalAlignment,
            Integer columnSpan,
            CellVerticalMerge verticalMerge,
            CellMargins margins) {
        this(content, verticalAlignment, columnSpan, verticalMerge, margins, null);
    }

    public TableCellContent(
            List<ContentBlock> content,
            CellVerticalAlignment verticalAlignment,
            Integer columnSpan,
            CellVerticalMerge verticalMerge,
            CellMargins margins,
            String backgroundColor) {

        Objects.requireNonNull(content, "Content must not be null");

        if (content.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Content must not contain null elements");
        }

        this.content = Collections.unmodifiableList(new ArrayList<>(content));
        this.verticalAlignment = verticalAlignment;
        this.columnSpan = columnSpan;
        this.verticalMerge = verticalMerge;
        this.margins = margins;
        this.backgroundColor = backgroundColor;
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

    public CellVerticalMerge getVerticalMerge() {
        return verticalMerge;
    }

    public CellMargins getMargins() {
        return margins;
    }

    public String getBackgroundColor() {
        return backgroundColor;
    }
}
