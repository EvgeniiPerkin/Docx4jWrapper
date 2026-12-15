package ru.dev.docx4j_wrapper.table;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tr;
import org.docx4j.wml.Tc;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.Text;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.TableSettings;

/**
 * Граничные случаи и устойчивость {@link TableTransfer}:
 * чужие/несуществующие результаты, повторные и преждевременные вызовы.
 */
@DisplayName("TableTransfer (граничные случаи)")
class TableTransferEdgeCaseTest {

    private final ObjectFactory factory = new ObjectFactory();

    private WordprocessingMLPackage pkg;
    private TableTransfer transfer;

    @BeforeEach
    void setUp() throws Exception {
        pkg = WordprocessingMLPackage.createPackage();
        transfer = new TableTransfer(DocumentFactory.from(pkg));
    }

    // --- 1. несуществующий результат ---------------------------------------

    @Test
    @DisplayName("extract: индекс вне границ документа → IllegalArgumentException")
    void extractOutOfBoundsIndex() {
        addTable("Таблица A", "данные");
        TableSearchResult bogus = new TableSearchResult("Таблица A", 5, List.of());

        assertThrows(IllegalArgumentException.class, () -> transfer.extract(bogus));
    }

    @Test
    @DisplayName("TableSearchResult: отрицательный индекс отклоняется конструктором")
    void negativeIndexRejectedAtConstruction() {
        assertThrows(IllegalArgumentException.class,
                () -> new TableSearchResult("x", -1, List.of()));
    }

    // --- 2. результат из другого документа ---------------------------------

    @Test
    @DisplayName("extract: результат чужого документа (тот же индекс) → IllegalArgumentException")
    void extractResultFromAnotherDocument() throws Exception {
        // Документ A: таблица с заголовком "A" и содержимым "a1"
        WordprocessingMLPackage pkgA = WordprocessingMLPackage.createPackage();
        addTableTo(pkgA, "A", "a1");
        TableSearchResult resultA = new TableTransfer(DocumentFactory.from(pkgA))
                .find(new TableSearchCriteria(List.of("A"))).get(0);

        // Документ B: таблица на том же индексе 0, но с другим содержимым
        addTable("B", "b1");

        assertThrows(IllegalArgumentException.class,
                () -> transfer.extract(resultA));
    }

    @Test
    @DisplayName("insertAfter: результат чужого документа (тот же индекс) → IllegalArgumentException")
    void insertAfterResultFromAnotherDocument() throws Exception {
        WordprocessingMLPackage pkgA = WordprocessingMLPackage.createPackage();
        addTableTo(pkgA, "A", "a1");
        TableSearchResult resultA = new TableTransfer(DocumentFactory.from(pkgA))
                .find(new TableSearchCriteria(List.of("A"))).get(0);

        // В своём документе есть таблица на том же индексе 0, но другая
        addTable("B", "b1");
        transfer.buildTable(new TableData(List.of(
                        new TableRow(0, List.of(new TableCell(0, 0, "X", 1))))),
                new TableSettings(null, null, true));

        assertThrows(IllegalArgumentException.class,
                () -> transfer.insertAfter(resultA));
        // Вставка не произошла
        assertEquals(1, countTables());
    }

    // --- 3. повторная вставка ----------------------------------------------

    @Test
    @DisplayName("Повторный append() после успешной вставки → IllegalStateException, без дублирования")
    void repeatedAppendDoesNotDuplicate() {
        addTable("A", "a1");
        transfer.buildTable(new TableData(List.of(
                        new TableRow(0, List.of(new TableCell(0, 0, "new", 1))))),
                new TableSettings(null, null, true));
        transfer.append();

        assertThrows(IllegalStateException.class, transfer::append);
        assertEquals(2, countTables());
    }

    @Test
    @DisplayName("Повторный insertAfter() после успешной вставки → IllegalStateException, без дублирования")
    void repeatedInsertAfterDoesNotDuplicate() {
        addTable("A", "a1");
        List<TableSearchResult> found =
                transfer.find(new TableSearchCriteria(List.of("A")));
        transfer.buildTable(new TableData(List.of(
                        new TableRow(0, List.of(new TableCell(0, 0, "new", 1))))),
                new TableSettings(null, null, true));
        transfer.insertAfter(found.get(0));

        assertThrows(IllegalStateException.class, () -> transfer.insertAfter(found.get(0)));
        assertEquals(2, countTables());
    }

    // --- 4. вызов до buildTable --------------------------------------------

    @Test
    @DisplayName("append() до buildTable → IllegalStateException")
    void appendBeforeBuildTable() {
        assertThrows(IllegalStateException.class, transfer::append);
    }

    @Test
    @DisplayName("insertAfter() до buildTable → IllegalStateException")
    void insertAfterBeforeBuildTable() {
        addTable("A", "a1");
        List<TableSearchResult> found =
                transfer.find(new TableSearchCriteria(List.of("A")));
        assertThrows(IllegalStateException.class,
                () -> transfer.insertAfter(found.get(0)));
    }

    // --- помощники ----------------------------------------------------------

    private void addTable(String heading, String cellText) {
        addTableTo(pkg, heading, cellText);
    }

    private void addTableTo(WordprocessingMLPackage target,
                            String heading, String cellText) {
        Tbl table = factory.createTbl();
        target.getMainDocumentPart().getContent().add(table);
        table.getContent().add(row(heading));
        table.getContent().add(row(cellText));
    }

    private Tr row(String text) {
        Tr tr = factory.createTr();
        Tc tc = factory.createTc();
        P p = factory.createP();
        R r = factory.createR();
        Text t = factory.createText();
        t.setValue(text);
        r.getContent().add(t);
        p.getContent().add(r);
        tc.getContent().add(p);
        tr.getContent().add(tc);
        return tr;
    }

    private int countTables() {
        return ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableFinder
                .collectTables(pkg).size();
    }
}