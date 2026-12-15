package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalMerge;
import ru.dev.docx4j_wrapper.table.TableCell;
import ru.dev.docx4j_wrapper.table.TableData;
import ru.dev.docx4j_wrapper.table.TableRow;

@DisplayName("Docx4jTableDataMapper")
class Docx4jTableDataMapperTest {

    @Test
    @DisplayName("Обычная таблица: строки, ячейки и текст")
    void shouldMapSimpleTable() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(
                        new TableCell(0, 0, "A", 1),
                        new TableCell(0, 1, "B", 1))),
                new TableRow(1, List.of(
                        new TableCell(1, 0, "C", 1),
                        new TableCell(1, 1, "D", 1)))));

        TableContent content = Docx4jTableDataMapper.map(data);

        assertEquals(2, content.getRows().size());
        assertEquals(2, content.getRows().get(0).getCells().size());
    }

    @Test
    @DisplayName("Многострочный текст → несколько ParagraphContent")
    void shouldMapMultiParagraphText() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(new TableCell(0, 0, "a\nb\nc", 1)))));

        TableContent content = Docx4jTableDataMapper.map(data);
        var cell = content.getRows().get(0).getCells().get(0);

        assertEquals(3, cell.getContent().size());
    }

    @Test
    @DisplayName("null-текст → пустой список содержимого")
    void shouldMapNullTextToEmpty() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(new TableCell(0, 0, null, 1)))));

        TableContent content = Docx4jTableDataMapper.map(data);
        var cell = content.getRows().get(0).getCells().get(0);

        assertTrue(cell.getContent().isEmpty());
    }

    @Test
    @DisplayName("colSpan → columnSpan")
    void shouldMapColSpan() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(new TableCell(0, 0, "wide", 3)))));

        TableContent content = Docx4jTableDataMapper.map(data);
        var cell = content.getRows().get(0).getCells().get(0);

        assertEquals(3, cell.getColumnSpan());
    }

    @Test
    @DisplayName("vMergeStart → RESTART, vMergeContinue → CONTINUE")
    void shouldMapVMerge() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(
                        new TableCell(0, 0, "M", 1, true, false))),
                new TableRow(1, List.of(
                        new TableCell(1, 0, null, 1, false, true)))));

        TableContent content = Docx4jTableDataMapper.map(data);

        assertEquals(CellVerticalMerge.RESTART,
                content.getRows().get(0).getCells().get(0).getVerticalMerge());
        assertEquals(CellVerticalMerge.CONTINUE,
                content.getRows().get(1).getCells().get(0).getVerticalMerge());
    }

    @Test
    @DisplayName("Без объединения → verticalMerge null")
    void shouldMapNoMerge() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(new TableCell(0, 0, "x", 1)))));

        TableContent content = Docx4jTableDataMapper.map(data);
        assertNull(content.getRows().get(0).getCells().get(0)
                .getVerticalMerge());
    }

    @Test
    @DisplayName("Порядок строк и ячеек сохраняется")
    void shouldPreserveOrder() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(
                        new TableCell(0, 0, "1", 1),
                        new TableCell(0, 1, "2", 1))),
                new TableRow(1, List.of(
                        new TableCell(1, 0, "3", 1),
                        new TableCell(1, 1, "4", 1)))));

        TableContent content = Docx4jTableDataMapper.map(data);
        var first = content.getRows().get(0).getCells().get(0);
        var last = content.getRows().get(1).getCells().get(1);

        assertEquals("1", ((ru.dev.docx4j_wrapper.content.ParagraphContent)
                first.getContent().get(0)).getRuns().get(0).getText());
        assertEquals("4", ((ru.dev.docx4j_wrapper.content.ParagraphContent)
                last.getContent().get(0)).getRuns().get(0).getText());
    }

    @Test
    @DisplayName("Исходный TableData не изменяется")
    void shouldNotMutateSource() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(new TableCell(0, 0, "x", 1)))));
        int before = data.getRowCount();
        Docx4jTableDataMapper.map(data);
        assertEquals(before, data.getRowCount());
    }

    @Test
    @DisplayName("null → NullPointerException")
    void shouldRejectNull() {
        assertThrows(NullPointerException.class,
                () -> Docx4jTableDataMapper.map(null));
    }
}