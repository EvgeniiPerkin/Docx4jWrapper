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
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.ParagraphSettings;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;

@DisplayName("ParagraphBuilder")
class ParagraphBuilderTest {

    // =====================================================================
    // 1. Пустой параграф
    // =====================================================================

    @Nested
    @DisplayName("Пустой параграф")
    class EmptyParagraph {

        @Test
        @DisplayName("build() возвращает ParagraphContent")
        void build_returnsParagraphContent() {
            ParagraphContent content = new ParagraphBuilder().build();

            assertNotNull(content, "build() should return non-null ParagraphContent");
        }

        @Test
        @DisplayName("Список runs пустой")
        void build_runsIsEmpty() {
            ParagraphContent content = new ParagraphBuilder().build();

            assertNotNull(content.getRuns(), "Runs should not be null");
            assertTrue(content.getRuns().isEmpty(),
                    "Runs should be empty for a new builder");
        }

        @Test
        @DisplayName("Settings не равен null")
        void build_settingsNotNull() {
            ParagraphContent content = new ParagraphBuilder().build();

            assertNotNull(content.getSettings(),
                    "Settings should not be null even for empty paragraph");
        }
    }

    // =====================================================================
    // 2. Добавление текста
    // =====================================================================

    @Nested
    @DisplayName("Добавление текста")
    class AddingText {

        @Test
        @DisplayName("text(\"Первый\").text(\"Второй\") создаёт два TextRun")
        void twoTextCalls_createTwoRuns() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("Первый")
                    .text("Второй")
                    .build();

            assertEquals(2, content.getRuns().size(),
                    "Should have exactly 2 runs");
        }

        @Test
        @DisplayName("Тексты и порядок сохраняются")
        void textContentAndOrder_preserved() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("Первый")
                    .text("Второй")
                    .text("Третий")
                    .build();

            assertEquals(3, content.getRuns().size());
            assertEquals("Первый", content.getRuns().get(0).getText());
            assertEquals("Второй", content.getRuns().get(1).getText());
            assertEquals("Третий", content.getRuns().get(2).getText());
        }

        @Test
        @DisplayName("Одиночный текст")
        void singleText() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("Hello")
                    .build();

            assertEquals(1, content.getRuns().size());
            assertEquals("Hello", content.getRuns().get(0).getText());
        }
    }

    // =====================================================================
    // 3. Добавление текста со стилем
    // =====================================================================

    @Nested
    @DisplayName("Текст со стилем")
    class TextWithStyle {

        @Test
        @DisplayName("Стиль передаётся в соответствующий TextRun")
        void style_passedToTextRun() {
            TextStyle style = new StyleBuilder()
                    .fontSize(14)
                    .bold()
                    .build();

            ParagraphContent content = new ParagraphBuilder()
                    .text("жирный", style)
                    .build();

            TextRun run = content.getRuns().get(0);
            assertNotNull(run.getStyle(), "Style should not be null");
            assertEquals(14.0, run.getStyle().getFontSize());
            assertEquals(Boolean.TRUE, run.getStyle().getBold());
        }

        @Test
        @DisplayName("У обычного текста стиль равен null")
        void plainText_styleIsNull() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("обычный текст")
                    .build();

            TextRun run = content.getRuns().get(0);
            assertNull(run.getStyle(),
                    "Style should be null for plain text (no style specified)");
        }

        @Test
        @DisplayName("Смешение: обычный и стилизованный текст")
        void mixedPlainAndStyled() {
            TextStyle boldStyle = new StyleBuilder().bold().build();

            ParagraphContent content = new ParagraphBuilder()
                    .text("обычный ")
                    .text("жирный", boldStyle)
                    .text(" обычный")
                    .build();

            assertEquals(3, content.getRuns().size());
            assertNull(content.getRuns().get(0).getStyle(),
                    "First run should have null style");
            assertNotNull(content.getRuns().get(1).getStyle(),
                    "Second run should have style");
            assertNull(content.getRuns().get(2).getStyle(),
                    "Third run should have null style");
        }
    }

    // =====================================================================
    // 4. Настройки параграфа
    // =====================================================================

    @Nested
    @DisplayName("Настройки параграфа")
    class SettingsTests {

        @Test
        @DisplayName("Alignment сохраняется")
        void alignment_preserved() {
            ParagraphContent content = new ParagraphBuilder()
                    .alignment(ParagraphAlignment.CENTER)
                    .build();

            assertEquals(ParagraphAlignment.CENTER,
                    content.getSettings().getAlignment());
        }

        @Test
        @DisplayName("Все варианты alignment")
        void allAlignmentValues() {
            for (ParagraphAlignment alignment : ParagraphAlignment.values()) {
                ParagraphContent content = new ParagraphBuilder()
                        .alignment(alignment)
                        .build();

                assertEquals(alignment,
                        content.getSettings().getAlignment(),
                        "Alignment should be " + alignment);
            }
        }

        @Test
        @DisplayName("Indentation сохраняется")
        void indentation_preserved() {
            BigInteger left = BigInteger.valueOf(720);
            BigInteger right = BigInteger.valueOf(360);
            BigInteger firstLine = BigInteger.valueOf(1440);

            ParagraphContent content = new ParagraphBuilder()
                    .indentation(left, right, firstLine)
                    .build();

            ParagraphSettings settings = content.getSettings();
            assertEquals(left, settings.getLeftIndent());
            assertEquals(right, settings.getRightIndent());
            assertEquals(firstLine, settings.getFirstLineIndent());
        }

        @Test
        @DisplayName("Spacing сохраняется")
        void spacing_preserved() {
            BigInteger before = BigInteger.valueOf(200);
            BigInteger after = BigInteger.valueOf(400);

            ParagraphContent content = new ParagraphBuilder()
                    .spacing(before, after)
                    .build();

            ParagraphSettings settings = content.getSettings();
            assertEquals(before, settings.getSpacingBefore());
            assertEquals(after, settings.getSpacingAfter());
        }

        @Test
        @DisplayName("keepNext сохраняется")
        void keepNext_preserved() {
            ParagraphContent content = new ParagraphBuilder()
                    .keepNext(true)
                    .build();

            assertEquals(Boolean.TRUE,
                    content.getSettings().getKeepNext());
        }

        @Test
        @DisplayName("Все настройки одновременно")
        void allSettings_combined() {
            ParagraphContent content = new ParagraphBuilder()
                    .alignment(ParagraphAlignment.JUSTIFY)
                    .indentation(
                            BigInteger.valueOf(720),
                            BigInteger.valueOf(360),
                            BigInteger.valueOf(1440))
                    .spacing(
                            BigInteger.valueOf(200),
                            BigInteger.valueOf(400))
                    .keepNext(true)
                    .text("Текст")
                    .build();

            ParagraphSettings settings = content.getSettings();
            assertEquals(ParagraphAlignment.JUSTIFY, settings.getAlignment());
            assertEquals(BigInteger.valueOf(720), settings.getLeftIndent());
            assertEquals(BigInteger.valueOf(360), settings.getRightIndent());
            assertEquals(BigInteger.valueOf(1440), settings.getFirstLineIndent());
            assertEquals(BigInteger.valueOf(200), settings.getSpacingBefore());
            assertEquals(BigInteger.valueOf(400), settings.getSpacingAfter());
            assertEquals(Boolean.TRUE, settings.getKeepNext());
        }
    }

    // =====================================================================
    // 5. Неуказанные параметры → null
    // =====================================================================

    @Nested
    @DisplayName("Неуказанные параметры")
    class UnsetParameters {

        @Test
        @DisplayName("Неуказанный alignment → null")
        void alignment_defaultNull() {
            ParagraphContent content = new ParagraphBuilder().build();

            assertNull(content.getSettings().getAlignment());
        }

        @Test
        @DisplayName("Неуказанная indentation → null")
        void indentation_defaultNull() {
            ParagraphContent content = new ParagraphBuilder().build();

            assertNull(content.getSettings().getLeftIndent());
            assertNull(content.getSettings().getRightIndent());
            assertNull(content.getSettings().getFirstLineIndent());
        }

        @Test
        @DisplayName("Неуказанный spacing → null")
        void spacing_defaultNull() {
            ParagraphContent content = new ParagraphBuilder().build();

            assertNull(content.getSettings().getSpacingBefore());
            assertNull(content.getSettings().getSpacingAfter());
        }

        @Test
        @DisplayName("Неуказанный keepNext → null")
        void keepNext_defaultNull() {
            ParagraphContent content = new ParagraphBuilder().build();

            assertNull(content.getSettings().getKeepNext());
        }

        @Test
        @DisplayName("style() сохраняет styleId")
        void style_preservedInSettings() {
            ParagraphContent content = new ParagraphBuilder()
                    .style("Heading1")
                    .build();

            assertEquals("Heading1", content.getSettings().getStyleId());
        }

        @Test
        @DisplayName("style(null) → styleId = null")
        void styleNull_styleIdNull() {
            ParagraphContent content = new ParagraphBuilder()
                    .style(null)
                    .build();

            assertNull(content.getSettings().getStyleId());
        }

        @Test
        @DisplayName("Неуказанный style → null")
        void style_defaultNull() {
            ParagraphContent content = new ParagraphBuilder().build();

            assertNull(content.getSettings().getStyleId());
        }

        @Test
        @DisplayName("Fluent-цепочка с style и другими методами")
        void fluentChain_withStyle() {
            ParagraphContent content = new ParagraphBuilder()
                    .style("Heading1")
                    .alignment(ParagraphAlignment.CENTER)
                    .keepNext(true)
                    .text("Текст")
                    .build();

            assertEquals("Heading1", content.getSettings().getStyleId());
            assertEquals(ParagraphAlignment.CENTER, content.getSettings().getAlignment());
            assertEquals(Boolean.TRUE, content.getSettings().getKeepNext());
            assertEquals(1, content.getRuns().size());
        }

        @Test
        @DisplayName("Изменение билдера после build() не меняет ранее созданный результат")
        void build_resultIsIndependentFromBuilder() {
            ParagraphBuilder builder = new ParagraphBuilder()
                    .text("Первый");

            ParagraphContent first = builder.build();

            builder.text("Второй");

            ParagraphContent second = builder.build();

            assertEquals(1, first.getRuns().size());
            assertEquals("Первый", first.getRuns().get(0).getText());

            assertEquals(2, second.getRuns().size());
        }
    }

    // =====================================================================
    // 6. Некорректные аргументы
    // =====================================================================

    @Nested
    @DisplayName("Некорректные аргументы")
    class InvalidArguments {

        @Test
        @DisplayName("text(null) → NullPointerException")
        void textNull_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new ParagraphBuilder().text(null),
                    "text(null) should throw NullPointerException");
        }

        @Test
        @DisplayName("text(null, style) → NullPointerException")
        void textNullWithStyle_throwsNPE() {
            TextStyle style = new StyleBuilder().bold().build();

            assertThrows(NullPointerException.class,
                    () -> new ParagraphBuilder().text(null, style),
                    "text(null, style) should throw NullPointerException");
        }

        @Test
        @DisplayName("alignment(null) → NullPointerException")
        void alignmentNull_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new ParagraphBuilder().alignment(null),
                    "alignment(null) should throw NullPointerException");
        }
    }
}
