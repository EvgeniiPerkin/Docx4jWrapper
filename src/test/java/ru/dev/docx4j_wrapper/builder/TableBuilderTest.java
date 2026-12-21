package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;
import ru.dev.docx4j_wrapper.settings.BorderColor;
import ru.dev.docx4j_wrapper.settings.BorderSize;
import ru.dev.docx4j_wrapper.settings.TableBorders;
import ru.dev.docx4j_wrapper.settings.TableCellSpacing;
import ru.dev.docx4j_wrapper.settings.TableIndent;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalMerge;
import ru.dev.docx4j_wrapper.settings.enums.RelativeVerticalPosition;
import ru.dev.docx4j_wrapper.settings.enums.TableAlignment;

@DisplayName("TableBuilder")
class TableBuilderTest {

    // =====================================================================
    // 1. Пустой билдер
    // =====================================================================

    @Nested
    @DisplayName("Пустой билдер")
    class EmptyBuilder {

        @Test
        @DisplayName("build() возвращает таблицу без строк")
        void build_emptyBuilder_returnsEmptyTable() {
            TableContent table = new TableBuilder().build();

            assertNotNull(table);
            assertNotNull(table.getRows());
            assertTrue(table.getRows().isEmpty());
        }
    }

    // =====================================================================
    // 2. Добавление строк
    // =====================================================================

    @Nested
    @DisplayName("Добавление строк")
    class AddingRows {

        @Test
        @DisplayName("Добавление одной строки сохраняет её")
        void build_singleRow_preserved() {
            TableContent table = new TableBuilder()
                    .add(row("Первый"))
                    .build();

            assertEquals(1, table.getRows().size());
            assertEquals("Первый", textOf(table.getRows().get(0)));
        }

        @Test
        @DisplayName("Добавление нескольких строк сохраняет количество и порядок")
        void build_multipleRows_preservesCountAndOrder() {
            TableContent table = new TableBuilder()
                    .add(row("Первый"))
                    .add(row("Второй"))
                    .add(row("Третий"))
                    .build();

            assertEquals(3, table.getRows().size());
            assertEquals("Первый", textOf(table.getRows().get(0)));
            assertEquals("Второй", textOf(table.getRows().get(1)));
            assertEquals("Третий", textOf(table.getRows().get(2)));
        }

        @Test
        @DisplayName("Каждый build() создаёт независимый снимок состояния")
        void build_shouldCreateIndependentSnapshots() {
            TableBuilder builder = new TableBuilder()
                    .add(rowWithCells(2))
                    .column(30.0)
                    .column(70.0);

            TableContent first = builder.build();

            builder.add(rowWithCells(2));

            TableContent second = builder.build();

            assertEquals(1, first.getRows().size());
            assertEquals(2, second.getRows().size());
            assertEquals(2, first.getColumns().size());
            assertEquals(2, second.getColumns().size());
        }
    }

    // =====================================================================
    // 3. Настройки таблицы
    // =====================================================================

    @Nested
    @DisplayName("Настройки таблицы")
    class TableSettings {

        @Test
        @DisplayName("build() сохраняет полные настройки")
        void shouldBuildTableWithSettings() {
            TableContent table = new TableBuilder()
                    .width(100.0)
                    .alignment(TableAlignment.CENTER)
                    .borders(true)
                    .build();

            assertNotNull(table.getSettings());
            assertEquals(100.0, table.getSettings().getWidth());
            assertEquals(
                    TableAlignment.CENTER,
                    table.getSettings().getAlignment()
            );
            assertEquals(true, table.getSettings().getBorders());
        }

        @Test
        @DisplayName("build() сохраняет частичные настройки")
        void shouldBuildTableWithPartialSettings() {
            TableContent table = new TableBuilder()
                    .width(80.0)
                    .build();

            assertNotNull(table.getSettings());
            assertEquals(80.0, table.getSettings().getWidth());
            assertNull(table.getSettings().getAlignment());
            assertNull(table.getSettings().getBorders());
        }

        @Test
        @DisplayName("build() создаёт настройки со значениями по умолчанию")
        void shouldBuildTableWithoutSettings() {
            TableContent table = new TableBuilder().build();

            assertNotNull(table.getSettings());
            assertNull(table.getSettings().getWidth());
            assertNull(table.getSettings().getAlignment());
            assertNull(table.getSettings().getBorders());
        }
    }

    // =====================================================================
    // 4. Отступ таблицы
    // =====================================================================

    @Nested
    @DisplayName("Отступ таблицы")
    class Indent {

        @Test
        @DisplayName("build() сохраняет заданный отступ")
        void build_indent_preserved() {
            TableIndent indent = new TableIndent(BigInteger.valueOf(720));

            TableContent table = new TableBuilder()
                    .indent(indent)
                    .build();

            assertEquals(indent, table.getSettings().getIndent());
            assertEquals(
                    BigInteger.valueOf(720),
                    table.getSettings().getIndent().getValue()
            );
        }

        @Test
        @DisplayName("По умолчанию отступ не задан")
        void build_withoutIndent_nullByDefault() {
            TableContent table = new TableBuilder().build();

            assertNull(table.getSettings().getIndent());
        }

        @Test
        @DisplayName("indent(null) → NullPointerException")
        void indent_null_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new TableBuilder().indent(null),
                    "indent(null) should throw NullPointerException");
        }
    }

    @Nested
    @DisplayName("Интервал между ячейками")
    class CellSpacing {

        @Test
        @DisplayName("build() сохраняет заданный интервал")
        void build_cellSpacing_preserved() {
            TableCellSpacing cellSpacing = new TableCellSpacing(BigInteger.valueOf(100));

            TableContent table = new TableBuilder()
                    .cellSpacing(cellSpacing)
                    .build();

            assertEquals(cellSpacing, table.getSettings().getCellSpacing());
            assertEquals(
                    BigInteger.valueOf(100),
                    table.getSettings().getCellSpacing().getValue()
            );
        }

        @Test
        @DisplayName("По умолчанию интервал не задан")
        void build_withoutCellSpacing_nullByDefault() {
            TableContent table = new TableBuilder().build();

            assertNull(table.getSettings().getCellSpacing());
        }

        @Test
        @DisplayName("cellSpacing(null) → NullPointerException")
        void cellSpacing_null_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new TableBuilder().cellSpacing(null),
                    "cellSpacing(null) should throw NullPointerException");
        }
    }

    @Nested
    @DisplayName("Индивидуальные границы таблицы")
    class IndividualBorders {

        @Test
        @DisplayName("build() сохраняет заданные границы")
        void build_tableBorders_preserved() {
            TableBorders tableBorders = new TableBorders(
                    true, false, null, true, null, false);

            TableContent table = new TableBuilder()
                    .tableBorders(tableBorders)
                    .build();

            assertEquals(tableBorders, table.getSettings().getTableBorders());
            assertEquals(Boolean.TRUE, table.getSettings().getTableBorders().getTop());
            assertEquals(Boolean.FALSE, table.getSettings().getTableBorders().getBottom());
            assertNull(table.getSettings().getTableBorders().getLeft());
            assertEquals(Boolean.TRUE, table.getSettings().getTableBorders().getRight());
            assertNull(table.getSettings().getTableBorders().getInsideH());
            assertEquals(Boolean.FALSE, table.getSettings().getTableBorders().getInsideV());
        }

        @Test
        @DisplayName("По умолчанию индивидуальные границы не заданы")
        void build_withoutTableBorders_nullByDefault() {
            TableContent table = new TableBuilder().build();

            assertNull(table.getSettings().getTableBorders());
        }

        @Test
        @DisplayName("tableBorders(null) → NullPointerException")
        void tableBorders_null_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new TableBuilder().tableBorders(null),
                    "tableBorders(null) should throw NullPointerException");
        }

        @Test
        @DisplayName("Старый вызов borders(true) по-прежнему работает")
        void build_oldBordersStillWorks() {
            TableContent table = new TableBuilder()
                    .borders(true)
                    .build();

            assertEquals(true, table.getSettings().getBorders());
            assertNull(table.getSettings().getTableBorders());
        }
    }

    @Nested
    @DisplayName("Размер границ таблицы")
    class TableBorderSize {

        @Test
        @DisplayName("build() сохраняет заданный размер границ")
        void shouldPreserveBorderSize() {
            BorderSize borderSize = new BorderSize(
                    1.0, 2.0, 3.0, 4.0, 5.0, 6.0);

            TableContent table = new TableBuilder()
                    .borderSize(borderSize)
                    .build();

            assertEquals(borderSize, table.getSettings().getBorderSize());
            assertEquals(1.0, table.getSettings().getBorderSize().getTop());
            assertEquals(2.0, table.getSettings().getBorderSize().getBottom());
            assertEquals(3.0, table.getSettings().getBorderSize().getLeft());
            assertEquals(4.0, table.getSettings().getBorderSize().getRight());
            assertEquals(5.0, table.getSettings().getBorderSize().getInsideH());
            assertEquals(6.0, table.getSettings().getBorderSize().getInsideV());
        }

        @Test
        @DisplayName("По умолчанию размер границ не задан")
        void shouldUseNullBorderSizeByDefault() {
            TableContent table = new TableBuilder().build();

            assertNull(table.getSettings().getBorderSize());
        }

        @Test
        @DisplayName("borderSize(null) → NullPointerException")
        void shouldThrowWhenBorderSizeIsNull() {
            assertThrows(NullPointerException.class,
                    () -> new TableBuilder().borderSize(null),
                    "borderSize(null) should throw NullPointerException");
        }
    }

    @Nested
    @DisplayName("Цвет границ таблицы")
    class TableBorderColor {

        @Test
        @DisplayName("build() сохраняет заданный цвет границ")
        void shouldPreserveBorderColor() {
            BorderColor borderColor = new BorderColor(
                    "FF0000", "00FF00", "0000FF", "FFFF00", "FF00FF", "00FFFF");

            TableContent table = new TableBuilder()
                    .borderColor(borderColor)
                    .build();

            assertEquals("FF0000", table.getSettings().getBorderColor().getTop());
            assertEquals("00FF00", table.getSettings().getBorderColor().getBottom());
            assertEquals("0000FF", table.getSettings().getBorderColor().getLeft());
            assertEquals("FFFF00", table.getSettings().getBorderColor().getRight());
            assertEquals("FF00FF", table.getSettings().getBorderColor().getInsideH());
            assertEquals("00FFFF", table.getSettings().getBorderColor().getInsideV());
        }

        @Test
        @DisplayName("build() приводит цвета границ к uppercase")
        void shouldNormalizeBorderColorsToUpperCase() {
            BorderColor borderColor = new BorderColor(
                    "ff0000", "00ff00", "0000ff", "ffff00", "ff00ff", "00ffff");

            TableContent table = new TableBuilder()
                    .borderColor(borderColor)
                    .build();

            assertEquals("FF0000", table.getSettings().getBorderColor().getTop());
            assertEquals("00FF00", table.getSettings().getBorderColor().getBottom());
            assertEquals("0000FF", table.getSettings().getBorderColor().getLeft());
            assertEquals("FFFF00", table.getSettings().getBorderColor().getRight());
            assertEquals("FF00FF", table.getSettings().getBorderColor().getInsideH());
            assertEquals("00FFFF", table.getSettings().getBorderColor().getInsideV());
        }

        @Test
        @DisplayName("build() допускает null для отдельных сторон цвета границ")
        void shouldSupportNullBorderColors() {
            BorderColor borderColor = new BorderColor(
                    "FF0000", null, "0000FF", null, null, "00FFFF");

            TableContent table = new TableBuilder()
                    .borderColor(borderColor)
                    .build();

            assertEquals("FF0000", table.getSettings().getBorderColor().getTop());
            assertNull(table.getSettings().getBorderColor().getBottom());
            assertEquals("0000FF", table.getSettings().getBorderColor().getLeft());
            assertNull(table.getSettings().getBorderColor().getRight());
            assertNull(table.getSettings().getBorderColor().getInsideH());
            assertEquals("00FFFF", table.getSettings().getBorderColor().getInsideV());
        }

        @Test
        @DisplayName("По умолчанию цвет границ не задан")
        void shouldUseNullBorderColorByDefault() {
            TableContent table = new TableBuilder().build();

            assertNull(table.getSettings().getBorderColor());
        }

        @Test
        @DisplayName("borderColor(null) → NullPointerException")
        void shouldThrowWhenBorderColorIsNull() {
            assertThrows(NullPointerException.class,
                    () -> new TableBuilder().borderColor(null),
                    "borderColor(null) should throw NullPointerException");
        }
    }

    // =====================================================================
    // 5. Ширина таблицы
    // =====================================================================

    @Nested
    @DisplayName("Ширина таблицы")
    class WidthValidation {

        @Test
        @DisplayName("width(0) → IllegalArgumentException")
        void width_zero_throwsIAE() {
            assertThrows(IllegalArgumentException.class,
                    () -> new TableBuilder().width(0.0),
                    "width(0) should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("width(-10) → IllegalArgumentException")
        void width_negative_throwsIAE() {
            assertThrows(IllegalArgumentException.class,
                    () -> new TableBuilder().width(-10.0),
                    "width(-10) should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("width(101) → IllegalArgumentException")
        void width_greaterThan100_throwsIAE() {
            assertThrows(IllegalArgumentException.class,
                    () -> new TableBuilder().width(101.0),
                    "width(101) should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("width(100) → успешно")
        void width_100_succeeds() {
            TableContent table = new TableBuilder()
                    .width(100.0)
                    .build();

            assertEquals(100.0, table.getSettings().getWidth());
        }

        @Test
        @DisplayName("width(50) → успешно")
        void width_50_succeeds() {
            TableContent table = new TableBuilder()
                    .width(50.0)
                    .build();

            assertEquals(50.0, table.getSettings().getWidth());
        }
    }

    // =====================================================================
    // 5.1. Абсолютная ширина таблицы (см) и колонки (см)
    // =====================================================================

    @Nested
    @DisplayName("Абсолютная ширина таблицы (см)")
    class WidthCm {

        @Test
        @DisplayName("widthCm(12.5) сохраняется в модели")
        void widthCm_preserved() {
            TableContent table = new TableBuilder()
                    .widthCm(12.5)
                    .build();

            assertEquals(12.5, table.getSettings().getWidthCm());
            assertNull(table.getSettings().getWidth());
        }

        @Test
        @DisplayName("widthCm(0) → IllegalArgumentException")
        void widthCm_zero_throwsIAE() {
            assertThrows(IllegalArgumentException.class,
                    () -> new TableBuilder().widthCm(0.0),
                    "widthCm(0) should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("widthCm(-10) → IllegalArgumentException")
        void widthCm_negative_throwsIAE() {
            assertThrows(IllegalArgumentException.class,
                    () -> new TableBuilder().widthCm(-10.0),
                    "widthCm(-10) should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("width() + widthCm() → IllegalStateException в build()")
        void widthAndWidthCm_together_throwsISE() {
            assertThrows(IllegalStateException.class,
                    () -> new TableBuilder()
                            .width(100.0)
                            .widthCm(12.0)
                            .build(),
                    "width (percent) and widthCm (absolute) are mutually exclusive");
        }

        @Test
        @DisplayName("По умолчанию widthCm не задан")
        void widthCm_nullByDefault() {
            TableContent table = new TableBuilder().build();

            assertNull(table.getSettings().getWidthCm());
        }
    }

    @Nested
    @DisplayName("Ширины колонок в см")
    class ColumnsCm {

        @Test
        @DisplayName("columnsCm(10, 2.5, 7.5) → колонки 25% и 75%")
        void columnsCm_convertsToPercentages() {
            TableContent table = new TableBuilder()
                    .columnsCm(10.0, 2.5, 7.5)
                    .build();

            assertEquals(2, table.getColumns().size());
            assertEquals(25.0, table.getColumns().get(0).getWidth(), 1e-9);
            assertEquals(75.0, table.getColumns().get(1).getWidth(), 1e-9);
        }

        @Test
        @DisplayName("columnsCm с шириной таблицы в см — обе настройки сосуществуют")
        void columnsCm_withWidthCm_succeeds() {
            TableContent table = new TableBuilder()
                    .widthCm(10.0)
                    .columnsCm(10.0, 4.0, 6.0)
                    .build();

            assertEquals(10.0, table.getSettings().getWidthCm());
            assertEquals(40.0, table.getColumns().get(0).getWidth(), 1e-9);
            assertEquals(60.0, table.getColumns().get(1).getWidth(), 1e-9);
        }

        @Test
        @DisplayName("Сумма ширин не равна общей → IllegalArgumentException")
        void columnsCm_sumMismatch_throwsIAE() {
            assertThrows(IllegalArgumentException.class,
                    () -> new TableBuilder().columnsCm(10.0, 2.0, 3.0),
                    "Sum of column widths must equal the total table width");
        }

        @Test
        @DisplayName("Нулевая или отрицательная ширина колонки → IllegalArgumentException")
        void columnsCm_nonPositiveColumn_throwsIAE() {
            assertThrows(IllegalArgumentException.class,
                    () -> new TableBuilder().columnsCm(10.0, 0.0, 10.0),
                    "Column width must be greater than 0");
            assertThrows(IllegalArgumentException.class,
                    () -> new TableBuilder().columnsCm(10.0, -1.0, 11.0),
                    "Column width must be greater than 0");
        }

        @Test
        @DisplayName("totalWidthCm <= 0 → IllegalArgumentException")
        void columnsCm_nonPositiveTotal_throwsIAE() {
            assertThrows(IllegalArgumentException.class,
                    () -> new TableBuilder().columnsCm(0.0, 10.0),
                    "Total table width must be greater than 0");
        }

        @Test
        @DisplayName("columnsCm + строка с двумя ячейками — build() успешен")
        void columnsCm_withMatchingRow_succeeds() {
            TableContent table = new TableBuilder()
                    .add(rowWithCells(2))
                    .columnsCm(16.0, 4.0, 12.0)
                    .build();

            assertEquals(2, table.getColumns().size());
            assertEquals(2, table.getRows().get(0).getCells().size());
        }
    }

    // =====================================================================
    // 5. Столбцы
    // =====================================================================

    @Nested
    @DisplayName("Столбцы")
    class Columns {

        @Test
        @DisplayName("Две ширины сохраняются в правильном порядке")
        void build_twoColumns_preservesOrder() {
            TableContent table = new TableBuilder()
                    .column(30.0)
                    .column(70.0)
                    .build();

            assertEquals(2, table.getColumns().size());
            assertEquals(30.0, table.getColumns().get(0).getWidth());
            assertEquals(70.0, table.getColumns().get(1).getWidth());
        }

        @Test
        @DisplayName("Ширина 0 → IllegalArgumentException")
        void column_zeroWidth_throwsIAE() {
            assertThrows(IllegalArgumentException.class,
                    () -> new TableBuilder().column(0.0),
                    "column(0) should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("Ширина больше 100 → IllegalArgumentException")
        void column_widthGreaterThan100_throwsIAE() {
            assertThrows(IllegalArgumentException.class,
                    () -> new TableBuilder().column(101.0),
                    "column(101) should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("Без вызова column() список столбцов пустой")
        void build_withoutColumns_returnsEmptyColumns() {
            TableContent table = new TableBuilder().build();

            assertNotNull(table.getColumns());
            assertTrue(table.getColumns().isEmpty());
        }

        @Test
        @DisplayName("Сумма ширин не равна 100% → IllegalStateException")
        void build_columnsNotSummingTo100_throwsISE() {
            assertThrows(IllegalStateException.class,
                    () -> new TableBuilder()
                            .column(25.0)
                            .column(50.0)
                            .build(),
                    "build() with columns not summing to 100% should throw IllegalStateException");
        }

        @Test
        @DisplayName("Две настройки столбцов и две ячейки — успешно")
        void build_twoColumnsAndTwoCells_succeeds() {
            TableContent table = new TableBuilder()
                    .add(rowWithCells(2))
                    .column(30.0)
                    .column(70.0)
                    .build();

            assertEquals(2, table.getColumns().size());
            assertEquals(2, table.getRows().get(0).getCells().size());
        }

        @Test
        @DisplayName("Три столбца и две ячейки со span 2 и 1 — успешно")
        void build_threeColumnsAndSpans2And1_succeeds() {
            TableRowContent row = new TableRowBuilder()
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder()
                                    .text("Cell 0")
                                    .build())
                            .columnSpan(2)
                            .build())
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder()
                                    .text("Cell 1")
                                    .build())
                            .columnSpan(1)
                            .build())
                    .build();

            TableContent table = new TableBuilder()
                    .add(row)
                    .column(40.0)
                    .column(30.0)
                    .column(30.0)
                    .build();

            assertEquals(3, table.getColumns().size());
            assertEquals(2, table.getRows().get(0).getCells().size());
        }

        @Test
        @DisplayName("Сумма span превышает количество столбцов — IllegalStateException")
        void build_columnSpansExceedColumnCount_throwsException() {
            TableRowContent row = new TableRowBuilder()
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder()
                                    .text("Cell 0")
                                    .build())
                            .columnSpan(2)
                            .build())
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder()
                                    .text("Cell 1")
                                    .build())
                            .columnSpan(2)
                            .build())
                    .build();

            assertThrows(IllegalStateException.class,
                    () -> new TableBuilder()
                            .add(row)
                            .column(40.0)
                            .column(30.0)
                            .column(30.0)
                            .build(),
                    "Сумма columnSpan должна совпадать с количеством столбцов");
        }

        @Test
        @DisplayName("Две настройки столбцов и одна ячейка — IllegalStateException")
        void build_twoColumnsAndOneCell_throwsISE() {
            assertThrows(IllegalStateException.class,
                    () -> new TableBuilder()
                            .add(rowWithCells(1))
                            .column(30.0)
                            .column(70.0)
                            .build(),
                    "Количество ячеек должно совпадать с количеством столбцов");
        }

        @Test
        @DisplayName("Две настройки столбцов и три ячейки — IllegalStateException")
        void build_twoColumnsAndThreeCells_throwsISE() {
            assertThrows(IllegalStateException.class,
                    () -> new TableBuilder()
                            .add(rowWithCells(3))
                            .column(30.0)
                            .column(70.0)
                            .build(),
                    "Количество ячеек должно совпадать с количеством столбцов");
        }

        @Test
        @DisplayName("Без настроек столбцов строки с произвольным количеством ячеек допустимы")
        void build_withoutColumns_allowsArbitraryCellCounts() {
            TableContent table = new TableBuilder()
                    .add(rowWithCells(1))
                    .add(rowWithCells(3))
                    .build();

            assertEquals(2, table.getRows().size());
            assertEquals(1, table.getRows().get(0).getCells().size());
            assertEquals(3, table.getRows().get(1).getCells().size());
        }

        @Test
        @DisplayName("Цепочка RESTART → CONTINUE → CONTINUE — успешно")
        void build_verticalMergeRestartContinueContinue_succeeds() {
            TableRowContent row1 = new TableRowBuilder()
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder().text("Cell 0").build())
                            .verticalMerge(CellVerticalMerge.RESTART)
                            .build())
                    .build();

            TableRowContent row2 = new TableRowBuilder()
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder().text("Cell 1").build())
                            .verticalMerge(CellVerticalMerge.CONTINUE)
                            .build())
                    .build();

            TableRowContent row3 = new TableRowBuilder()
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder().text("Cell 2").build())
                            .verticalMerge(CellVerticalMerge.CONTINUE)
                            .build())
                    .build();

            TableContent table = new TableBuilder()
                    .add(row1)
                    .add(row2)
                    .add(row3)
                    .column(100.0)
                    .build();

            assertEquals(3, table.getRows().size());
        }

        @Test
        @DisplayName("CONTINUE в первой строке без RESTART — IllegalStateException")
        void build_verticalMergeContinueWithoutRestart_throwsException() {
            TableRowContent row1 = new TableRowBuilder()
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder().text("Cell 0").build())
                            .verticalMerge(CellVerticalMerge.CONTINUE)
                            .build())
                    .build();

            assertThrows(IllegalStateException.class,
                    () -> new TableBuilder()
                            .add(row1)
                            .column(100.0)
                            .build(),
                    "CONTINUE без предшествующего RESTART должно бросать IllegalStateException");
        }

        @Test
        @DisplayName("CONTINUE в другой логической колонке, чем RESTART — IllegalStateException")
        void build_verticalMergeContinueInDifferentColumn_throwsException() {
            TableRowContent row1 = new TableRowBuilder()
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder().text("Cell 0").build())
                            .verticalMerge(CellVerticalMerge.RESTART)
                            .build())
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder().text("Cell 1").build())
                            .build())
                    .build();

            TableRowContent row2 = new TableRowBuilder()
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder().text("Cell 2").build())
                            .build())
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder().text("Cell 3").build())
                            .verticalMerge(CellVerticalMerge.CONTINUE)
                            .build())
                    .build();

            assertThrows(IllegalStateException.class,
                    () -> new TableBuilder()
                            .add(row1)
                            .add(row2)
                            .build(),
                    "CONTINUE в другой логической колонке, чем RESTART, должно бросать IllegalStateException");
        }

        @Test
        @DisplayName("CONTINUE с другим columnSpan, чем RESTART — IllegalStateException")
        void build_verticalMergeContinueWithDifferentColumnSpan_throwsException() {
            TableRowContent row1 = new TableRowBuilder()
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder().text("Cell 0").build())
                            .columnSpan(2)
                            .verticalMerge(CellVerticalMerge.RESTART)
                            .build())
                    .build();

            TableRowContent row2 = new TableRowBuilder()
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder().text("Cell 1").build())
                            .columnSpan(1)
                            .verticalMerge(CellVerticalMerge.CONTINUE)
                            .build())
                    .build();

            assertThrows(IllegalStateException.class,
                    () -> new TableBuilder()
                            .add(row1)
                            .add(row2)
                            .build(),
                    "CONTINUE с другим columnSpan, чем RESTART, должно бросать IllegalStateException");
        }

        @Test
        @DisplayName("CONTINUE после строки без продолжения — IllegalStateException")
        void build_verticalMergeChainInterrupted_throwsException() {
            TableRowContent row1 = new TableRowBuilder()
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder().text("Cell 0").build())
                            .verticalMerge(CellVerticalMerge.RESTART)
                            .build())
                    .build();

            TableRowContent row2 = new TableRowBuilder()
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder().text("Cell 1").build())
                            .build())
                    .build();

            TableRowContent row3 = new TableRowBuilder()
                    .add(new TableCellBuilder()
                            .add(new ParagraphBuilder().text("Cell 2").build())
                            .verticalMerge(CellVerticalMerge.CONTINUE)
                            .build())
                    .build();

            assertThrows(IllegalStateException.class,
                    () -> new TableBuilder()
                            .add(row1)
                            .add(row2)
                            .add(row3)
                            .build(),
                    "CONTINUE после строки без продолжения должно бросать IllegalStateException");
        }
    }

    // =====================================================================
    // 6. Некорректные аргументы
    // =====================================================================

    @Nested
    @DisplayName("Некорректные аргументы")
    class InvalidArguments {

        @Test
        @DisplayName("add(null) → NullPointerException")
        void addNull_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new TableBuilder().add(null),
                    "add(null) should throw NullPointerException");
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private TableRowContent row(String text) {
        return new TableRowBuilder()
                .add(new TableCellBuilder()
                        .add(new ParagraphBuilder()
                                .text(text)
                                .build())
                        .build())
                .build();
    }

    @Test
    @DisplayName("verticalPositionPt сохраняет позиционирование")
    void shouldKeepVerticalPosition() {
        TableContent content = new TableBuilder()
                .add(rowWithCells(1))
                .verticalPositionPt(660, RelativeVerticalPosition.PAGE)
                .build();

        assertNotNull(content.getSettings().getPosition());
        assertEquals(660.0,
                content.getSettings().getPosition().getVerticalPositionPt());
        assertEquals(RelativeVerticalPosition.PAGE,
                content.getSettings().getPosition().getRelativeVerticalPosition());
    }

    @Test
    @DisplayName("NaN в verticalPositionPt — IllegalArgumentException")
    void shouldRejectNaNVerticalPosition() {
        assertThrows(IllegalArgumentException.class,
                () -> new TableBuilder()
                        .verticalPositionPt(Double.NaN,
                                RelativeVerticalPosition.PAGE));
    }

    @Test
    @DisplayName("Позиция не задана — getPosition() == null")
    void shouldHaveNullPositionByDefault() {
        TableContent content = new TableBuilder()
                .add(rowWithCells(1))
                .build();

        assertNull(content.getSettings().getPosition());
    }

    private TableRowContent rowWithCells(int count) {
        TableRowBuilder builder = new TableRowBuilder();
        for (int i = 0; i < count; i++) {
            builder.add(new TableCellBuilder()
                    .add(new ParagraphBuilder()
                            .text("Cell " + i)
                            .build())
                    .build());
        }
        return builder.build();
    }

    private String textOf(TableRowContent row) {
        return ((ParagraphContent) row.getCells().get(0).getContent().get(0))
                .getRuns().get(0).getText();
    }
}
