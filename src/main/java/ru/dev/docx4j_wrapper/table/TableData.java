package ru.dev.docx4j_wrapper.table;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Неизменяемая модель таблицы: строки, ячейки, координаты и объединения.
 *
 * <p>Модель не зависит от docx4j. {@code text} ячейки — {@code String};
 * {@code null} означает отсутствие текста. Вертикальные объединения
 * проверяются на уровне таблицы: {@code vMergeContinue} допустим только
 * при непрерывной группе с {@code vMergeStart} в той же grid-колонке
 * выше; после завершения группы продолжение недопустимо.</p>
 */
public final class TableData {

    private final List<TableRow> rows;
    private final int columnCount;

    /**
     * Создаёт таблицу.
     *
     * @param rows строки в исходном порядке; допустим пустой список
     * @throws NullPointerException     если {@code rows} — {@code null}
     * @throws IllegalArgumentException если {@code rowIndex} отрицателен,
     *         нарушен порядок/уникальность строк либо невалидно
     *         вертикальное объединение
     */
    public TableData(List<TableRow> rows) {
        Objects.requireNonNull(rows, "Rows must not be null");
        List<TableRow> copy = new ArrayList<>();
        for (TableRow row : rows) {
            Objects.requireNonNull(row, "Row must not be null");
            copy.add(row);
        }
        for (int i = 0; i + 1 < copy.size(); i++) {
            if (copy.get(i).getRowIndex() >= copy.get(i + 1).getRowIndex()) {
                throw new IllegalArgumentException(
                        "Row indexes must be unique and sorted");
            }
        }
        this.rows = List.copyOf(copy);
        int max = 0;
        for (TableRow row : this.rows) {
            for (TableCell cell : row.getCells()) {
                max = Math.max(max, cell.endColIndex());
            }
        }
        this.columnCount = max;
        validateVerticalMerges();
    }

    /** @return неизменяемый список строк в исходном порядке */
    public List<TableRow> getRows() {
        return rows;
    }

    /** @return число строк */
    public int getRowCount() {
        return rows.size();
    }

    /** @return максимальная ширина таблицы с учётом colSpan */
    public int getColumnCount() {
        return columnCount;
    }

    /** @return плоский список всех ячеек в порядке строк и столбцов */
    public List<TableCell> getCells() {
        List<TableCell> result = new ArrayList<>();
        for (TableRow row : rows) {
            result.addAll(row.getCells());
        }
        return List.copyOf(result);
    }

    /**
     * Проверяет вертикальные объединения: каждая ячейка
     * {@code vMergeContinue} должна иметь в предыдущей строке ячейку той
     * же grid-колонки с {@code vMergeStart} или {@code vMergeContinue}
     * (непрерывная группа).
     */
    private void validateVerticalMerges() {
        for (int r = 1; r < rows.size(); r++) {
            TableRow previous = rows.get(r - 1);
            TableRow current = rows.get(r);
            for (TableCell cell : current.getCells()) {
                if (!cell.isVMergeContinue()) {
                    continue;
                }
                boolean found = false;
                for (TableCell above : previous.getCells()) {
                    if (above.getColIndex() == cell.getColIndex()
                            && (above.isVMergeStart()
                                    || above.isVMergeContinue())) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    throw new IllegalArgumentException(
                            "vMergeContinue without continuous vMergeStart "
                                    + "above at column " + cell.getColIndex()
                                    + " in row " + cell.getRowIndex());
                }
            }
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TableData other)) {
            return false;
        }
        return rows.equals(other.rows);
    }

    @Override
    public int hashCode() {
        return Objects.hash(rows);
    }

    @Override
    public String toString() {
        return "TableData[rows=" + rows.size() + ", columns=" + columnCount
                + "]";
    }
}