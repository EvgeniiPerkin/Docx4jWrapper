package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;

import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.settings.ParagraphStyle;
import ru.dev.docx4j_wrapper.settings.enums.StyleType;

@DisplayName("DocumentBuilder — реестр стилей")
class DocumentStyleRegistryTest {

    private DocumentBuilder builder;

    @BeforeEach
    void setUp() throws Exception {
        WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage();
        builder = new DocumentBuilder(new DocumentContext(pkg));
    }

    private ParagraphStyle style(String id, String basedOn) {
        return ParagraphStyleBuilder.create()
                .id(id)
                .name(id)
                .basedOn(basedOn)
                .build();
    }

    @Nested
    @DisplayName("addStyle — регистрация")
    class Registration {

        @Test
        @DisplayName("Порядок регистрации сохраняется")
        void order_preserved() {
            builder.addStyle(style("A", null))
                   .addStyle(style("B", null))
                   .addStyle(style("C", null));

            List<ParagraphStyle> styles = builder.getStyles();

            assertEquals(3, styles.size());
            assertEquals("A", styles.get(0).getId());
            assertEquals("B", styles.get(1).getId());
            assertEquals("C", styles.get(2).getId());
        }

        @Test
        @DisplayName("addStyle возвращает тот же билдер")
        void addStyle_returnsSelf() {
            ParagraphStyle style = style("A", null);
            DocumentBuilder returned = builder.addStyle(style);

            assertEquals(builder, returned);
        }

        @Test
        @DisplayName("null стиль — NullPointerException")
        void nullStyle_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> builder.addStyle(null));
        }

        @Test
        @DisplayName("Дублирующийся id — IllegalArgumentException")
        void duplicateId_throws() {
            builder.addStyle(style("A", null));

            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> builder.addStyle(style("A", "B")));

            assertEquals("Style with id 'A' already exists", ex.getMessage());
        }
    }

    @Nested
    @DisplayName("validateStyles — проверка basedOn")
    class Validation {

        @Test
        @DisplayName("Отсутствующий basedOn — IllegalStateException")
        void missingBasedOn_throws() {
            builder.addStyle(style("A", "Missing"));

            IllegalStateException ex = assertThrows(
                    IllegalStateException.class, builder::validateStyles);

            assertEquals(
                    "Style id 'A' references unregistered basedOn style 'Missing'",
                    ex.getMessage());
        }

        @Test
        @DisplayName("Самоссылка — IllegalStateException")
        void selfReference_throws() {
            builder.addStyle(style("A", "A"));

            IllegalStateException ex = assertThrows(
                    IllegalStateException.class, builder::validateStyles);

            assertEquals(
                    "Circular style inheritance detected at style id 'A'",
                    ex.getMessage());
        }

        @Test
        @DisplayName("Цикл из двух стилей — IllegalStateException")
        void cycleOfTwo_throws() {
            builder.addStyle(style("A", "B"))
                   .addStyle(style("B", "A"));

            assertThrows(IllegalStateException.class, builder::validateStyles);
        }

        @Test
        @DisplayName("Цикл из трёх стилей — IllegalStateException")
        void cycleOfThree_throws() {
            builder.addStyle(style("A", "C"))
                   .addStyle(style("B", "A"))
                   .addStyle(style("C", "B"));

            assertThrows(IllegalStateException.class, builder::validateStyles);
        }

        @Test
        @DisplayName("Корректная цепочка наследования — без ошибок")
        void validChain_noException() {
            builder.addStyle(style("Normal", null))
                   .addStyle(style("Heading1", "Normal"))
                   .addStyle(style("Heading2", "Heading1"))
                   .addStyle(style("Body", null));

            assertDoesNotThrow(builder::validateStyles);
        }

        @Test
        @DisplayName("Незарегистрированные basedOn проверяются независимо от порядка")
        void orderIndependent_validation() {
            builder.addStyle(style("A", "B"))
                   .addStyle(style("B", "C"))
                   .addStyle(style("C", null));

            assertDoesNotThrow(builder::validateStyles);
        }

        @Test
        @DisplayName("ParagraphStyle в v1 всегда PARAGRAPH — ветка типа недостижима")
        void styleType_alwaysParagraph_inV1() {
            // ParagraphStyle — final и getStyleType() возвращает PARAGRAPH;
            // проверка типа в validateStyles — защитная, на будущее (TABLE/CHARACTER).
            builder.addStyle(style("A", null))
                   .addStyle(style("B", "A"));

            assertEquals(StyleType.PARAGRAPH, builder.getStyles().get(0).getStyleType());
            assertDoesNotThrow(builder::validateStyles);
        }
    }
}