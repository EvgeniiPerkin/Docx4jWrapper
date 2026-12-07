package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.ContentBlock;
import ru.dev.docx4j_wrapper.content.HeaderContent;

@DisplayName("HeaderBuilder")
class HeaderBuilderTest {

    // =====================================================================
    // 1. Пустой билдер
    // =====================================================================

    @Nested
    @DisplayName("Пустой билдер")
    class EmptyBuilder {

        @Test
        @DisplayName("build() возвращает HeaderContent без блоков")
        void build_emptyBuilder_returnsEmptyContent() {
            HeaderContent content = new HeaderBuilder().build();

            assertNotNull(content);
            assertNotNull(content.getBlocks());
            assertTrue(content.getBlocks().isEmpty());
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
            ContentBlock block = paragraph("Первый");

            HeaderContent content = new HeaderBuilder()
                    .add(block)
                    .build();

            assertEquals(1, content.getBlocks().size());
            assertSame(block, content.getBlocks().get(0));
        }

        @Test
        @DisplayName("Добавление нескольких блоков сохраняет количество и порядок")
        void build_multipleBlocks_preservesCountAndOrder() {
            ContentBlock first = paragraph("Первый");
            ContentBlock second = paragraph("Второй");
            ContentBlock third = paragraph("Третий");

            HeaderContent content = new HeaderBuilder()
                    .add(first)
                    .add(second)
                    .add(third)
                    .build();

            List<ContentBlock> blocks = content.getBlocks();
            assertEquals(3, blocks.size());
            assertSame(first, blocks.get(0));
            assertSame(second, blocks.get(1));
            assertSame(third, blocks.get(2));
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
                    () -> new HeaderBuilder().add(null),
                    "add(null) should throw NullPointerException");
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private ContentBlock paragraph(String text) {
        return new ParagraphBuilder().text(text).build();
    }
}
