package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;

@DisplayName("TableRowBuilder")
class TableRowBuilderTest {

    // =====================================================================
    // 1. Пустой билдер
    // =====================================================================

    @Nested
    @DisplayName("Пустой билдер")
    class EmptyBuilder {

        @Test
        @DisplayName("build() возвращает строку без ячеек")
        void build_emptyBuilder_returnsEmptyRow() {
            TableRowContent row = new TableRowBuilder().build();

            assertNotNull(row);
            assertNotNull(row.getCells());
            assertTrue(row.getCells().isEmpty());
        }
    }

    // =====================================================================
    // 2. Добавление ячеек
    // =====================================================================

    @Nested
    @DisplayName("Добавление ячеек")
    class AddingCells {

        @Test
        @DisplayName("Добавление одной ячейки сохраняет её")
        void build_singleCell_preserved() {
            TableRowContent row = new TableRowBuilder()
                    .add(cell("Первый"))
                    .build();

            assertEquals(1, row.getCells().size());
            assertEquals("Первый", textOf(row.getCells().get(0)));
        }

        @Test
        @DisplayName("Добавление нескольких ячеек сохраняет количество и порядок")
        void build_multipleCells_preservesCountAndOrder() {
            TableRowContent row = new TableRowBuilder()
                    .add(cell("Первый"))
                    .add(cell("Второй"))
                    .add(cell("Третий"))
                    .build();

            assertEquals(3, row.getCells().size());
            assertEquals("Первый", textOf(row.getCells().get(0)));
            assertEquals("Второй", textOf(row.getCells().get(1)));
            assertEquals("Третий", textOf(row.getCells().get(2)));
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
                    () -> new TableRowBuilder().add(null),
                    "add(null) should throw NullPointerException");
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private TableCellContent cell(String text) {
        return new TableCellBuilder()
                .add(new ParagraphBuilder().text(text).build())
                .build();
    }

    private String textOf(TableCellContent cell) {
        return ((ParagraphContent) cell.getContent().get(0))
                .getRuns().get(0).getText();
    }
}
