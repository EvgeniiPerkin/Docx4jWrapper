package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.ParagraphStyle;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;

@DisplayName("ParagraphStyleBuilder")
class ParagraphStyleBuilderTest {

    @Nested
    @DisplayName("Обязательные поля")
    class RequiredFields {

        @Test
        @DisplayName("Отсутствует id — IllegalStateException")
        void missingId_throws() {
            IllegalStateException ex = assertThrows(
                    IllegalStateException.class,
                    () -> ParagraphStyleBuilder.create()
                            .name("Имя")
                            .build());

            assertEquals("Style id must be set before build()", ex.getMessage());
        }

        @Test
        @DisplayName("Пустой id — IllegalStateException")
        void emptyId_throws() {
            assertThrows(IllegalStateException.class,
                    () -> ParagraphStyleBuilder.create()
                            .id("  ")
                            .name("Имя")
                            .build());
        }

        @Test
        @DisplayName("Отсутствует name — IllegalStateException")
        void missingName_throws() {
            IllegalStateException ex = assertThrows(
                    IllegalStateException.class,
                    () -> ParagraphStyleBuilder.create()
                            .id("Heading1")
                            .build());

            assertEquals("Style name must be set before build()", ex.getMessage());
        }

        @Test
        @DisplayName("Пустое name — IllegalStateException")
        void emptyName_throws() {
            assertThrows(IllegalStateException.class,
                    () -> ParagraphStyleBuilder.create()
                            .id("Heading1")
                            .name("")
                            .build());
        }
    }

    @Nested
    @DisplayName("Значения по умолчанию")
    class Defaults {

        @Test
        @DisplayName("Только обязательные поля — остальное null")
        void onlyRequired_otherPropertiesNull() {
            ParagraphStyle style = ParagraphStyleBuilder.create()
                    .id("Heading1")
                    .name("Заголовок 1")
                    .build();

            assertEquals("Heading1", style.getId());
            assertEquals("Заголовок 1", style.getName());
            assertNull(style.getBasedOn());
            assertNull(style.getAlignment());
            assertNull(style.getLeftIndent());
            assertNull(style.getRightIndent());
            assertNull(style.getFirstLineIndent());
            assertNull(style.getSpacingBefore());
            assertNull(style.getSpacingAfter());
            assertNull(style.getKeepNext());
            assertNull(style.getTextStyle());
        }
    }

    @Nested
    @DisplayName("Fluent-цепочка")
    class FluentChain {

        @Test
        @DisplayName("Полная цепочка возвращает все свойства")
        void fullChain_allPropertiesSet() {
            TextStyle textStyle = new TextStyle(12.0, null, null, null, null, null);

            ParagraphStyle style = ParagraphStyleBuilder.create()
                    .id("Heading1")
                    .name("Заголовок 1")
                    .basedOn("Normal")
                    .alignment(ParagraphAlignment.CENTER)
                    .indentation(
                            BigInteger.valueOf(720),
                            BigInteger.valueOf(360),
                            BigInteger.valueOf(1440))
                    .spacing(BigInteger.valueOf(240), BigInteger.valueOf(120))
                    .keepNext(true)
                    .textStyle(textStyle)
                    .build();

            assertEquals("Heading1", style.getId());
            assertEquals("Заголовок 1", style.getName());
            assertEquals("Normal", style.getBasedOn());
            assertEquals(ParagraphAlignment.CENTER, style.getAlignment());
            assertEquals(BigInteger.valueOf(720), style.getLeftIndent());
            assertEquals(BigInteger.valueOf(360), style.getRightIndent());
            assertEquals(BigInteger.valueOf(1440), style.getFirstLineIndent());
            assertEquals(BigInteger.valueOf(240), style.getSpacingBefore());
            assertEquals(BigInteger.valueOf(120), style.getSpacingAfter());
            assertEquals(Boolean.TRUE, style.getKeepNext());
            assertEquals(textStyle, style.getTextStyle());
        }

        @Test
        @DisplayName("basedOn без вызова — null")
        void basedOn_notCalled_null() {
            ParagraphStyle style = ParagraphStyleBuilder.create()
                    .id("S1")
                    .name("S1")
                    .build();

            assertNull(style.getBasedOn());
        }

        @Test
        @DisplayName("keepNext(false) сохраняется")
        void keepNextFalse_preserved() {
            ParagraphStyle style = ParagraphStyleBuilder.create()
                    .id("S1")
                    .name("S1")
                    .keepNext(false)
                    .build();

            assertEquals(Boolean.FALSE, style.getKeepNext());
        }
    }

    @Nested
    @DisplayName("Независимость результата")
    class Immutability {

        @Test
        @DisplayName("build() не зависит от последующих изменений билдера")
        void build_doesNotDependOnBuilder() {
            ParagraphStyleBuilder builder = ParagraphStyleBuilder.create()
                    .id("S1")
                    .name("S1");

            ParagraphStyle style = builder.build();

            builder.id("Changed").alignment(ParagraphAlignment.RIGHT);

            assertEquals("S1", style.getId());
            assertNull(style.getAlignment());
        }

        @Test
        @DisplayName("Два build() возвращают независимые объекты")
        void twoBuilds_areIndependent() {
            ParagraphStyle style1 = ParagraphStyleBuilder.create()
                    .id("S1")
                    .name("S1")
                    .keepNext(true)
                    .build();

            ParagraphStyle style2 = ParagraphStyleBuilder.create()
                    .id("S2")
                    .name("S2")
                    .build();

            assertNotNull(style1);
            assertNotNull(style2);
            assertEquals("S1", style1.getId());
            assertEquals("S2", style2.getId());
        }
    }
}