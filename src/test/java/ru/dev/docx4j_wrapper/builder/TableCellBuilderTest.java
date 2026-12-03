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

import ru.dev.docx4j_wrapper.content.ContentBlock;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.settings.CellMargins;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalMerge;

@DisplayName("TableCellBuilder")
class TableCellBuilderTest {

    // =====================================================================
    // 1. Пустой билдер
    // =====================================================================

    @Nested
    @DisplayName("Пустой билдер")
    class EmptyBuilder {

        @Test
        @DisplayName("build() возвращает ячейку с пустым списком")
        void build_emptyBuilder_returnsEmptyCell() {
            TableCellContent cell = new TableCellBuilder().build();

            assertNotNull(cell);
            assertNotNull(cell.getContent());
            assertTrue(cell.getContent().isEmpty());
        }
    }

    // =====================================================================
    // 2. Добавление блоков
    // =====================================================================

    @Nested
    @DisplayName("Добавление блоков")
    class AddingBlocks {

        @Test
        @DisplayName("Добавление одного блока сохраняет его")
        void build_singleBlock_preserved() {
            TableCellContent cell = new TableCellBuilder()
                    .add(paragraph("Первый"))
                    .build();

            assertEquals(1, cell.getContent().size());
            assertEquals("Первый", textOf(cell.getContent().get(0)));
        }

        @Test
        @DisplayName("Добавление нескольких блоков сохраняет количество и порядок")
        void build_multipleBlocks_preservesCountAndOrder() {
            TableCellContent cell = new TableCellBuilder()
                    .add(paragraph("Первый"))
                    .add(paragraph("Второй"))
                    .add(paragraph("Третий"))
                    .build();

            assertEquals(3, cell.getContent().size());
            assertEquals("Первый", textOf(cell.getContent().get(0)));
            assertEquals("Второй", textOf(cell.getContent().get(1)));
            assertEquals("Третий", textOf(cell.getContent().get(2)));
        }
    }

    // =====================================================================
    // 3. Вертикальное объединение
    // =====================================================================

    @Nested
    @DisplayName("Вертикальное объединение")
    class VerticalMerge {

        @Test
        @DisplayName("verticalMerge(RESTART) сохраняется в модели")
        void build_verticalMergeRestart_preserved() {
            TableCellContent cell = new TableCellBuilder()
                    .add(paragraph("Первый"))
                    .verticalMerge(CellVerticalMerge.RESTART)
                    .build();

            assertEquals(CellVerticalMerge.RESTART, cell.getVerticalMerge());
        }
    }

    // =====================================================================
    // 4. Отступы ячейки
    // =====================================================================

    @Nested
    @DisplayName("Отступы ячейки")
    class Margins {

        @Test
        @DisplayName("margins(...) сохраняется в модели")
        void build_margins_preserved() {
            CellMargins margins = new CellMargins(
                    BigInteger.valueOf(100),
                    BigInteger.valueOf(200),
                    BigInteger.valueOf(300),
                    BigInteger.valueOf(400));

            TableCellContent cell = new TableCellBuilder()
                    .add(paragraph("Первый"))
                    .margins(margins)
                    .build();

            assertEquals(margins, cell.getMargins());
            assertEquals(BigInteger.valueOf(100), cell.getMargins().getTop());
            assertEquals(BigInteger.valueOf(200), cell.getMargins().getRight());
            assertEquals(BigInteger.valueOf(300), cell.getMargins().getBottom());
            assertEquals(BigInteger.valueOf(400), cell.getMargins().getLeft());
        }

        @Test
        @DisplayName("Отступы не заданы по умолчанию")
        void build_withoutMargins_nullByDefault() {
            TableCellContent cell = new TableCellBuilder()
                    .add(paragraph("Первый"))
                    .build();

            assertNull(cell.getMargins());
        }

        @Test
        @DisplayName("margins(null) → NullPointerException")
        void marginsNull_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new TableCellBuilder().margins(null),
                    "margins(null) should throw NullPointerException");
        }
    }

    // =====================================================================
    // 5. Цвет фона ячейки
    // =====================================================================

    @Nested
    @DisplayName("Цвет фона ячейки")
    class BackgroundColor {

        @Test
        @DisplayName("Цвет сохраняется в модели")
        void shouldPreserveBackgroundColor() {
            TableCellContent cell = new TableCellBuilder()
                    .add(paragraph("Первый"))
                    .backgroundColor("FF00AA")
                    .build();

            assertEquals("FF00AA", cell.getBackgroundColor());
        }

        @Test
        @DisplayName("Цвет приводится к верхнему регистру")
        void shouldNormalizeBackgroundColorToUpperCase() {
            TableCellContent cell = new TableCellBuilder()
                    .add(paragraph("Первый"))
                    .backgroundColor("ff00aa")
                    .build();

            assertEquals("FF00AA", cell.getBackgroundColor());
        }

        @Test
        @DisplayName("Цвет не задан по умолчанию")
        void shouldUseNullBackgroundColorByDefault() {
            TableCellContent cell = new TableCellBuilder()
                    .add(paragraph("Первый"))
                    .build();

            assertNull(cell.getBackgroundColor());
        }

        @Test
        @DisplayName("backgroundColor(null) → NullPointerException")
        void shouldThrowWhenBackgroundColorIsNull() {
            assertThrows(NullPointerException.class,
                    () -> new TableCellBuilder().backgroundColor(null),
                    "backgroundColor(null) should throw NullPointerException");
        }

        @Test
        @DisplayName("Некорректный HEX → IllegalArgumentException")
        void shouldThrowWhenBackgroundColorIsInvalid() {
            assertThrows(IllegalArgumentException.class,
                    () -> new TableCellBuilder().backgroundColor("GGGGGG"),
                    "invalid hex should throw IllegalArgumentException");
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
                    () -> new TableCellBuilder().add(null),
                    "add(null) should throw NullPointerException");
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private ParagraphContent paragraph(String text) {
        return new ParagraphBuilder()
                .text(text)
                .build();
    }

    private String textOf(ContentBlock block) {
        return ((ParagraphContent) block).getRuns().get(0).getText();
    }
}
