package ru.dev.docx4j_wrapper.table;

import java.util.Objects;

/**
 * Неизменяемая ячейка таблицы: координаты, текст и параметры объединения.
 *
 * <p>{@code colIndex} — grid-колонка ячейки (0-based) с учётом
 * {@code colSpan} предыдущих ячеек строки. {@code text} — {@code null},
 * если текста нет; пустая строка означает явно пустую ячейку; пробелы не
 * нормализуются. {@code vMergeStart}/{@code vMergeContinue} описывают
 * вертикальное объединение (аналогия {@code w:vMerge restart/continue});
 * оба флага одновременно недопустимы. Корректность непрерывности группы
 * проверяется на уровне {@link TableData}.</p>
 */
public final class TableCell {

    private final int rowIndex;
    private final int colIndex;
    private final String text;
    private final int colSpan;
    private final boolean vMergeStart;
    private final boolean vMergeContinue;

    /**
     * Создаёт ячейку без вертикального объединения.
     *
     * @param rowIndex индекс строки, ≥ 0
     * @param colIndex grid-колонка ячейки, ≥ 0
     * @param text     текст ячейки; {@code null} означает отсутствие текста
     * @param colSpan  горизонтальное объединение, ≥ 1
     * @throws NullPointerException     если {@code text} — {@code null}
     *                                  и задан явно (допустим как значение)
     * @throws IllegalArgumentException если координаты/span невалидны
     */
    public TableCell(int rowIndex, int colIndex, String text, int colSpan) {
        this(rowIndex, colIndex, text, colSpan, false, false);
    }

    /**
     * Создаёт ячейку с флагами вертикального объединения.
     *
     * @throws IllegalArgumentException если {@code rowIndex < 0},
     *         {@code colIndex < 0}, {@code colSpan < 1} либо заданы оба
     *         флага объединения
     */
    public TableCell(int rowIndex, int colIndex, String text, int colSpan,
                     boolean vMergeStart, boolean vMergeContinue) {
        if (rowIndex < 0) {
            throw new IllegalArgumentException("Row index must be >= 0");
        }
        if (colIndex < 0) {
            throw new IllegalArgumentException("Column index must be >= 0");
        }
        if (colSpan < 1) {
            throw new IllegalArgumentException("Column span must be >= 1");
        }
        if (vMergeStart && vMergeContinue) {
            throw new IllegalArgumentException(
                    "vMergeStart and vMergeContinue cannot both be true");
        }
        this.rowIndex = rowIndex;
        this.colIndex = colIndex;
        this.text = text;
        this.colSpan = colSpan;
        this.vMergeStart = vMergeStart;
        this.vMergeContinue = vMergeContinue;
    }

    /** @return индекс строки ячейки */
    public int getRowIndex() {
        return rowIndex;
    }

    /** @return grid-колонка ячейки */
    public int getColIndex() {
        return colIndex;
    }

    /** @return текст ячейки; {@code null}, если текста нет */
    public String getText() {
        return text;
    }

    /** @return горизонтальное объединение (≥ 1) */
    public int getColSpan() {
        return colSpan;
    }

    /** @return начало вертикального объединения */
    public boolean isVMergeStart() {
        return vMergeStart;
    }

    /** @return продолжение вертикального объединения */
    public boolean isVMergeContinue() {
        return vMergeContinue;
    }

    /** grid-колонка последней колонки ячейки (исключая). */
    int endColIndex() {
        return colIndex + colSpan;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TableCell other)) {
            return false;
        }
        return rowIndex == other.rowIndex
                && colIndex == other.colIndex
                && colSpan == other.colSpan
                && vMergeStart == other.vMergeStart
                && vMergeContinue == other.vMergeContinue
                && Objects.equals(text, other.text);
    }

    @Override
    public int hashCode() {
        return Objects.hash(rowIndex, colIndex, text, colSpan,
                vMergeStart, vMergeContinue);
    }

    @Override
    public String toString() {
        return "TableCell[row=" + rowIndex + ", col=" + colIndex
                + ", span=" + colSpan + ", text=" + text
                + ", vMergeStart=" + vMergeStart
                + ", vMergeContinue=" + vMergeContinue + "]";
    }
}