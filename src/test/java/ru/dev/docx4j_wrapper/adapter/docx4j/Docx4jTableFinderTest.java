package ru.dev.docx4j_wrapper.adapter.docx4j;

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

import ru.dev.docx4j_wrapper.table.TableSearchCriteria;

@DisplayName("Docx4jTableFinder")
class Docx4jTableFinderTest {

    private static final ObjectFactory F = new ObjectFactory();

    private WordprocessingMLPackage pkg;

    @BeforeEach
    void setUp() throws Docx4JException {
        pkg = WordprocessingMLPackage.createPackage();
    }

    // --- хелперы ---------------------------------------------------------

    private Tbl addTable(String headingText, int extraRows) {
        Tbl table = F.createTbl();
        pkg.getMainDocumentPart().getContent().add(table);
        addRow(table, cellParas(table, headingText), extraRows);
        return table;
    }

    private void addRow(Tbl table, List<P> firstRowParas, int extraRows) {
        Tr tr = F.createTr();
        Tc tc = F.createTc();
        for (P p : firstRowParas) {
            tc.getContent().add(p);
        }
        tr.getContent().add(tc);
        table.getContent().add(tr);
        for (int i = 0; i < extraRows; i++) {
            Tr extra = F.createTr();
            extra.getContent().add(F.createTc());
            table.getContent().add(extra);
        }
    }

    private List<P> cellParas(Tbl table, String... runTexts) {
        P p = F.createP();
        for (String t : runTexts) {
            R r = F.createR();
            Text text = F.createText();
            text.setValue(t);
            r.getContent().add(text);
            p.getContent().add(r);
        }
        return List.of(p);
    }

    private Tbl addNestedTable(String headingText) {
        Tbl outer = F.createTbl();
        pkg.getMainDocumentPart().getContent().add(outer);
        Tr tr = F.createTr();
        Tc outerCell = F.createTc();
        // У внешней таблицы свой заголовок, отличный от искомого.
        P outerP = F.createP();
        R outerR = F.createR();
        Text outerText = F.createText();
        outerText.setValue("Внешняя таблица");
        outerR.getContent().add(outerText);
        outerP.getContent().add(outerR);
        outerCell.getContent().add(outerP);
        tr.getContent().add(outerCell);
        outer.getContent().add(tr);
        Tbl nested = F.createTbl();
        outerCell.getContent().add(nested);
        Tr nestedTr = F.createTr();
        Tc nestedCell = F.createTc();
        P p = F.createP();
        R r = F.createR();
        Text text = F.createText();
        text.setValue(headingText);
        r.getContent().add(text);
        p.getContent().add(r);
        nestedCell.getContent().add(p);
        nestedTr.getContent().add(nestedCell);
        nested.getContent().add(nestedTr);
        return nested;
    }

    // --- тесты ------------------------------------------------------------

    @Test
    @DisplayName("Точное совпадение заголовка с первой строкой")
    void shouldFindExactMatch() {
        addTable("Отчёт по продажам", 1);

        List<Tbl> result = new Docx4jTableFinder(pkg)
                .findAll(new TableSearchCriteria(List.of("Отчёт по продажам")));

        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("Частичное совпадение — заголовок является подстрокой первой строки")
    void shouldFindPartialMatch() {
        addTable("Итоговый отчёт по продажам за 2025 год", 0);

        List<Tbl> result = new Docx4jTableFinder(pkg)
                .findAll(new TableSearchCriteria(List.of("отчёт по продажам")));

        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("Заголовок разбит между несколькими run")
    void shouldFindHeadingSplitAcrossRuns() {
        Tbl table = F.createTbl();
        pkg.getMainDocumentPart().getContent().add(table);
        Tr tr = F.createTr();
        Tc tc = F.createTc();
        P p = F.createP();
        for (String part : new String[] {"Отчёт ", "по ", "продажам"}) {
            R r = F.createR();
            Text text = F.createText();
            text.setValue(part);
            r.getContent().add(text);
            p.getContent().add(r);
        }
        tc.getContent().add(p);
        tr.getContent().add(tc);
        table.getContent().add(tr);

        List<Tbl> result = new Docx4jTableFinder(pkg)
                .findAll(new TableSearchCriteria(List.of("Отчёт по продажам")));

        assertEquals(1, result.size());
        assertSame(table, result.get(0));
    }

    @Test
    @DisplayName("Переносы строк и повторные пробелы в заголовке нормализуются")
    void shouldNormalizeWhitespace() {
        Tbl table = F.createTbl();
        pkg.getMainDocumentPart().getContent().add(table);
        Tr tr = F.createTr();
        Tc tc = F.createTc();
        P p = F.createP();
        R r = F.createR();
        Text text = F.createText();
        text.setValue("Отчёт\r\nпо \t продажам");
        r.getContent().add(text);
        p.getContent().add(r);
        tc.getContent().add(p);
        tr.getContent().add(tc);
        table.getContent().add(tr);

        List<Tbl> result = new Docx4jTableFinder(pkg)
                .findAll(new TableSearchCriteria(List.of("Отчёт   по\nпродажам")));

        assertEquals(1, result.size());
        assertSame(table, result.get(0));
    }

    @Test
    @DisplayName("Сравнение без учёта регистра")
    void shouldIgnoreCase() {
        addTable("ОТЧЁТ ПО ПРОДАЖАМ", 0);

        List<Tbl> result = new Docx4jTableFinder(pkg)
                .findAll(new TableSearchCriteria(List.of("отчёт по продажам")));

        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("Две разные таблицы по двум заголовкам")
    void shouldFindTwoTablesByTwoHeadings() {
        Tbl first = addTable("Заголовок первой таблицы", 0);
        addTable("Промежуточная таблица", 0);
        Tbl second = addTable("Заголовок второй таблицы", 0);

        List<Tbl> result = new Docx4jTableFinder(pkg)
                .findAll(new TableSearchCriteria(
                        List.of("Заголовок первой таблицы",
                                "Заголовок второй таблицы")));

        assertEquals(2, result.size());
        assertSame(first, result.get(0));
        assertSame(second, result.get(1));
    }

    @Test
    @DisplayName("Поиск находит вложенную таблицу")
    void shouldFindNestedTable() {
        Tbl nested = addNestedTable("Вложенная таблица");

        List<Tbl> result = new Docx4jTableFinder(pkg)
                .findAll(new TableSearchCriteria(List.of("Вложенная таблица")));

        assertEquals(1, result.size());
        assertSame(nested, result.get(0));
    }

    @Test
    @DisplayName("Отсутствующий заголовок — пустой результат без исключения")
    void shouldSkipMissingHeading() {
        addTable("Первая таблица", 0);

        List<Tbl> result = new Docx4jTableFinder(pkg)
                .findAll(new TableSearchCriteria(
                        List.of("Первая таблица", "Несуществующий заголовок")));

        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("Заголовок совпадает с текстом не первой строки — таблица не находится")
    void shouldNotMatchLaterRows() {
        Tbl table = F.createTbl();
        pkg.getMainDocumentPart().getContent().add(table);
        Tr headerRow = F.createTr();
        Tc headerCell = F.createTc();
        P headerP = F.createP();
        R headerR = F.createR();
        Text headerText = F.createText();
        headerText.setValue("Таблица");
        headerR.getContent().add(headerText);
        headerP.getContent().add(headerR);
        headerCell.getContent().add(headerP);
        headerRow.getContent().add(headerCell);
        table.getContent().add(headerRow);
        Tr dataRow = F.createTr();
        Tc dataCell = F.createTc();
        P dataP = F.createP();
        R dataR = F.createR();
        Text dataText = F.createText();
        dataText.setValue("Целевой заголовок");
        dataR.getContent().add(dataText);
        dataP.getContent().add(dataR);
        dataCell.getContent().add(dataP);
        dataRow.getContent().add(dataCell);
        table.getContent().add(dataRow);

        List<Tbl> result = new Docx4jTableFinder(pkg)
                .findAll(new TableSearchCriteria(List.of("Целевой заголовок")));

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Исходный документ не изменяется")
    void shouldNotMutateSource() {
        Tbl table = addTable("Отчёт по продажам", 2);
        String before = renderTable(table);

        new Docx4jTableFinder(pkg)
                .findAll(new TableSearchCriteria(List.of("Отчёт по продажам")));

        assertEquals(before, renderTable(table));
        assertEquals(1, pkg.getMainDocumentPart()
                .getJaxbElement().getBody().getContent().size());
    }

    /** Сериализация таблицы в строку для сравнения «до/после». */
    private String renderTable(Tbl table) {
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
                                sb.append('\n');
                            }
                        }
                    }
                }
            }
        }
        return sb.toString();
    }

    // --- collectTables -------------------------------------------------

    @Test
    @DisplayName("collectTables: пустой документ → пустой список")
    void collectEmptyDocument() {
        assertEquals(0, Docx4jTableFinder.collectTables(pkg).size());
    }

    @Test
    @DisplayName("collectTables: простые таблицы в порядке добавления")
    void collectSimpleTables() {
        Tbl first = addTable("Первая", 0);
        Tbl second = addTable("Вторая", 0);
        assertEquals(List.of(first, second),
                Docx4jTableFinder.collectTables(pkg));
    }

    @Test
    @DisplayName("collectTables: depth-first — внешняя, вложенная, следующие")
    void collectDepthFirst() {
        Tbl nested = addNestedTable("Заголовок вложенной");
        Tbl outer = null;
        // addNestedTable добавляет внешнюю таблицу в тело и возвращает вложенную
        for (Object o : pkg.getMainDocumentPart().getContent()) {
            if (o instanceof Tbl t) { outer = t; break; }
        }
        Tbl after = addTable("После", 0);
        assertNotNull(outer);
        assertEquals(List.of(outer, nested, after),
                Docx4jTableFinder.collectTables(pkg));
    }
}