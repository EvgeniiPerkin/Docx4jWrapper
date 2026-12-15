package ru.dev.docx4j_wrapper.table;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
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
import ru.dev.docx4j_wrapper.settings.enums.TableAlignment;

@DisplayName("TableTransfer (end-to-end)")
class TableTransferEndToEndTest {

    private WordprocessingMLPackage pkg;
    private TableTransfer transfer;
    private final ObjectFactory factory = new ObjectFactory();

    @BeforeEach
    void setUp() throws Exception {
        pkg = WordprocessingMLPackage.createPackage();
        transfer = new TableTransfer(DocumentFactory.from(pkg));
    }

    @Test
    @DisplayName("Сценарий append: find → extract → buildTable → append")
    void testAppendScenario() {
        // Создать исходную таблицу
        Tbl original = createTableWithText("Заказы", "Товар 1", "Товар 2");
        
        // Найти её
        List<TableSearchResult> results = transfer.find(
                new TableSearchCriteria(List.of("Заказы")));
        assertEquals(1, results.size());
        
        // Извлечь
        TableData data = transfer.extract(results.get(0));
        assertEquals(3, data.getRowCount());
        
        // Построить новую таблицу с настройками
        TableSettings settings = new TableSettings(100.0, TableAlignment.CENTER, true);
        transfer.buildTable(data, settings);
        
        // Вставить
        transfer.append();
        
        // Проверить итоговый порядок: две таблицы
        MainDocumentPart part = pkg.getMainDocumentPart();
        List<Tbl> tables = ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableFinder
                .collectTables(pkg);
        assertEquals(2, tables.size());
        
        // Проверить содержимое новой таблицы
        Tbl newTable = tables.get(1);
        assertNotNull(newTable.getTblPr());
        assertNotNull(newTable.getTblPr().getTblW());
        assertNotNull(newTable.getTblPr().getJc());
        assertNotNull(newTable.getTblPr().getTblBorders());
        assertEquals("Заказы", firstCellText(newTable));
    }

    @Test
    @DisplayName("Сценарий insertAfter: вставка после вложенной таблицы")
    void testInsertAfterNestedScenario() {
        // Создать таблицу с вложенной
        Tbl outer = createTableWithText("Родитель", "Ячейка");
        Tbl nested = createNestedTable(outer, "Вложенная", "Данные");
        
        // Найти вложенную таблицу
        List<TableSearchResult> results = transfer.find(
                new TableSearchCriteria(List.of("Вложенная")));
        assertEquals(1, results.size());
        assertEquals(1, results.get(0).getDocumentIndex()); // индекс 1
        
        // Построить новую таблицу
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(new TableCell(0, 0, "Новая", 1)))));
        transfer.buildTable(data, new TableSettings(null, null, true));
        
        // Вставить после вложенной
        transfer.insertAfter(results.get(0));
        
        // Проверить, что новая таблица вставлена после вложенной, не после родителя
        List<Tbl> allTables = ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableFinder
                .collectTables(pkg);
        assertEquals(3, allTables.size());
        
        // Индекс 0 — родитель, 1 — вложенная, 2 — новая
        assertEquals("Новая", firstCellText(allTables.get(2)));
    }

    @Test
    @DisplayName("Проверка настроек: ширина, выравнивание, границы сохраняются")
    void testSettingsPreservation() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(
                        new TableCell(0, 0, "A", 1),
                        new TableCell(0, 1, "B", 2)))));
        
        TableSettings settings = new TableSettings(
                75.0, TableAlignment.RIGHT, true);
        
        transfer.buildTable(data, settings);
        transfer.append();
        
        List<Object> content = pkg.getMainDocumentPart()
                .getJaxbElement().getBody().getContent();
        Tbl table = (Tbl) content.get(content.size() - 1);
        
        // Ширина: 75% = 3750 (в пятидесятилях процента)
        assertEquals(java.math.BigInteger.valueOf(3750),
                table.getTblPr().getTblW().getW());
        
        // Выравнивание
        assertEquals(org.docx4j.wml.JcEnumeration.RIGHT,
                table.getTblPr().getJc().getVal());
        
        // Границы
        assertNotNull(table.getTblPr().getTblBorders());
    }

    private Tbl createTableWithText(String header, String... cellTexts) {
        Tbl table = factory.createTbl();
        pkg.getMainDocumentPart().getContent().add(table);
        
        // Заголовочная строка
        Tr headerRow = factory.createTr();
        Tc headerCell = factory.createTc();
        P headerPara = factory.createP();
        R headerRun = factory.createR();
        Text headerText = factory.createText();
        headerText.setValue(header);
        headerRun.getContent().add(headerText);
        headerPara.getContent().add(headerRun);
        headerCell.getContent().add(headerPara);
        headerRow.getContent().add(headerCell);
        table.getContent().add(headerRow);
        
        // Строки данных
        for (String cellText : cellTexts) {
            Tr dataRow = factory.createTr();
            Tc dataCell = factory.createTc();
            P dataPara = factory.createP();
            R dataRun = factory.createR();
            Text dataText = factory.createText();
            dataText.setValue(cellText);
            dataRun.getContent().add(dataText);
            dataPara.getContent().add(dataRun);
            dataCell.getContent().add(dataPara);
            dataRow.getContent().add(dataCell);
            table.getContent().add(dataRow);
        }
        
        return table;
    }

    private Tbl createNestedTable(Tbl parent, String header, String... cellTexts) {
        // Найти первую ячейку родительской таблицы
        Tr firstRow = (Tr) parent.getContent().get(1);
        Tc firstCell = (Tc) firstRow.getContent().get(0);
        
        Tbl nested = factory.createTbl();
        firstCell.getContent().add(nested);
        
        // Заголовочная строка
        Tr headerRow = factory.createTr();
        Tc headerCell = factory.createTc();
        P headerPara = factory.createP();
        R headerRun = factory.createR();
        Text headerText = factory.createText();
        headerText.setValue(header);
        headerRun.getContent().add(headerText);
        headerPara.getContent().add(headerRun);
        headerCell.getContent().add(headerPara);
        headerRow.getContent().add(headerCell);
        nested.getContent().add(headerRow);
        
        // Строки данных
        for (String cellText : cellTexts) {
            Tr dataRow = factory.createTr();
            Tc dataCell = factory.createTc();
            P dataPara = factory.createP();
            R dataRun = factory.createR();
            Text dataText = factory.createText();
            dataText.setValue(cellText);
            dataRun.getContent().add(dataText);
            dataPara.getContent().add(dataRun);
            dataCell.getContent().add(dataPara);
            dataRow.getContent().add(dataCell);
            nested.getContent().add(dataRow);
        }
        
        return nested;
    }

    private String firstCellText(Tbl table) {
        for (Object row : table.getContent()) {
            if (row instanceof Tr tr) {
                for (Object cell : tr.getContent()) {
                    if (cell instanceof Tc tc) {
                        for (Object obj : tc.getContent()) {
                            if (obj instanceof P p) {
                                for (Object run : p.getContent()) {
                                    if (run instanceof R r) {
                                        for (Object textObj : r.getContent()) {
                                            if (textObj instanceof Text text) {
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
        return null;
    }
}