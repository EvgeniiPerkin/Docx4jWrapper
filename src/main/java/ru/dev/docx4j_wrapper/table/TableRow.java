package ru.dev.docx4j_wrapper.table;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Неизменяемая строка таблицы: индекс строки и упорядоченные ячейки.
 *
 * <p>Ячейки строки отсортированы по grid-колонке и не должны
 * перекрываться: {@code colIndex(i) + colSpan(i) == colIndex(i + 1)}.
 * Пустая строка допустима.</p>
 */
public final class TableRow {

    private final int rowIndex;
    private final List<TableCell> cells;

    /**
     * Создаёт строку таблицы.
     *
     * @param rowIndex индекс строки, ≥ 0
     * @param cells    ячейки строки в порядке столбцов; допустим пустой
     *                 список, {@code null} недопустим
     * @throws NullPointerException     если {@code cells} — {@code null}
     * @throws IllegalArgumentException если {@code rowIndex < 0}, ячейки
     *         не отсортированы/перекрываются либо содержат {@code null}
     */
    public TableRow(int rowIndex, List<TableCell> cells) {
        Objects.requireNonNull(cells, "Cells must not be null");
        if (rowIndex < 0) {
            throw new IllegalArgumentException("Row index must be >= 0");
        }
        List<TableCell> copy = new ArrayList<>();
        for (TableCell cell : cells) {
            Objects.requireNonNull(cell, "Cell must not be null");
            copy.add(cell);
        }
        for (int i = 0; i + 1 < copy.size(); i++) {
            TableCell current = copy.get(i);
            TableCell next = copy.get(i + 1);
            if (current.endColIndex() != next.getColIndex()) {
                throw new IllegalArgumentException(
                        "Cells must be sorted without overlaps");
            }
        }
        this.rowIndex = rowIndex;
        this.cells = List.copyOf(copy);
    }

    /** @return индекс строки */
    public int getRowIndex() {
        return rowIndex;
    }

    /** @return неизменяемый список ячеек строки в порядке столбцов */
    public List<TableCell> getCells() {
        return cells;
    }

    /** @return число ячеек строки */
    public int cellCount() {
        return cells.size();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TableRow other)) {
            return false;
        }
        return rowIndex == other.rowIndex && cells.equals(other.cells);
    }

    @Override
    public int hashCode() {
        return Objects.hash(rowIndex, cells);
    }

    @Override
    public String toString() {
        return "TableRow[row=" + rowIndex + ", cells=" + cells.size() + "]";
    }
}