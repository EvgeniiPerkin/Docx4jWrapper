package ru.dev.docx4j_wrapper.table;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.Tbl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.TableSettings;
import ru.dev.docx4j_wrapper.settings.enums.TableAlignment;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Tr;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.PartName;

@DisplayName("TableTransfer (контракт)")
class TableTransferTest {

    private WordprocessingMLPackage pkg;
    private TableTransfer transfer;
    private final ObjectFactory factory = new ObjectFactory();

    @BeforeEach
    void setUp() throws Exception {
        pkg = WordprocessingMLPackage.createPackage();
        transfer = new TableTransfer(DocumentFactory.from(pkg));
    }

    @Test
    @DisplayName("Конструктор: null → NullPointerException")
    void shouldRejectNullContext() {
        assertThrows(NullPointerException.class,
                () -> new TableTransfer(null));
    }

    @Test
    @DisplayName("find: null-критерий → NullPointerException")
    void shouldRejectNullCriteria() {
        assertThrows(NullPointerException.class,
                () -> transfer.find(null));
    }

    @Test
    @DisplayName("find: пустой критерий → пустой результат")
    void shouldFindNothingWithEmptyCriteria() {
        List<TableSearchResult> results = transfer.find(new TableSearchCriteria(List.of()));
        assertTrue(results.isEmpty());
    }

    @Test
    @DisplayName("extract: null → NullPointerException")
    void shouldRejectNullResult() {
        assertThrows(NullPointerException.class,
                () -> transfer.extract(null));
    }

    @Test
    @DisplayName("buildTable: null-аргументы → NullPointerException")
    void shouldRejectNullBuildArgs() {
        TableSettings settings = new TableSettings(null, null, null);
        TableData data = new TableData(List.of(
                new ru.dev.docx4j_wrapper.table.TableRow(0, List.of(
                        new ru.dev.docx4j_wrapper.table.TableCell(0, 0, "a", 1)))));

        assertThrows(NullPointerException.class,
                () -> transfer.buildTable(null, settings));
        assertThrows(NullPointerException.class,
                () -> transfer.buildTable(data, null));
    }

    @Test
    @DisplayName("append без buildTable → IllegalStateException")
    void shouldRejectAppendWithoutBuild() {
        assertThrows(IllegalStateException.class, transfer::append);
    }

    @Test
    @DisplayName("insertAfter без buildTable → IllegalStateException")
    void shouldRejectInsertWithoutBuild() {
        TableSearchResult result = new TableSearchResult("h", 0, List.of());
        assertThrows(IllegalStateException.class,
                () -> transfer.insertAfter(result));
    }

    @Test
    @DisplayName("insertAfter: null → NullPointerException")
    void shouldRejectNullInsertResult() {
        assertThrows(NullPointerException.class,
                () -> transfer.insertAfter(null));
    }

    @Test
    @DisplayName("buildTable: width применяется к WML")
    void shouldApplyWidth() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(new TableCell(0, 0, "a", 1)))));
        TableSettings settings = new TableSettings(100.0, null, null);

        transfer.buildTable(data, settings).append();

        List<Object> content = pkg.getMainDocumentPart()
                .getJaxbElement().getBody().getContent();
        Tbl table = (Tbl) content.get(content.size() - 1);
        assertNotNull(table.getTblPr());
        assertNotNull(table.getTblPr().getTblW());
        assertEquals(java.math.BigInteger.valueOf(5000),
                table.getTblPr().getTblW().getW());
    }

    @Test
    @DisplayName("buildTable: alignment применяется к WML")
    void shouldApplyAlignment() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(new TableCell(0, 0, "a", 1)))));
        TableSettings settings = new TableSettings(null,
                TableAlignment.CENTER, null);

        transfer.buildTable(data, settings).append();

        List<Object> content = pkg.getMainDocumentPart()
                .getJaxbElement().getBody().getContent();
        Tbl table = (Tbl) content.get(content.size() - 1);
        assertNotNull(table.getTblPr().getJc());
    }

    @Test
    @DisplayName("buildTable: borders=true создаёт tblBorders")
    void shouldApplyBorders() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(new TableCell(0, 0, "a", 1)))));
        TableSettings settings = new TableSettings(null, null, true);

        transfer.buildTable(data, settings).append();

        List<Object> content = pkg.getMainDocumentPart()
                .getJaxbElement().getBody().getContent();
        Tbl table = (Tbl) content.get(content.size() - 1);
        assertNotNull(table.getTblPr().getTblBorders());
    }

    @Test
    @DisplayName("Публичный API не содержит WML-типов")
    void publicApiHasNoWmlTypes() {
        for (var method : TableTransfer.class.getDeclaredMethods()) {
            if (!java.lang.reflect.Modifier.isPublic(method.getModifiers())
                    || method.isSynthetic()) {
                continue;
            }
            for (var param : method.getParameterTypes()) {
                assertFalse(param.getName().startsWith("org.docx4j"),
                        "WML type in parameter of " + method);
            }
            if (method.getReturnType() != void.class
                    && !method.getReturnType().equals(TableTransfer.class)
                    && !List.class.isAssignableFrom(method.getReturnType())
                    && !method.getReturnType().equals(TableData.class)) {
                fail("Unexpected return type: " + method);
            }
        }
    }

    @Test
    @DisplayName("insertAfter вложенной таблицы: вставляет после вложенной, не после родителя")
    void shouldInsertAfterNestedTable() {
        Tbl outer = addNestedTable();
        transfer.buildTable(new TableData(List.of(
                        new TableRow(0, List.of(new TableCell(0, 0, "new", 1))))),
                new TableSettings(null, null, true));

        // Вложенная таблица имеет documentIndex = 1; снимок — одна пустая ячейка
        TableSearchResult nestedResult =
                new TableSearchResult("nested", 1, List.of(List.of("")));
        transfer.insertAfter(nestedResult);

        List<Tbl> tables = ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableFinder.collectTables(pkg);
        assertEquals(3, tables.size());
        // Новая таблица вставлена после вложенной (индекс 2)
        Tbl newTable = tables.get(2);
        assertEquals("new", firstCellText(newTable));
    }

    @Test
    @DisplayName("Поиск не включает таблицы из headers/footers")
    void shouldExcludeHeaderFooterTables() {
        addNestedTable();
        Tbl headerTable = addTableToHeader();
        assertNotNull(headerTable);

        List<Tbl> tables = ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableFinder.collectTables(pkg);
        assertFalse(tables.contains(headerTable));
    }

    private Tbl addNestedTable() {
        Tbl outer = factory.createTbl();
        pkg.getMainDocumentPart().getContent().add(outer);
        Tr tr = factory.createTr();
        Tc outerCell = factory.createTc();
        tr.getContent().add(outerCell);
        outer.getContent().add(tr);
        Tbl nested = factory.createTbl();
        outerCell.getContent().add(nested);
        Tr nestedTr = factory.createTr();
        nestedTr.getContent().add(factory.createTc());
        nested.getContent().add(nestedTr);
        return outer;
    }

    private Tbl addTableToHeader() {
        try {
            HeaderPart part = new HeaderPart();
            part.setPartName(new PartName("/word/header1.xml"));
            org.docx4j.wml.Hdr hdr = factory.createHdr();
            Tbl t = factory.createTbl();
            Tr tr = factory.createTr();
            tr.getContent().add(factory.createTc());
            t.getContent().add(tr);
            hdr.getContent().add(t);
            part.setJaxbElement(hdr);
            return t;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private String firstCellText(Tbl table) {
        for (Object row : table.getContent()) {
            if (row instanceof Tr tr) {
                for (Object cell : tr.getContent()) {
                    if (cell instanceof Tc tc) {
                        for (Object o : tc.getContent()) {
                            if (o instanceof org.docx4j.wml.P p) {
                                for (Object pr : p.getContent()) {
                                    if (pr instanceof org.docx4j.wml.R r) {
                                        for (Object ro : r.getContent()) {
                                            if (ro instanceof org.docx4j.wml.Text txt) {
                                                return txt.getValue();
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return null;
    }
}