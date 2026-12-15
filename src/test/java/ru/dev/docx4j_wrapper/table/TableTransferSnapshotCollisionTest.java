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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.TableSettings;

/**
 * Характеризующие тесты коллизий текстовых снимков: показывают, что
 * {@code matchesSnapshot()} сравнивает только текст и может ошибочно
 * принять чужую или иную таблицу с идентичным текстовым содержимым.
 */
@DisplayName("TableTransfer (коллизии снимков)")
class TableTransferSnapshotCollisionTest {

    private final ObjectFactory factory = new ObjectFactory();

    @Test
    @DisplayName("Два документа: одинаковый текст и index → чужая таблица принимается")
    void sameTextAcrossDocumentsIsAccepted() throws Exception {
        // Документ A: заголовок "Отчёт", ячейка "данные"
        WordprocessingMLPackage pkgA = WordprocessingMLPackage.createPackage();
        addTableTo(pkgA, "Отчёт", "данные");
        TableSearchResult resultA = new TableTransfer(DocumentFactory.from(pkgA))
                .find(new TableSearchCriteria(List.of("Отчёт"))).get(0);
        assertEquals(0, resultA.getDocumentIndex());

        // Документ B: тот же текст, тот же index 0 — но это другой объект
        WordprocessingMLPackage pkgB = WordprocessingMLPackage.createPackage();
        addTableTo(pkgB, "Отчёт", "данные");
        TableTransfer transferB = new TableTransfer(DocumentFactory.from(pkgB));

        // ТЕКУЩЕЕ ПОВЕДЕНИЕ: снимок совпадает по тексту → чужой результат принимается
        TableData data = transferB.extract(resultA);
        assertNotNull(data);
        assertEquals("Отчёт", data.getRows().get(0).getCells().get(0).getText());
    }

    @Test
    @DisplayName("Один документ, две одинаковые таблицы: результат первой принимается для второй")
    void identicalTablesInOneDocumentAreInterchangeable() throws Exception {
        WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage();
        addTableTo(pkg, "Отчёт", "данные");
        addTableTo(pkg, "Отчёт", "данные");

        TableTransfer transfer = new TableTransfer(DocumentFactory.from(pkg));
        List<TableSearchResult> found =
                transfer.find(new TableSearchCriteria(List.of("Отчёт")));
        assertEquals(1, found.size());
        // find возвращает первую таблицу (index 0)
        assertEquals(0, found.get(0).getDocumentIndex());

        // Таблица на index 1 идентична по тексту → принимается как "своя"
        TableSearchResult second =
                new TableSearchResult("Отчёт", 1, found.get(0).getRows());
        TableData data = transfer.extract(second);
        assertNotNull(data);

        // ТЕКУЩЕЕ ПОВЕДЕНИЕ: различить две одинаковые таблицы невозможно
    }

    @Test
    @DisplayName("Результат первой таблицы используется для вставки после второй (одинаковый текст)")
    void resultOfFirstUsedForSecondInsertion() throws Exception {
        WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage();
        addTableTo(pkg, "A", "x");
        addTableTo(pkg, "A", "x");

        TableTransfer transfer = new TableTransfer(DocumentFactory.from(pkg));
        List<TableSearchResult> found =
                transfer.find(new TableSearchCriteria(List.of("A")));
        // Ориентир — первая таблица (index 0), но снимок совпадает и со второй
        TableSearchResult reference = found.get(0);

        transfer.buildTable(new TableData(List.of(
                        new TableRow(0, List.of(new TableCell(0, 0, "new", 1))))),
                new TableSettings(null, null, true));
        transfer.insertAfter(reference);

        // Вставка произошла после index 0 — корректно для первого результата,
        // но проверка владения не смогла бы отличить его от второго
        List<Tbl> tables = ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableFinder
                .collectTables(pkg);
        assertEquals(3, tables.size());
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
}