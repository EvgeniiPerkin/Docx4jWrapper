package ru.dev.docx4j_wrapper.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Тесты моделей таблицы: TableContent, TableRowContent, TableCellContent.
 *
 * Для каждой модели проверяем:
 * 1. Конструктор не принимает null вместо списка.
 * 2. Конструктор не принимает null внутри списка.
 * 3. Изменение исходного списка после создания модели не меняет модель.
 * 4. Через геттер нельзя изменить список.
 */
@DisplayName("Тесты моделей таблицы")
class TableContentTest {

    // =====================================================================
    // TableContent
    // =====================================================================

    @Nested
    @DisplayName("TableContent")
    class TableContentTests {

        @Test
        @DisplayName("Конструктор не принимает null вместо списка")
        void constructor_rejectsNullList() {
            assertThrows(NullPointerException.class,
                    () -> new TableContent(null));
        }

        @Test
        @DisplayName("Конструктор не принимает null внутри списка")
        void constructor_rejectsNullElements() {
            List<TableRowContent> rows = new ArrayList<>();
            rows.add(null);

            assertThrows(IllegalArgumentException.class,
                    () -> new TableContent(rows));
        }

        @Test
        @DisplayName("Изменение исходного списка не меняет модель")
        void originalListModification_doesNotAffectModel() {
            List<TableRowContent> rows = new ArrayList<>();
            rows.add(createRow());

            TableContent table = new TableContent(rows);

            // Меняем исходный список после создания модели
            rows.add(createRow());
            rows.remove(0);

            assertEquals(1, table.getRows().size(),
                    "Модель не должна зависеть от исходного списка");
        }

        @Test
        @DisplayName("Через геттер нельзя изменить список")
        void getter_returnsUnmodifiableList() {
            TableContent table = new TableContent(List.of(createRow()));

            assertThrows(UnsupportedOperationException.class,
                    () -> table.getRows().add(createRow()));
        }
    }

    // =====================================================================
    // TableRowContent
    // =====================================================================

    @Nested
    @DisplayName("TableRowContent")
    class TableRowContentTests {

        @Test
        @DisplayName("Конструктор не принимает null вместо списка")
        void constructor_rejectsNullList() {
            assertThrows(NullPointerException.class,
                    () -> new TableRowContent(null));
        }

        @Test
        @DisplayName("Конструктор не принимает null внутри списка")
        void constructor_rejectsNullElements() {
            List<TableCellContent> cells = new ArrayList<>();
            cells.add(null);

            assertThrows(IllegalArgumentException.class,
                    () -> new TableRowContent(cells));
        }

        @Test
        @DisplayName("Изменение исходного списка не меняет модель")
        void originalListModification_doesNotAffectModel() {
            List<TableCellContent> cells = new ArrayList<>();
            cells.add(createCell());

            TableRowContent row = new TableRowContent(cells);

            // Меняем исходный список после создания модели
            cells.add(createCell());
            cells.remove(0);

            assertEquals(1, row.getCells().size(),
                    "Модель не должна зависеть от исходного списка");
        }

        @Test
        @DisplayName("Через геттер нельзя изменить список")
        void getter_returnsUnmodifiableList() {
            TableRowContent row = new TableRowContent(List.of(createCell()));

            assertThrows(UnsupportedOperationException.class,
                    () -> row.getCells().add(createCell()));
        }
    }

    // =====================================================================
    // TableCellContent
    // =====================================================================

    @Nested
    @DisplayName("TableCellContent")
    class TableCellContentTests {

        @Test
        @DisplayName("Конструктор не принимает null вместо списка")
        void constructor_rejectsNullList() {
            assertThrows(NullPointerException.class,
                    () -> new TableCellContent(null));
        }

        @Test
        @DisplayName("Конструктор не принимает null внутри списка")
        void constructor_rejectsNullElements() {
            List<ContentBlock> content = new ArrayList<>();
            content.add(null);

            assertThrows(IllegalArgumentException.class,
                    () -> new TableCellContent(content));
        }

        @Test
        @DisplayName("Изменение исходного списка не меняет модель")
        void originalListModification_doesNotAffectModel() {
            List<ContentBlock> content = new ArrayList<>();
            content.add(createContentBlock());

            TableCellContent cell = new TableCellContent(content);

            // Меняем исходный список после создания модели
            content.add(createContentBlock());
            content.remove(0);

            assertEquals(1, cell.getContent().size(),
                    "Модель не должна зависеть от исходного списка");
        }

        @Test
        @DisplayName("Через геттер нельзя изменить список")
        void getter_returnsUnmodifiableList() {
            TableCellContent cell =
                    new TableCellContent(List.of(createContentBlock()));

            assertThrows(UnsupportedOperationException.class,
                    () -> cell.getContent().add(createContentBlock()));
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private ContentBlock createContentBlock() {
        return new ParagraphContent(List.of(), null);
    }

    private TableCellContent createCell() {
        return new TableCellContent(List.of(createContentBlock()));
    }

    private TableRowContent createRow() {
        return new TableRowContent(List.of(createCell()));
    }
}
