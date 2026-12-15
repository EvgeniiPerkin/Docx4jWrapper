package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalMerge;
import ru.dev.docx4j_wrapper.table.TableCell;
import ru.dev.docx4j_wrapper.table.TableData;
import ru.dev.docx4j_wrapper.table.TableRow;

/**
 * Мост между моделью извлечённых данных {@link TableData} и существующей
 * инфраструктурой таблиц ({@link TableContent}, {@code TableBuilder},
 * {@code Docx4jTableApplier}).
 *
 * <p>Переносит только данные и структуру: строки и ячейки в исходном
 * порядке, текст (каждый фрагмент, разделённый {@code \n}, — отдельный
 * {@link ParagraphContent}), {@code colSpan} → {@code columnSpan},
 * {@code vMergeStart} → {@link CellVerticalMerge#RESTART},
 * {@code vMergeContinue} → {@link CellVerticalMerge#CONTINUE},
 * {@code null}-текст → пустой список содержимого. Настройки оформления
 * не добавляются — их задаёт пользователь через {@code TableBuilder}
 * и существующие настройки.</p>
 */
public final class Docx4jTableDataMapper {

    private Docx4jTableDataMapper() {
    }

    /**
     * Преобразует {@link TableData} в {@link TableContent}.
     *
     * @param data модель таблицы; обязательна
     * @return содержимое таблицы без настроек оформления
     * @throws NullPointerException если {@code data} — {@code null}
     */
    public static TableContent map(TableData data) {
        Objects.requireNonNull(data, "TableData must not be null");
        List<TableRowContent> rows = new ArrayList<>();
        for (TableRow row : data.getRows()) {
            List<TableCellContent> cells = new ArrayList<>();
            for (TableCell cell : row.getCells()) {
                cells.add(mapCell(cell));
            }
            rows.add(new TableRowContent(cells));
        }
        return new TableContent(rows);
    }

    private static TableCellContent mapCell(TableCell cell) {
        return new TableCellContent(
                mapContent(cell.getText()),
                null,
                cell.getColSpan(),
                verticalMerge(cell),
                null,
                null);
    }

    private static List<ru.dev.docx4j_wrapper.content.ContentBlock> mapContent(
            String text) {
        List<ru.dev.docx4j_wrapper.content.ContentBlock> blocks =
                new ArrayList<>();
        if (text == null) {
            return List.of();
        }
        for (String paragraph : text.split("\n", -1)) {
            if (paragraph.isEmpty()) {
                blocks.add(new ParagraphContent(List.of(), null));
            } else {
                blocks.add(new ParagraphContent(
                        List.of(new TextRun(paragraph, null)), null));
            }
        }
        return blocks;
    }

    private static CellVerticalMerge verticalMerge(TableCell cell) {
        if (cell.isVMergeStart()) {
            return CellVerticalMerge.RESTART;
        }
        if (cell.isVMergeContinue()) {
            return CellVerticalMerge.CONTINUE;
        }
        return null;
    }
}