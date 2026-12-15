package ru.dev.docx4j_wrapper.table;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("TableData / TableRow / TableCell")
class TableDataTest {

    private static TableCell cell(int row, int col, String text) {
        return new TableCell(row, col, text, 1);
    }

    private static TableCell cell(int row, int col, String text, int span) {
        return new TableCell(row, col, text, span);
    }

    private static TableCell vMerge(int row, int col, boolean start,
                                    boolean continueMerge) {
        return new TableCell(row, col, null, 1, start, continueMerge);
    }

    // --- TableCell ---------------------------------------------------------

    @Test
    @DisplayName("Ячейка хранит координаты, текст и span")
    void shouldStoreCellProperties() {
        TableCell c = cell(2, 3, "X", 2);
        assertEquals(2, c.getRowIndex());
        assertEquals(3, c.getColIndex());
        assertEquals("X", c.getText());
        assertEquals(2, c.getColSpan());
        assertFalse(c.isVMergeStart());
        assertFalse(c.isVMergeContinue());
    }

    @Test
    @DisplayName("text может быть null; пробелы не нормализуются")
    void shouldKeepNullableText() {
        assertNull(cell(0, 0, null).getText());
        assertEquals("  a  ", cell(0, 0, "  a  ").getText());
    }

    @Test
    @DisplayName("Невалидные координаты и span — IllegalArgumentException")
    void shouldRejectInvalidCellArgs() {
        assertThrows(IllegalArgumentException.class,
                () -> cell(-1, 0, "x"));
        assertThrows(IllegalArgumentException.class,
                () -> cell(0, -1, "x"));
        assertThrows(IllegalArgumentException.class,
                () -> cell(0, 0, "x", 0));
    }

    @Test
    @DisplayName("Оба флага vMerge одновременно — IllegalArgumentException")
    void shouldRejectBothVMergeFlags() {
        assertThrows(IllegalArgumentException.class,
                () -> new TableCell(0, 0, null, 1, true, true));
    }

    // --- TableRow ----------------------------------------------------------

    @Test
    @DisplayName("Строка хранит ячейки в порядке; пустая строка допустима")
    void shouldStoreRow() {
        TableRow row = new TableRow(1, List.of(cell(1, 0, "a"),
                cell(1, 1, "b")));
        assertEquals(1, row.getRowIndex());
        assertEquals(2, row.cellCount());
        assertEquals(0, new TableRow(0, List.of()).cellCount());
    }

    @Test
    @DisplayName("null-список ячеек — NullPointerException")
    void shouldRejectNullCells() {
        assertThrows(NullPointerException.class,
                () -> new TableRow(0, null));
        assertThrows(NullPointerException.class,
                () -> new TableRow(0, List.of(cell(0, 0, "a"), null)));
    }

    @Test
    @DisplayName("Перекрытие ячеек строки — IllegalArgumentException")
    void shouldRejectOverlappingCells() {
        assertThrows(IllegalArgumentException.class,
                () -> new TableRow(0, List.of(cell(0, 0, "a", 2),
                        cell(0, 1, "b"))));
    }

    @Test
    @DisplayName("Отрицательный индекс строки — IllegalArgumentException")
    void shouldRejectNegativeRowIndex() {
        assertThrows(IllegalArgumentException.class,
                () -> new TableRow(-1, List.of()));
    }

    @Test
    @DisplayName("Список ячеек строки неизменяем и защищён от копии")
    void shouldProtectRowCells() {
        List<TableCell> source = new ArrayList<>();
        source.add(cell(0, 0, "a"));
        TableRow row = new TableRow(0, source);
        source.add(cell(0, 1, "b"));
        assertEquals(1, row.cellCount());
        assertThrows(UnsupportedOperationException.class,
                () -> row.getCells().add(cell(0, 1, "c")));
    }

    // --- TableData ---------------------------------------------------------

    @Test
    @DisplayName("Пустая таблица допустима; width = 0")
    void shouldAcceptEmptyTable() {
        TableData data = new TableData(List.of());
        assertEquals(0, data.getRowCount());
        assertEquals(0, data.getColumnCount());
        assertTrue(data.getCells().isEmpty());
    }

    @Test
    @DisplayName("columnCount учитывает colSpan")
    void shouldCountColumnsWithSpans() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(cell(0, 0, "a", 3)))));
        assertEquals(3, data.getColumnCount());
    }

    @Test
    @DisplayName("Порядок и уникальность rowIndex проверяются")
    void shouldValidateRowOrder() {
        assertThrows(IllegalArgumentException.class,
                () -> new TableData(List.of(
                        new TableRow(1, List.of()),
                        new TableRow(0, List.of()))));
        assertThrows(IllegalArgumentException.class,
                () -> new TableData(List.of(
                        new TableRow(0, List.of()),
                        new TableRow(0, List.of()))));
    }

    @Test
    @DisplayName("vMergeContinue с vMergeStart выше — допустим")
    void shouldAcceptContinuousVMerge() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(vMerge(0, 1, true, false))),
                new TableRow(1, List.of(vMerge(1, 1, false, true)))));
        assertEquals(2, data.getRowCount());
    }

    @Test
    @DisplayName("vMergeContinue без начала выше — IllegalArgumentException")
    void shouldRejectVMergeWithoutStart() {
        assertThrows(IllegalArgumentException.class,
                () -> new TableData(List.of(
                        new TableRow(0, List.of(cell(0, 1, "a"))),
                        new TableRow(1, List.of(vMerge(1, 1, false, true))))));
    }

    @Test
    @DisplayName("Прерванная группа vMerge — IllegalArgumentException")
    void shouldRejectInterruptedVMerge() {
        // группа: start, continue, разрыв, continue
        assertThrows(IllegalArgumentException.class,
                () -> new TableData(List.of(
                        new TableRow(0, List.of(vMerge(0, 0, true, false))),
                        new TableRow(1, List.of(vMerge(1, 0, false, true))),
                        new TableRow(2, List.of(cell(2, 0, "x"))),
                        new TableRow(3, List.of(vMerge(3, 0, false, true))))));
    }

    @Test
    @DisplayName("vMerge в другой колонке — IllegalArgumentException")
    void shouldRejectVMergeInWrongColumn() {
        assertThrows(IllegalArgumentException.class,
                () -> new TableData(List.of(
                        new TableRow(0, List.of(vMerge(0, 0, true, false))),
                        new TableRow(1, List.of(vMerge(1, 1, false, true))))));
    }

    @Test
    @DisplayName("Результат неизменяем и защищён от копии")
    void shouldProtectTableData() {
        List<TableRow> source = new ArrayList<>();
        source.add(new TableRow(0, List.of(cell(0, 0, "a"))));
        TableData data = new TableData(source);
        source.add(new TableRow(1, List.of(cell(1, 0, "b"))));
        assertEquals(1, data.getRowCount());
        assertThrows(UnsupportedOperationException.class,
                () -> data.getRows().add(new TableRow(1, List.of())));
        assertThrows(UnsupportedOperationException.class,
                () -> data.getCells().add(cell(9, 9, "x")));
    }

    @Test
    @DisplayName("equals/hashCode по структуре")
    void shouldImplementValueEquality() {
        TableData a = new TableData(List.of(
                new TableRow(0, List.of(cell(0, 0, "a")))));
        TableData b = new TableData(List.of(
                new TableRow(0, List.of(cell(0, 0, "a")))));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}