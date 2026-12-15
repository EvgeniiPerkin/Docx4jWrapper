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
    @DisplayName("Два документа: одинаковый текст и index → чужая таблица отклоняется")
    void sameTextAcrossDocumentsIsRejected() throws Exception {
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

        // Проверка по identity: токен A не найден в документе B
        assertThrows(IllegalArgumentException.class,
                () -> transferB.extract(resultA));
    }

    @Test
    @DisplayName("Один документ, две одинаковые таблицы: результат первой принимает свою")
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

        // Токен первой таблицы указывает на таблицу с index 0 —
        // extract возвращает именно её (identity), а не любую похожую
        TableData data = transfer.extract(found.get(0));
        assertNotNull(data);
        assertEquals(2, data.getRows().size());
    }

    @Test
    @DisplayName("Вставка после первой из двух одинаковых таблиц: identity-ориентир")
    void resultOfFirstUsedForSecondInsertion() throws Exception {
        WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage();
        addTableTo(pkg, "A", "x");
        addTableTo(pkg, "A", "x");

        TableTransfer transfer = new TableTransfer(DocumentFactory.from(pkg));
        List<TableSearchResult> found =
                transfer.find(new TableSearchCriteria(List.of("A")));
        TableSearchResult reference = found.get(0);

        transfer.buildTable(new TableData(List.of(
                        new TableRow(0, List.of(new TableCell(0, 0, "new", 1))))),
                new TableSettings(null, null, true));
        transfer.insertAfter(reference);

        // Вставка после index 0 (первая таблица), не после второй
        List<Tbl> tables = ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableFinder
                .collectTables(pkg);
        assertEquals(3, tables.size());
        assertEquals("new", firstCellText(tables.get(1)));
    }

    private String firstCellText(Tbl table) {
        for (Object row : table.getContent()) {
            if (row instanceof Tr tr) {
                for (Object cell : tr.getContent()) {
                    if (cell instanceof Tc tc) {
                        for (Object p : tc.getContent()) {
                            if (p instanceof P para) {
                                for (Object r : para.getContent()) {
                                    if (r instanceof R run) {
                                        for (Object t : run.getContent()) {
                                            if (t instanceof Text text) {
                                                return text.getValue();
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
        return "";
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