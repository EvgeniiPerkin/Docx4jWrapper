package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.docx4j.wml.Tbl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.table.TableData;
import ru.dev.docx4j_wrapper.table.TableCell;
import ru.dev.docx4j_wrapper.table.TableRow;

@DisplayName("Docx4jTableBuilder")
class Docx4jTableBuilderTest {

    @Test
    @DisplayName("Обычные ячейки: текст и структура")
    void shouldBuildSimpleTable() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(
                        new TableCell(0, 0, "A", 1),
                        new TableCell(0, 1, "B", 1))),
                new TableRow(1, List.of(
                        new TableCell(1, 0, "C", 1),
                        new TableCell(1, 1, "D", 1)))));

        Tbl tbl = Docx4jTableBuilder.build(data);

        assertEquals(2, tbl.getContent().size());
        assertEquals("A", Docx4jTableDataExtractor.extract(tbl)
                .getCells().get(0).getText());
        assertEquals("D", Docx4jTableDataExtractor.extract(tbl)
                .getCells().get(3).getText());
    }

    @Test
    @DisplayName("Round-trip: модель → Tbl → модель")
    void shouldRoundTrip() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(new TableCell(0, 0, "x", 2))),
                new TableRow(1, List.of(new TableCell(1, 0, "y", 2)))));
        assertEquals(data, Docx4jTableDataExtractor.extract(
                Docx4jTableBuilder.build(data)));
    }

    @Test
    @DisplayName("colSpan строится из gridSpan")
    void shouldBuildColSpan() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(
                        new TableCell(0, 0, "wide", 2),
                        new TableCell(0, 2, "B", 1)))));

        TableData result = Docx4jTableDataExtractor.extract(
                Docx4jTableBuilder.build(data));

        assertEquals(2, result.getCells().get(0).getColSpan());
        assertEquals(2, result.getCells().get(1).getColIndex());
        assertEquals(3, result.getColumnCount());
    }

    @Test
    @DisplayName("vMerge start/continue сохраняются")
    void shouldBuildVMerge() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(
                        new TableCell(0, 0, "M", 1, true, false))),
                new TableRow(1, List.of(
                        new TableCell(1, 0, null, 1, false, true)))));

        TableData result = Docx4jTableDataExtractor.extract(
                Docx4jTableBuilder.build(data));

        assertTrue(result.getCells().get(0).isVMergeStart());
        assertTrue(result.getCells().get(1).isVMergeContinue());
    }

    @Test
    @DisplayName("Пустые ячейки: null-текст и многострочный текст")
    void shouldBuildEmptyAndMultiParagraph() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(
                        new TableCell(0, 0, null, 1),
                        new TableCell(0, 1, "a\nb", 1)))));

        TableData result = Docx4jTableDataExtractor.extract(
                Docx4jTableBuilder.build(data));

        assertNull(result.getCells().get(0).getText());
        assertEquals("a\nb", result.getCells().get(1).getText());
    }

    @Test
    @DisplayName("Пустая таблица — Tbl без строк")
    void shouldBuildEmptyTable() {
        Tbl tbl = Docx4jTableBuilder.build(new TableData(List.of()));
        assertTrue(tbl.getContent().isEmpty());
    }

    @Test
    @DisplayName("null-модель — NullPointerException")
    void shouldRejectNull() {
        assertThrows(NullPointerException.class,
                () -> Docx4jTableBuilder.build(null));
    }
}