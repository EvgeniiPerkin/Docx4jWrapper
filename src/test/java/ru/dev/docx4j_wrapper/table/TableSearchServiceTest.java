package ru.dev.docx4j_wrapper.table;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.docx4j.openpackaging.exceptions.Docx4JException;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Text;
import org.docx4j.wml.Tr;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("TableSearchService")
class TableSearchServiceTest {

    private static final ObjectFactory F = new ObjectFactory();

    private WordprocessingMLPackage pkg;
    private TableSearchService service;

    @BeforeEach
    void setUp() throws Docx4JException {
        pkg = WordprocessingMLPackage.createPackage();
        service = new TableSearchService(pkg);
    }

    // --- хелперы ---------------------------------------------------------

    private Tbl addTable(String heading, String... rowCells) {
        Tbl table = F.createTbl();
        pkg.getMainDocumentPart().getContent().add(table);
        String[] cells = new String[rowCells.length + 1];
        cells[0] = heading;
        System.arraycopy(rowCells, 0, cells, 1, rowCells.length);
        addRow(table, cells);
        return table;
    }

    private void addRow(Tbl table, String... cellTexts) {
        Tr tr = F.createTr();
        for (String t : cellTexts) {
            Tc tc = F.createTc();
            P p = F.createP();
            R r = F.createR();
            Text text = F.createText();
            text.setValue(t);
            r.getContent().add(text);
            p.getContent().add(r);
            tc.getContent().add(p);
            tr.getContent().add(tc);
        }
        table.getContent().add(tr);
    }

    private Tbl addNestedTable(String heading) {
        Tbl outer = F.createTbl();
        pkg.getMainDocumentPart().getContent().add(outer);
        addRow(outer, "Внешняя");
        Tr tr = F.createTr();
        Tc cell = F.createTc();
        tr.getContent().add(cell);
        outer.getContent().add(tr);
        Tbl nested = F.createTbl();
        cell.getContent().add(nested);
        addRow(nested, heading, "значение");
        return nested;
    }

    private String render(Tbl table) {
        StringBuilder sb = new StringBuilder();
        for (Object rowObj : table.getContent()) {
            if (rowObj instanceof Tr row) {
                for (Object cellObj : row.getContent()) {
                    if (cellObj instanceof Tc cell) {
                        for (Object pObj : cell.getContent()) {
                            if (pObj instanceof P p) {
                                for (Object rObj : p.getContent()) {
                                    if (rObj instanceof R r) {
                                        for (Object tObj : r.getContent()) {
                                            if (tObj instanceof Text t) {
                                                sb.append(t.getValue());
                                            }
                                        }
                                    }
                                }
                                sb.append('|');
                            }
                        }
                    }
                }
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    // --- тесты ------------------------------------------------------------

    @Test
    @DisplayName("Поиск одной таблицы")
    void shouldFindSingleTable() {
        addTable("Отчёт", "A", "B");

        List<TableSearchResult> result = service.find(
                new TableSearchCriteria(List.of("Отчёт")));

        assertEquals(1, result.size());
        assertEquals("Отчёт", result.get(0).getRequestedHeader());
        assertEquals(0, result.get(0).getDocumentIndex());
    }

    @Test
    @DisplayName("Поиск двух таблиц по двум заголовкам")
    void shouldFindTwoTables() {
        addTable("Первая", "A");
        addTable("Вторая", "B");

        List<TableSearchResult> result = service.find(
                new TableSearchCriteria(List.of("Первая", "Вторая")));

        assertEquals(2, result.size());
        assertEquals("Первая", result.get(0).getRequestedHeader());
        assertEquals("Вторая", result.get(1).getRequestedHeader());
    }

    @Test
    @DisplayName("Ненайденный заголовок пропускается")
    void shouldSkipMissingHeading() {
        addTable("Первая", "A");

        List<TableSearchResult> result = service.find(
                new TableSearchCriteria(List.of("Первая", "Нет такой")));

        assertEquals(1, result.size());
        assertEquals("Первая", result.get(0).getRequestedHeader());
    }

    @Test
    @DisplayName("documentIndex — индекс среди всех таблиц документа, включая вложенные")
    void shouldUseDocumentIndexOfAllTables() {
        addTable("Первая", "A");          // 0
        addTable("Вторая", "B");          // 1
        addNestedTable("Третья");         // 2 — внешняя, 3 — вложенная

        List<TableSearchResult> result = service.find(
                new TableSearchCriteria(List.of("Третья")));

        assertEquals(3, result.size() == 1 ? result.get(0).getDocumentIndex() : -1);
    }

    @Test
    @DisplayName("Снимок содержит все строки и ячейки")
    void shouldSnapshotAllRowsAndCells() {
        Tbl table = addTable("Отчёт", "A", "B");
        addRow(table, "C", "D");

        List<TableSearchResult> result = service.find(
                new TableSearchCriteria(List.of("Отчёт")));

        assertEquals(List.of(List.of("Отчёт", "A", "B"), List.of("C", "D")),
                result.get(0).getRows());
    }

    @Test
    @DisplayName("Порядок результатов соответствует порядку заголовков критерия")
    void shouldPreserveCriteriaOrder() {
        addTable("Первая", "A");
        addTable("Вторая", "B");

        List<TableSearchResult> result = service.find(
                new TableSearchCriteria(List.of("Вторая", "Первая")));

        assertEquals("Вторая", result.get(0).getRequestedHeader());
        assertEquals("Первая", result.get(1).getRequestedHeader());
    }

    @Test
    @DisplayName("Результат — неизменяемый список")
    void shouldReturnUnmodifiableList() {
        addTable("Отчёт", "A");

        List<TableSearchResult> result = service.find(
                new TableSearchCriteria(List.of("Отчёт")));

        assertThrows(UnsupportedOperationException.class,
                () -> result.add(new TableSearchResult("X", 0, List.of())));
    }

    @Test
    @DisplayName("Исходный WML не изменяется")
    void shouldNotMutateSource() {
        Tbl table = addTable("Отчёт", "A", "B");
        String before = render(table);

        service.find(new TableSearchCriteria(List.of("Отчёт")));

        assertEquals(before, render(table));
    }
}