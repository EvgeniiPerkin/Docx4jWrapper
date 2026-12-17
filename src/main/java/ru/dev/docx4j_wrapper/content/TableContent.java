package ru.dev.docx4j_wrapper.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.TableColumnSettings;
import ru.dev.docx4j_wrapper.settings.TableSettings;

/**
 * Таблица документа: строки, настройки и ширины колонок.
 *
 * <p>Сумма ширин колонок обязана равняться 100 (проценты).</p>
 */
public final class TableContent implements ContentBlock {
    
    private final List<TableRowContent> rows;
    private final TableSettings settings;
    private final List<TableColumnSettings> columns;

    public TableContent(List<TableRowContent> rows) {
        this(rows, null, null);
    }

    public TableContent(
            List<TableRowContent> rows,
            TableSettings settings) {
        this(rows, settings, null);
    }

    public TableContent(
            List<TableRowContent> rows,
            TableSettings settings,
            List<TableColumnSettings> columns) {

        Objects.requireNonNull(rows, "Rows must not be null");

        if (rows.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "Rows must not contain null elements");
        }

        if (columns != null && columns.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "Columns must not contain null elements");
        }

        this.rows = Collections.unmodifiableList(new ArrayList<>(rows));
        this.settings = settings;
        this.columns = columns == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(columns));
    }

    public List<TableRowContent> getRows() {
        return rows;
    }

    public TableSettings getSettings() {
        return settings;
    }
    
    public List<TableColumnSettings> getColumns() {
        return columns;
    }
}
