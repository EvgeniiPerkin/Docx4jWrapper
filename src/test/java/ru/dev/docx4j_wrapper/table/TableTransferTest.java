package ru.dev.docx4j_wrapper.table;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.Tbl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.TableRowBuilder;
import ru.dev.docx4j_wrapper.builder.TableBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.TableSettings;
import ru.dev.docx4j_wrapper.settings.enums.TableAlignment;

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
}