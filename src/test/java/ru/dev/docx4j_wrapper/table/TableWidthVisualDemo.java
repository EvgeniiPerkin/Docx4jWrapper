package ru.dev.docx4j_wrapper.table;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableFinder;
import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.TableBuilder;
import ru.dev.docx4j_wrapper.builder.TableCellBuilder;
import ru.dev.docx4j_wrapper.builder.TableRowBuilder;
import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.enums.RowHeightRule;
import ru.dev.docx4j_wrapper.settings.enums.TableAlignment;

/**
 * Визуальный демо-тест абсолютных ширин таблицы и колонок в сантиметрах
 * и высот строк в сантиметрах.
 *
 * <p>Создаёт документ {@code target/test-docs/table-width-cm-demo.docx}
 * с тремя таблицами для сравнения:</p>
 * <ol>
 *   <li>абсолютная ширина 12 см, колонки 4/4/4 см, высота строк 0.8 см;</li>
 *   <li>то же содержимое, но ширины в процентах (старый способ);</li>
 *   <li>высоты строк: обычная, AT_LEAST 1 см, EXACT 2 см.</li>
 * </ol>
 *
 * <p>Файл сохраняется для визуального открытия в Word.</p>
 */
@DisplayName("Визуальное демо: ширины таблицы в см и высоты строк в см")
class TableWidthVisualDemo {

    @Test
    void createDemoDocument() throws Exception {
        Path workDir = Path.of("target", "test-docs");
        Files.createDirectories(workDir);
        File file = workDir.resolve("table-width-cm-demo.docx").toFile();

        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        // ===== Таблица 1: абсолютная ширина 12 см (колонки 4 + 4 + 4) =====
        builder.content().add(new ParagraphBuilder()
                .text("1. Абсолютная ширина: 12 см, колонки 4/4/4 см, высота строк 0.8 см")
                .build());

        builder.content().add(new TableBuilder()
                .widthCm(12.0)
                .columnsCm(12.0, 4.0, 4.0, 4.0)
                .alignment(TableAlignment.LEFT)
                .borders(true)
                .add(headerRow().build())
                .add(dataRow("1", "Ноутбук", "75 000").build())
                .add(dataRow("2", "Мышь", "1 200").build())
                .add(dataRow("3", "Клавиатура", "3 500").build())
                .build());

        // ===== Таблица 2: ширины в процентах (старый способ, для сравнения) =====
        builder.content().add(new ParagraphBuilder()
                .text("2. Проценты (старый способ): 100%, колонки 33.3/33.3/33.4%")
                .build());

        builder.content().add(new TableBuilder()
                .width(100.0)
                .alignment(TableAlignment.LEFT)
                .borders(true)
                .column(100.0 / 3)
                .column(100.0 / 3)
                .column(100.0 / 3)
                .add(headerRow().build())
                .add(dataRow("1", "Ноутбук", "75 000").build())
                .add(dataRow("2", "Мышь", "1 200").build())
                .add(dataRow("3", "Клавиатура", "3 500").build())
                .build());

        // ===== Таблица 3: высоты строк =====
        builder.content().add(new ParagraphBuilder()
                .text("3. Высоты строк: без высоты / AT_LEAST 1 см / EXACT 2 см")
                .build());

        builder.content().add(new TableBuilder()
                .widthCm(12.0)
                .columnsCm(12.0, 6.0, 6.0)
                .alignment(TableAlignment.LEFT)
                .borders(true)
                .add(new TableRowBuilder()
                        .add(cell("Обычная высота (не задана)"))
                        .add(cell("Минимум 1 см, текст короче — строка ниже"))
                        .build())
                .add(new TableRowBuilder()
                        .heightCm(1.0, RowHeightRule.AT_LEAST)
                        .add(cell("AT_LEAST 1 см"))
                        .add(cell("Если текст не влезает — строка вырастет"))
                        .build())
                .add(new TableRowBuilder()
                        .heightCm(2.0, RowHeightRule.EXACT)
                        .add(cell("EXACT 2 см"))
                        .add(cell("Строго 2 см, независимо от текста"))
                        .build())
                .build());

        context.getWordPackage().save(file);

        assertTrue(file.exists());
        assertTrue(file.length() > 0);
        // Три таблицы в документе
        assertEquals3Tables(context);
    }

    /** Проверка, что в документе ровно три таблицы. */
    private void assertEquals3Tables(DocumentContext context) {
        org.junit.jupiter.api.Assertions.assertEquals(
                3, Docx4jTableFinder.collectTables(context.getWordPackage()).size());
    }

    private static TableRowBuilder headerRow() {
        return new TableRowBuilder()
                .repeatHeader(true)
                .add(cell("№"))
                .add(cell("Товар"))
                .add(cell("Цена, руб"));
    }

    private static TableRowBuilder dataRow(String num, String name, String price) {
        return new TableRowBuilder()
                .heightCm(0.8, RowHeightRule.AT_LEAST)
                .add(cell(num))
                .add(cell(name))
                .add(cell(price));
    }

    private static TableCellContent cell(String text) {
        return new TableCellBuilder()
                .add(new ParagraphBuilder().text(text).build())
                .build();
    }
}