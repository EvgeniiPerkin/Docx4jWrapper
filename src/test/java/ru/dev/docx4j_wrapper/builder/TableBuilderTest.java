package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;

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
    // 3. Некорректные аргументы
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
