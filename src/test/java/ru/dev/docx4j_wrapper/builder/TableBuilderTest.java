package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;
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
    // 4. Столбцы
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
    }

    // =====================================================================
    // 5. Некорректные аргументы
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

    private String textOf(TableRowContent row) {
        return ((ParagraphContent) row.getCells().get(0).getContent().get(0))
                .getRuns().get(0).getText();
    }
}
