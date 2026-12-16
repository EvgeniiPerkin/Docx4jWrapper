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
import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;
import ru.dev.docx4j_wrapper.settings.RowHeight;
import ru.dev.docx4j_wrapper.settings.enums.RowHeightRule;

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
    // 3. Высота строки
    // =====================================================================

    @Nested
    @DisplayName("Высота строки")
    class Height {

        @Test
        @DisplayName("height(...) сохраняется в модели")
        void build_height_preserved() {
            RowHeight height = new RowHeight(
                    BigInteger.valueOf(500),
                    RowHeightRule.EXACT);

            TableRowContent row = new TableRowBuilder()
                    .add(cell("Первый"))
                    .height(height)
                    .build();

            assertEquals(height, row.getHeight());
            assertEquals(BigInteger.valueOf(500), row.getHeight().getValue());
            assertEquals(RowHeightRule.EXACT, row.getHeight().getRule());
        }

        @Test
        @DisplayName("Высота не задана по умолчанию")
        void build_withoutHeight_nullByDefault() {
            TableRowContent row = new TableRowBuilder()
                    .add(cell("Первый"))
                    .build();

            assertNull(row.getHeight());
        }

        @Test
        @DisplayName("height(null) → NullPointerException")
        void heightNull_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new TableRowBuilder().height(null),
                    "height(null) should throw NullPointerException");
        }

        @Test
        @DisplayName("heightCm(1.0, EXACT) → 567 twips")
        void heightCm_oneCm_convertsTo567Twips() {
            TableRowContent row = new TableRowBuilder()
                    .add(cell("Первый"))
                    .heightCm(1.0, RowHeightRule.EXACT)
                    .build();

            assertNotNull(row.getHeight());
            assertEquals(BigInteger.valueOf(567), row.getHeight().getValue());
            assertEquals(RowHeightRule.EXACT, row.getHeight().getRule());
        }

        @Test
        @DisplayName("heightCm(2.54, AT_LEAST) → 1440 twips (1 дюйм)")
        void heightCm_oneInch_convertsTo1440Twips() {
            TableRowContent row = new TableRowBuilder()
                    .heightCm(2.54, RowHeightRule.AT_LEAST)
                    .build();

            assertEquals(BigInteger.valueOf(1440), row.getHeight().getValue());
            assertEquals(RowHeightRule.AT_LEAST, row.getHeight().getRule());
        }

        @Test
        @DisplayName("heightCm(0) → IllegalArgumentException")
        void heightCm_zero_throwsIAE() {
            assertThrows(IllegalArgumentException.class,
                    () -> new TableRowBuilder().heightCm(0.0, RowHeightRule.EXACT),
                    "heightCm(0) should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("heightCm(-1) → IllegalArgumentException")
        void heightCm_negative_throwsIAE() {
            assertThrows(IllegalArgumentException.class,
                    () -> new TableRowBuilder().heightCm(-1.0, RowHeightRule.EXACT),
                    "heightCm(-1) should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("heightCm с null-правилом → NullPointerException")
        void heightCm_nullRule_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new TableRowBuilder().heightCm(1.0, null),
                    "heightCm(1.0, null) should throw NullPointerException");
        }
    }

    // =====================================================================
    // 3.5. Повтор заголовка
    // =====================================================================

    @Nested
    @DisplayName("Повтор заголовка")
    class RepeatHeader {

        @Test
        @DisplayName("repeatHeader(true) сохраняется в модели")
        void build_repeatHeaderTrue_preserved() {
            TableRowContent row = new TableRowBuilder()
                    .add(cell("Первый"))
                    .repeatHeader(true)
                    .build();

            assertEquals(Boolean.TRUE, row.getRepeatHeader());
        }

        @Test
        @DisplayName("repeatHeader(false) сохраняется в модели")
        void build_repeatHeaderFalse_preserved() {
            TableRowContent row = new TableRowBuilder()
                    .add(cell("Первый"))
                    .repeatHeader(false)
                    .build();

            assertEquals(Boolean.FALSE, row.getRepeatHeader());
        }

        @Test
        @DisplayName("repeatHeader не задан по умолчанию")
        void build_withoutRepeatHeader_nullByDefault() {
            TableRowContent row = new TableRowBuilder()
                    .add(cell("Первый"))
                    .build();

            assertNull(row.getRepeatHeader());
        }
    }

    // =====================================================================
    // 3.6. Запрет разрыва строки
    // =====================================================================

    @Nested
    @DisplayName("Запрет разрыва строки")
    class CantSplit {

        @Test
        @DisplayName("cantSplit(true) сохраняется в модели")
        void build_cantSplitTrue_preserved() {
            TableRowContent row = new TableRowBuilder()
                    .add(cell("Первый"))
                    .cantSplit(true)
                    .build();

            assertEquals(Boolean.TRUE, row.getCantSplit());
        }

        @Test
        @DisplayName("cantSplit(false) сохраняется в модели")
        void build_cantSplitFalse_preserved() {
            TableRowContent row = new TableRowBuilder()
                    .add(cell("Первый"))
                    .cantSplit(false)
                    .build();

            assertEquals(Boolean.FALSE, row.getCantSplit());
        }

        @Test
        @DisplayName("cantSplit не задан по умолчанию")
        void build_withoutCantSplit_nullByDefault() {
            TableRowContent row = new TableRowBuilder()
                    .add(cell("Первый"))
                    .build();

            assertNull(row.getCantSplit());
        }
    }

    // =====================================================================
    // 4. Некорректные аргументы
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
