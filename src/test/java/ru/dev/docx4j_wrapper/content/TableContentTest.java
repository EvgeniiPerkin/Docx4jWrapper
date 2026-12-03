package ru.dev.docx4j_wrapper.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.CellMargins;
import ru.dev.docx4j_wrapper.settings.RowHeight;
import ru.dev.docx4j_wrapper.settings.TableColumnSettings;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalAlignment;
import ru.dev.docx4j_wrapper.settings.enums.RowHeightRule;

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

        @Test
        @DisplayName("Сохраняет настройки столбцов")
        void constructor_storesColumnSettings() {
            List<TableColumnSettings> columns = List.of(
                    new TableColumnSettings(30.0),
                    new TableColumnSettings(70.0));

            TableContent table = new TableContent(
                    List.of(createRow()), null, columns);

            assertEquals(2, table.getColumns().size());
            assertEquals(30.0, table.getColumns().get(0).getWidth());
            assertEquals(70.0, table.getColumns().get(1).getWidth());
        }

        @Test
        @DisplayName("Защищает список столбцов от изменений исходной коллекции")
        void originalColumnsListModification_doesNotAffectModel() {
            List<TableColumnSettings> columns = new ArrayList<>();
            columns.add(new TableColumnSettings(30.0));

            TableContent table = new TableContent(
                    List.of(createRow()), null, columns);

            // Меняем исходный список после создания модели
            columns.add(new TableColumnSettings(70.0));

            assertEquals(1, table.getColumns().size(),
                    "Модель не должна зависеть от исходного списка столбцов");
        }

        @Test
        @DisplayName("Через геттер нельзя изменить список столбцов")
        void columnsGetter_returnsUnmodifiableList() {
            TableContent table = new TableContent(
                    List.of(createRow()), null,
                    List.of(new TableColumnSettings(30.0)));

            assertThrows(UnsupportedOperationException.class,
                    () -> table.getColumns()
                            .add(new TableColumnSettings(70.0)));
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

        @Test
        @DisplayName("Сохраняет заданную высоту строки")
        void shouldStoreHeight() {
            RowHeight height = new RowHeight(
                    BigInteger.valueOf(500),
                    RowHeightRule.EXACT);

            TableRowContent row = new TableRowContent(
                    List.of(createCell()),
                    height);

            assertEquals(height, row.getHeight());
            assertEquals(BigInteger.valueOf(500), row.getHeight().getValue());
            assertEquals(RowHeightRule.EXACT, row.getHeight().getRule());
        }

        @Test
        @DisplayName("Высота не задана по умолчанию")
        void shouldHaveNullHeightByDefault() {
            TableRowContent row = new TableRowContent(List.of(createCell()));

            assertNull(row.getHeight());
        }

        @Test
        @DisplayName("Сохраняет заданный repeatHeader")
        void shouldStoreRepeatHeader() {
            TableRowContent row = new TableRowContent(
                    List.of(createCell()),
                    null,
                    true);

            assertEquals(Boolean.TRUE, row.getRepeatHeader());
        }

        @Test
        @DisplayName("repeatHeader не задан по умолчанию")
        void shouldHaveNullRepeatHeaderByDefault() {
            TableRowContent row = new TableRowContent(List.of(createCell()));

            assertNull(row.getRepeatHeader());
        }

        @Test
        @DisplayName("Сохраняет заданный cantSplit")
        void shouldStoreCantSplit() {
            TableRowContent row = new TableRowContent(
                    List.of(createCell()),
                    null,
                    null,
                    true);

            assertEquals(Boolean.TRUE, row.getCantSplit());
        }

        @Test
        @DisplayName("Старые конструкторы сохраняют обратную совместимость (cantSplit == null)")
        void oldConstructors_keepBackwardCompatibility() {
            RowHeight height = new RowHeight(
                    BigInteger.valueOf(500),
                    RowHeightRule.EXACT);

            // 1-arg
            TableRowContent oneArg = new TableRowContent(List.of(createCell()));
            assertNull(oneArg.getCantSplit());

            // 2-arg
            TableRowContent twoArg = new TableRowContent(
                    List.of(createCell()), height);
            assertNull(twoArg.getCantSplit());

            // 3-arg
            TableRowContent threeArg = new TableRowContent(
                    List.of(createCell()), height, true);
            assertNull(threeArg.getCantSplit());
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

        @Test
        @DisplayName("Сохраняет вертикальное выравнивание")
        void shouldStoreVerticalAlignment() {
            TableCellContent cell = new TableCellContent(
                    List.of(createContentBlock()),
                    CellVerticalAlignment.CENTER);

            assertEquals(CellVerticalAlignment.CENTER,
                    cell.getVerticalAlignment());
        }

        @Test
        @DisplayName("Допускает null для вертикального выравнивания")
        void shouldAllowNullVerticalAlignment() {
            TableCellContent cell =
                    new TableCellContent(List.of(createContentBlock()));

            assertNull(cell.getVerticalAlignment());
        }

        @Test
        @DisplayName("Сохраняет содержимое при заданном выравнивании")
        void shouldPreserveContentWhenVerticalAlignmentIsSet() {
            ContentBlock block = createContentBlock();

            TableCellContent cell = new TableCellContent(
                    List.of(block),
                    CellVerticalAlignment.BOTTOM);

            assertEquals(1, cell.getContent().size());
            assertEquals(block, cell.getContent().get(0));
            assertEquals(CellVerticalAlignment.BOTTOM,
                    cell.getVerticalAlignment());
        }

        @Test
        @DisplayName("Сохраняет заданные отступы ячейки")
        void shouldStoreMargins() {
            CellMargins margins = new CellMargins(
                    BigInteger.valueOf(100),
                    BigInteger.valueOf(200),
                    BigInteger.valueOf(300),
                    BigInteger.valueOf(400));

            TableCellContent cell = new TableCellContent(
                    List.of(createContentBlock()),
                    null,
                    null,
                    null,
                    margins);

            assertEquals(margins, cell.getMargins());
            assertEquals(BigInteger.valueOf(100), cell.getMargins().getTop());
            assertEquals(BigInteger.valueOf(200), cell.getMargins().getRight());
            assertEquals(BigInteger.valueOf(300), cell.getMargins().getBottom());
            assertEquals(BigInteger.valueOf(400), cell.getMargins().getLeft());
        }

        @Test
        @DisplayName("Отступы не заданы по умолчанию")
        void shouldHaveNullMarginsByDefault() {
            TableCellContent cell = new TableCellContent(
                    List.of(createContentBlock()));

            assertNull(cell.getMargins());
        }

        @Test
        @DisplayName("Сохраняет заданный цвет заливки")
        void shouldStoreBackgroundColor() {
            TableCellContent cell = new TableCellContent(
                    List.of(createContentBlock()),
                    null,
                    null,
                    null,
                    null,
                    "FF0000");

            assertEquals("FF0000", cell.getBackgroundColor());
        }

        @Test
        @DisplayName("Цвет заливки не задан по умолчанию")
        void shouldHaveNullBackgroundColorByDefault() {
            TableCellContent cell = new TableCellContent(
                    List.of(createContentBlock()));

            assertNull(cell.getBackgroundColor());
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
