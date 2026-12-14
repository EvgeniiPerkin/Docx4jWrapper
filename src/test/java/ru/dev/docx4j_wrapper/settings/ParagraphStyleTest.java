package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;
import ru.dev.docx4j_wrapper.settings.enums.StyleType;

@DisplayName("ParagraphStyle")
class ParagraphStyleTest {

    private static ParagraphStyle fullStyle() {
        TextStyle textStyle = new TextStyle(12.0, "Times New Roman",
                true, false, false, "000000");

        return new ParagraphStyle(
                "Heading1",
                "Заголовок 1",
                "Normal",
                ParagraphAlignment.CENTER,
                BigInteger.valueOf(720),
                BigInteger.valueOf(360),
                BigInteger.valueOf(1440),
                BigInteger.valueOf(240),
                BigInteger.valueOf(120),
                Boolean.TRUE,
                textStyle);
    }

    // =====================================================================
    // 1. Обязательные поля: id и name
    // =====================================================================

    @Nested
    @DisplayName("Идентификатор и имя")
    class IdAndName {

        @Test
        @DisplayName("id и name сохраняются")
        void idAndName_areStored() {
            ParagraphStyle style = fullStyle();

            assertEquals("Heading1", style.getId());
            assertEquals("Заголовок 1", style.getName());
        }

        @Test
        @DisplayName("null id — IllegalArgumentException")
        void nullId_throws() {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> new ParagraphStyle(
                            null, "Имя", null, null, null, null, null,
                            null, null, null, null));

            assertEquals("Id must not be null or empty", ex.getMessage());
        }

        @Test
        @DisplayName("пустой id — IllegalArgumentException")
        void emptyId_throws() {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> new ParagraphStyle(
                            "", "Имя", null, null, null, null, null,
                            null, null, null, null));

            assertEquals("Id must not be null or empty", ex.getMessage());
        }

        @Test
        @DisplayName("id из пробелов — IllegalArgumentException")
        void blankId_throws() {
            assertThrows(IllegalArgumentException.class,
                    () -> new ParagraphStyle(
                            "   ", "Имя", null, null, null, null, null,
                            null, null, null, null));
        }

        @Test
        @DisplayName("null name — IllegalArgumentException")
        void nullName_throws() {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> new ParagraphStyle(
                            "Heading1", null, null, null, null, null, null,
                            null, null, null, null));

            assertEquals("Name must not be null or empty", ex.getMessage());
        }

        @Test
        @DisplayName("пустое name — IllegalArgumentException")
        void emptyName_throws() {
            assertThrows(IllegalArgumentException.class,
                    () -> new ParagraphStyle(
                            "Heading1", "", null, null, null, null, null,
                            null, null, null, null));
        }

        @Test
        @DisplayName("name из пробелов — IllegalArgumentException")
        void blankName_throws() {
            assertThrows(IllegalArgumentException.class,
                    () -> new ParagraphStyle(
                            "Heading1", "  \t ", null, null, null, null, null,
                            null, null, null, null));
        }
    }

    // =====================================================================
    // 2. basedOn — nullable
    // =====================================================================

    @Nested
    @DisplayName("basedOn")
    class BasedOn {

        @Test
        @DisplayName("basedOn сохраняется")
        void basedOn_isStored() {
            assertEquals("Normal", fullStyle().getBasedOn());
        }

        @Test
        @DisplayName("basedOn = null допустим")
        void nullBasedOn_allowed() {
            ParagraphStyle style = new ParagraphStyle(
                    "Heading1", "Заголовок 1", null, null, null, null, null,
                    null, null, null, null);

            assertNull(style.getBasedOn());
        }
    }

    // =====================================================================
    // 3. Nullable-свойства: null по умолчанию
    // =====================================================================

    @Nested
    @DisplayName("Nullable-свойства")
    class NullableProperties {

        @Test
        @DisplayName("Все nullable-свойства null — геттеры возвращают null")
        void allNullableProperties_null() {
            ParagraphStyle style = new ParagraphStyle(
                    "Minimal", "Минимальный", null, null, null, null, null,
                    null, null, null, null);

            assertNull(style.getAlignment());
            assertNull(style.getLeftIndent());
            assertNull(style.getRightIndent());
            assertNull(style.getFirstLineIndent());
            assertNull(style.getSpacingBefore());
            assertNull(style.getSpacingAfter());
            assertNull(style.getKeepNext());
            assertNull(style.getTextStyle());
        }

        @Test
        @DisplayName("keepNext = false сохраняется (трёхзначная семантика)")
        void keepNextFalse_preserved() {
            ParagraphStyle style = new ParagraphStyle(
                    "Minimal", "Минимальный", null, null, null, null, null,
                    null, null, Boolean.FALSE, null);

            assertEquals(Boolean.FALSE, style.getKeepNext());
        }
    }

    // =====================================================================
    // 4. Полная модель
    // =====================================================================

    @Nested
    @DisplayName("Полная модель")
    class FullModel {

        @Test
        @DisplayName("Все свойства сохраняются")
        void allProperties_areStored() {
            ParagraphStyle style = fullStyle();

            assertEquals(ParagraphAlignment.CENTER, style.getAlignment());
            assertEquals(BigInteger.valueOf(720), style.getLeftIndent());
            assertEquals(BigInteger.valueOf(360), style.getRightIndent());
            assertEquals(BigInteger.valueOf(1440), style.getFirstLineIndent());
            assertEquals(BigInteger.valueOf(240), style.getSpacingBefore());
            assertEquals(BigInteger.valueOf(120), style.getSpacingAfter());
            assertEquals(Boolean.TRUE, style.getKeepNext());

            TextStyle textStyle = style.getTextStyle();
            assertNotNull(textStyle);
            assertEquals(12.0, textStyle.getFontSize());
            assertEquals("Times New Roman", textStyle.getFontName());
        }

        @Test
        @DisplayName("textStyle — тот же экземпляр (не копируется)")
        void textStyle_sameInstance() {
            TextStyle textStyle = new TextStyle(12.0, null, null, null,
                    null, null);

            ParagraphStyle style = new ParagraphStyle(
                    "S", "S", null, null, null, null, null, null, null,
                    null, textStyle);

            assertSame(textStyle, style.getTextStyle());
        }
    }

    // =====================================================================
    // 5. StyleType
    // =====================================================================

    @Nested
    @DisplayName("StyleType")
    class StyleTypeContract {

        @Test
        @DisplayName("ParagraphStyle всегда PARAGRAPH")
        void styleType_alwaysParagraph() {
            ParagraphStyle style = fullStyle();

            assertEquals(StyleType.PARAGRAPH, style.getStyleType());
        }

        @Test
        @DisplayName("StyleType содержит PARAGRAPH, TABLE, CHARACTER")
        void styleType_enumValues() {
            assertEquals(3, StyleType.values().length);
            assertNotNull(StyleType.valueOf("PARAGRAPH"));
            assertNotNull(StyleType.valueOf("TABLE"));
            assertNotNull(StyleType.valueOf("CHARACTER"));
        }
    }
}