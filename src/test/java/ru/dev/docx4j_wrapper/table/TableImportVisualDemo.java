package ru.dev.docx4j_wrapper.table;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableFinder;
import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.TableBuilder;
import ru.dev.docx4j_wrapper.builder.TableCellBuilder;
import ru.dev.docx4j_wrapper.builder.TableRowBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.settings.TableSettings;
import ru.dev.docx4j_wrapper.settings.enums.TableAlignment;

/**
 * Визуальный демо-тест импорта таблицы между документами.
 *
 * <p>Создаёт документ-источник {@code target/test-docs/table-import-source.docx}
 * с таблицей 3 колонки × 10 строк, затем находит её и импортирует в
 * документ-приёмник {@code target/test-docs/table-import-target.docx}.
 * Оба файла сохраняются для визуального открытия в Word.</p>
 */
@DisplayName("Визуальное демо: импорт таблицы из первого документа во второй")
class TableImportVisualDemo {

    @Test
    void createDemoDocuments() throws Exception {
        Path workDir = Path.of("target", "test-docs");
        Files.createDirectories(workDir);
        File sourceFile = workDir.resolve("table-import-source.docx").toFile();
        File targetFile = workDir.resolve("table-import-target.docx").toFile();

        // --- Документ 1 (источник): таблица 3 колонки × 10 строк ---
        DocumentContext sourceContext = DocumentFactory.create();
        TableBuilder table = new TableBuilder()
                .width(100.0)
                .alignment(TableAlignment.CENTER)
                .borders(true)
                .column(100.0 / 3)
                .column(100.0 / 3)
                .column(100.0 / 3);

        // Заголовочная строка
        table.add(new TableRowBuilder()
                .repeatHeader(true)
                .add(cell("№"))
                .add(cell("Товар"))
                .add(cell("Цена, руб"))
                .build());

        // 9 строк данных → всего 10 строк
        String[][] data = {
                {"1", "Ноутбук",        "75 000"},
                {"2", "Мышь",           "1 200"},
                {"3", "Клавиатура",     "3 500"},
                {"4", "Монитор 27\"",   "22 000"},
                {"5", "Веб-камера",     "4 800"},
                {"6", "Гарнитура",      "6 300"},
                {"7", "Коврик для мыши","600"},
                {"8", "Подставка",      "2 100"},
                {"9", "Кабель USB-C",   "900"},
        };
        for (String[] row : data) {
            table.add(new TableRowBuilder()
                    .add(cell(row[0]))
                    .add(cell(row[1]))
                    .add(cell(row[2]))
                    .build());
        }

        new DocumentBuilder(sourceContext).content().add(table.build());
        sourceContext.getWordPackage().save(sourceFile);

        assertTrue(sourceFile.exists());
        assertEquals(1, Docx4jTableFinder.collectTables(
                sourceContext.getWordPackage()).size());

        // --- Документ 2 (приёмник): импорт найденной таблицы ---
        DocumentContext targetContext = DocumentFactory.create();
        new DocumentBuilder(targetContext).content()
                .add(new ParagraphBuilder().text("Импортированная таблица:").build());

        // Поиск и извлечение — в документе-источнике
        TableTransfer sourceTransfer = new TableTransfer(sourceContext);
        List<TableSearchResult> found = sourceTransfer.find(
                new TableSearchCriteria(List.of("Товар")));
        assertEquals(1, found.size());
        TableData extracted = sourceTransfer.extract(found.get(0));
        assertEquals(10, extracted.getRowCount());

        // Форматирование: к третьей колонке (цена) добавляем «₽».
        // Строка заголовка (индекс 0) не форматируется.
        TableData formatted = withRubles(extracted);

        // Сборка и вставка — в документе-приёмнике
        TableTransfer targetTransfer = new TableTransfer(targetContext);
        targetTransfer.buildTable(formatted,
                        new TableSettings(100.0, TableAlignment.CENTER, true))
                .append();

        targetContext.getWordPackage().save(targetFile);

        assertTrue(targetFile.exists());
        assertEquals(1, Docx4jTableFinder.collectTables(
                targetContext.getWordPackage()).size());
    }

    /** Копия данных таблицы, где в третьей колонке к цене добавлен знак «₽». */
    private static TableData withRubles(TableData source) {
        List<TableRow> rows = new java.util.ArrayList<>();
        for (TableRow row : source.getRows()) {
            if (row.getRowIndex() == 0) {
                rows.add(row);
                continue;
            }
            List<TableCell> cells = new java.util.ArrayList<>();
            for (TableCell cell : row.getCells()) {
                String text = cell.getColIndex() == 2 && cell.getText() != null
                        ? cell.getText() + " ₽"
                        : cell.getText();
                cells.add(new TableCell(cell.getRowIndex(), cell.getColIndex(),
                        text, cell.getColSpan()));
            }
            rows.add(new TableRow(row.getRowIndex(), List.copyOf(cells)));
        }
        return new TableData(List.copyOf(rows));
    }

    private static TableCellContent cell(String text) {
        return new TableCellBuilder()
                .add(new ParagraphBuilder().text(text).build())
                .build();
    }
}