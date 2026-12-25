package ru.dev.docx4j_wrapper.content.markup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.TextStyle;

/**
 * Тесты {@link TextMarkupParser}: грамматика, вложенность, экранирование,
 * специальные символы и ошибки.
 */
@DisplayName("TextMarkupParser")
class TextMarkupParserTest {

    private final TextMarkupParser parser = new TextMarkupParser();

    private static TextStyle styleOf(TextRun run) {
        return run.getStyle();
    }

    @Nested
    @DisplayName("базовая грамматика")
    class BasicGrammar {

        @Test
        @DisplayName("пустая строка → пустой список")
        void emptyMarkup() {
            assertTrue(parser.parse("").isEmpty());
        }

        @Test
        @DisplayName("текст без разметки → один run со стилем null")
        void plainText() {
            List<TextRun> runs = parser.parse("обычный текст");
            assertEquals(1, runs.size());
            assertEquals("обычный текст", runs.get(0).getText());
            assertNull(runs.get(0).getStyle());
        }

        @Test
        @DisplayName("{+b}…{/b} → bold")
        void bold() {
            List<TextRun> runs = parser.parse("Обычный {+b}жирный{/b} текст");
            assertEquals(3, runs.size());
            assertEquals("Обычный ", runs.get(0).getText());
            assertNull(styleOf(runs.get(0)));
            assertEquals("жирный", runs.get(1).getText());
            assertTrue(styleOf(runs.get(1)).getBold());
            assertEquals(" текст", runs.get(2).getText());
        }

        @Test
        @DisplayName("{+i}…{/i} → italic")
        void italic() {
            List<TextRun> runs = parser.parse("{+i}курсив{/i}");
            assertEquals(1, runs.size());
            assertTrue(styleOf(runs.get(0)).getItalic());
        }

        @Test
        @DisplayName("{+u}…{/u} → underline")
        void underline() {
            assertTrue(styleOf(parser.parse("{+u}текст{/u}").get(0)).getUnderline());
        }

        @Test
        @DisplayName("{+s}…{/s} → strikethrough")
        void strikethrough() {
            assertTrue(styleOf(parser.parse("{+s}текст{/s}").get(0)).getStrikethrough());
        }

        @Test
        @DisplayName("{+sub}/{+sup} → вертикальное выравнивание")
        void verticalAlignment() {
            TextRun sub = parser.parse("{+sub}2{/sub}").get(0);
            TextRun sup = parser.parse("{+sup}10{/sup}").get(0);
            assertEquals(
                    ru.dev.docx4j_wrapper.settings.enums.TextVerticalAlignment.SUBSCRIPT,
                    styleOf(sub).getVerticalAlignment());
            assertEquals(
                    ru.dev.docx4j_wrapper.settings.enums.TextVerticalAlignment.SUPERSCRIPT,
                    styleOf(sup).getVerticalAlignment());
        }

        @Test
        @DisplayName("{+color=RRGGBB}…{/color} → цвет")
        void color() {
            TextRun run = parser.parse("{+color=FF0000}красный{/color}").get(0);
            assertEquals("FF0000", styleOf(run).getColor());
        }

        @Test
        @DisplayName("{+size=N}…{/size} → размер шрифта в пунктах")
        void size() {
            TextRun run = parser.parse("{+size=14}текст{/size}").get(0);
            assertEquals(14.0, styleOf(run).getFontSize());
        }

        @Test
        @DisplayName("пустой фрагмент между тегами не создаёт run")
        void emptyFragmentSkipped() {
            List<TextRun> runs = parser.parse("{+b}{/b}текст");
            assertEquals(1, runs.size());
            assertEquals("текст", runs.get(0).getText());
        }
    }

    @Nested
    @DisplayName("вложенность")
    class Nesting {

        @Test
        @DisplayName("накопление стилей вложенных тегов")
        void nestedAccumulation() {
            List<TextRun> runs = parser.parse(
                    "{+b}Жирный и {+i}жирный курсив{/i} снова жирный{/b}");
            assertEquals(3, runs.size());
            assertTrue(styleOf(runs.get(0)).getBold());
            assertNull(styleOf(runs.get(0)).getItalic());
            assertTrue(styleOf(runs.get(1)).getBold());
            assertTrue(styleOf(runs.get(1)).getItalic());
            assertTrue(styleOf(runs.get(2)).getBold());
            assertNull(styleOf(runs.get(2)).getItalic());
        }

        @Test
        @DisplayName("три уровня вложенности")
        void threeLevels() {
            List<TextRun> runs = parser.parse(
                    "{+b}{+i}{+u}все{/u}{/i}{/b}");
            TextStyle style = styleOf(runs.get(0));
            assertTrue(style.getBold());
            assertTrue(style.getItalic());
            assertTrue(style.getUnderline());
        }

        @Test
        @DisplayName("перекрёстное закрытие {+b}{+i}…{/b}{/i} — ошибка")
        void crossClosingIsError() {
            IllegalArgumentException e = assertThrows(
                    IllegalArgumentException.class,
                    () -> parser.parse("{+b}{+i}текст{/b}{/i}"));
            assertTrue(e.getMessage().contains("вершине стека"));
        }

        @Test
        @DisplayName("перестановка color/size в стеке восстанавливает стиль")
        void styleRestoredAfterClose() {
            List<TextRun> runs = parser.parse(
                    "{+color=FF0000}красный {+b}жирный{/b} снова{/color}");
            assertEquals("FF0000", styleOf(runs.get(0)).getColor());
            assertTrue(styleOf(runs.get(1)).getBold());
            assertEquals("FF0000", styleOf(runs.get(2)).getColor());
            assertNull(styleOf(runs.get(2)).getBold());
        }
    }

    @Nested
    @DisplayName("специальные символы")
    class SpecialCharacters {

        @Test
        @DisplayName("все семь именованных символов разбираются")
        void allSynonyms() {
            assertEquals("\u00A0", parser.parse("{nbsp}").get(0).getText());
            assertEquals("\u2011", parser.parse("{nbhyph}").get(0).getText());
            assertEquals("\u2014", parser.parse("{mdash}").get(0).getText());
            assertEquals("\u2013", parser.parse("{ndash}").get(0).getText());
            assertEquals("\u2002", parser.parse("{ensp}").get(0).getText());
            assertEquals("\u2003", parser.parse("{emsp}").get(0).getText());
            assertEquals("\u2009", parser.parse("{thinsp}").get(0).getText());
        }

        @Test
        @DisplayName("{nbhyph} встраивается в текст как отдельный run")
        void nbhyphInText() {
            // Спецсимволы всегда отдельный run: соседние фрагменты не объединяются.
            List<TextRun> runs = parser.parse("Кто{nbhyph}то");
            assertEquals(3, runs.size());
            assertEquals("Кто", runs.get(0).getText());
            assertEquals("\u2011", runs.get(1).getText());
            assertEquals("то", runs.get(2).getText());
        }

        @Test
        @DisplayName("спецсимвол получает style null")
        void specialStyleNull() {
            assertNull(parser.parse("{nbsp}").get(0).getStyle());
            assertNull(parser.parse("{nbhyph}").get(0).getStyle());
        }
    }

    @Nested
    @DisplayName("юникод-escape {u+XXXX}")
    class UnicodeEscape {

        @Test
        @DisplayName("{u+2011} → неразрывный дефис (эквивалент {nbhyph})")
        void nbhyphByCodePoint() {
            assertEquals("\u2011", parser.parse("{u+2011}").get(0).getText());
            assertEquals(parser.parse("{nbhyph}").get(0).getText(),
                    parser.parse("{u+2011}").get(0).getText());
        }

        @Test
        @DisplayName("символы вне SpecialCharacter: мягкий перенос, ZWSP")
        void symbolsAbsentFromEnum() {
            assertEquals("\u00AD", parser.parse("{u+00AD}").get(0).getText());
            assertEquals("\u200B", parser.parse("{u+200B}").get(0).getText());
        }

        @Test
        @DisplayName("символы вне BMP: {u+1F600} → суррогатная пара")
        void nonBmpCodePoint() {
            String text = parser.parse("{u+1F600}").get(0).getText();
            assertEquals(2, text.length());
            assertEquals(0x1F600, text.codePointAt(0));
        }

        @Test
        @DisplayName("короткий HEX и префикс U+ в верхнем регистре")
        void shortHexAndUpperCasePrefix() {
            assertEquals("\u00A0", parser.parse("{u+a0}").get(0).getText());
            assertEquals("\u00A0", parser.parse("{U+A0}").get(0).getText());
            assertEquals("\u00AD", parser.parse("{U+00AD}").get(0).getText());
        }

        @Test
        @DisplayName("escape встраивается в текст отдельными run'ами, style null")
        void escapeInTextAndStyleNull() {
            List<TextRun> runs = parser.parse("сло{u+00AD}во {u+00A0}мир");
            assertEquals(5, runs.size());
            assertEquals("сло", runs.get(0).getText());
            assertEquals("\u00AD", runs.get(1).getText());
            assertEquals("во ", runs.get(2).getText());
            assertEquals("\u00A0", runs.get(3).getText());
            assertEquals("мир", runs.get(4).getText());
            assertNull(runs.get(1).getStyle());
            assertNull(runs.get(3).getStyle());
        }

        @Test
        @DisplayName("границы диапазона 0x20 и 0x10FFFF допустимы")
        void rangeBoundaries() {
            assertEquals(" ", parser.parse("{u+20}").get(0).getText());
            String max = parser.parse("{u+10FFFF}").get(0).getText();
            assertEquals(0x10FFFF, max.codePointAt(0));
        }

        @Test
        @DisplayName("LINE_SEPARATOR через escape синтаксически допустим")
        void lineSeparatorAllowed() {
            assertEquals("\u2028", parser.parse("{u+2028}").get(0).getText());
        }

        @Test
        @DisplayName("{u+} без цифр — ошибка")
        void emptyHex() {
            IllegalArgumentException e = assertThrows(
                    IllegalArgumentException.class,
                    () -> parser.parse("{u+}"));
            assertTrue(e.getMessage().contains("u+HEX"));
        }

        @Test
        @DisplayName("некорректные HEX-цифры — ошибка")
        void invalidHexDigits() {
            assertThrows(IllegalArgumentException.class,
                    () -> parser.parse("{u+ZZZZ}"));
            assertThrows(IllegalArgumentException.class,
                    () -> parser.parse("{u+20G1}"));
        }

        @Test
        @DisplayName("более 6 HEX-цифр — ошибка")
        void tooManyHexDigits() {
            assertThrows(IllegalArgumentException.class,
                    () -> parser.parse("{u+110000}"));
        }

        @Test
        @DisplayName("символ ниже 0x20 (управляющий) — ошибка")
        void belowMinRange() {
            IllegalArgumentException e = assertThrows(
                    IllegalArgumentException.class,
                    () -> parser.parse("{u+0000}"));
            assertTrue(e.getMessage().contains("диапазона"));
            assertThrows(IllegalArgumentException.class,
                    () -> parser.parse("{u+0009}"));
            assertThrows(IllegalArgumentException.class,
                    () -> parser.parse("{u+1F}"));
        }

        @Test
        @DisplayName("символ выше 0x10FFFF — ошибка")
        void aboveMaxRange() {
            IllegalArgumentException e = assertThrows(
                    IllegalArgumentException.class,
                    () -> parser.parse("{u+110000}"));
            assertTrue(e.getMessage().contains("диапазона"));
        }
    }

    @Nested
    @DisplayName("экранирование")
    class Escaping {

        @Test
        @DisplayName("{{ → литеральная {")
        void openBrace() {
            assertEquals("{", parser.parse("{{").get(0).getText());
        }

        @Test
        @DisplayName("}} → литеральная }")
        void closeBrace() {
            assertEquals("}", parser.parse("}}").get(0).getText());
        }

        @Test
        @DisplayName("экранированные скобки в тексте")
        void bracesInText() {
            List<TextRun> runs = parser.parse("цена {{100}} руб");
            assertEquals(1, runs.size());
            assertEquals("цена {100} руб", runs.get(0).getText());
            assertNull(runs.get(0).getStyle());
        }

        @Test
        @DisplayName("одиночная } — литерал")
        void loneCloseBrace() {
            assertEquals("a}b", parser.parse("a}b").get(0).getText());
        }
    }

    @Nested
    @DisplayName("ошибки")
    class Errors {

        @Test
        @DisplayName("null — NullPointerException")
        void nullMarkup() {
            assertThrows(NullPointerException.class, () -> parser.parse(null));
        }

        @Test
        @DisplayName("незакрытый открывающий тег")
        void unclosedTag() {
            IllegalArgumentException e = assertThrows(
                    IllegalArgumentException.class,
                    () -> parser.parse("{+b}текст"));
            assertTrue(e.getMessage().contains("Незакрытый тег"));
        }

        @Test
        @DisplayName("закрывающий тег без открывающего")
        void strayClosingTag() {
            IllegalArgumentException e = assertThrows(
                    IllegalArgumentException.class,
                    () -> parser.parse("текст{/b}"));
            assertTrue(e.getMessage().contains("без открывающего"));
        }

        @Test
        @DisplayName("неизвестный открывающий тег {+xyz}")
        void unknownOpeningTag() {
            IllegalArgumentException e = assertThrows(
                    IllegalArgumentException.class,
                    () -> parser.parse("{+xyz}текст{/xyz}"));
            assertTrue(e.getMessage().contains("Неизвестный тег"));
        }

        @Test
        @DisplayName("неизвестная конструкция {foo} — ошибка, не текст")
        void unknownBraceConstruct() {
            IllegalArgumentException e = assertThrows(
                    IllegalArgumentException.class,
                    () -> parser.parse("{foo}"));
            assertTrue(e.getMessage().contains("Неизвестная конструкция"));
        }

        @Test
        @DisplayName("неверный цвет: не HEX")
        void invalidColor() {
            assertThrows(IllegalArgumentException.class,
                    () -> parser.parse("{+color=ZZZ}текст{/color}"));
            assertThrows(IllegalArgumentException.class,
                    () -> parser.parse("{+color=FF00}текст{/color}"));
        }

        @Test
        @DisplayName("неверный размер: не число / неположительный")
        void invalidSize() {
            assertThrows(IllegalArgumentException.class,
                    () -> parser.parse("{+size=abc}текст{/size}"));
            assertThrows(IllegalArgumentException.class,
                    () -> parser.parse("{+size=0}текст{/size}"));
            assertThrows(IllegalArgumentException.class,
                    () -> parser.parse("{+size=-2}текст{/size}"));
        }

        @Test
        @DisplayName("незакрытая фигурная скобка")
        void unclosedBrace() {
            assertThrows(IllegalArgumentException.class,
                    () -> parser.parse("текст {broken"));
        }

        @Test
        @DisplayName("пустой тег {+} — ошибка")
        void emptyTag() {
            assertThrows(IllegalArgumentException.class,
                    () -> parser.parse("{+}текст{/}"));
        }
    }

    @Nested
    @DisplayName("общие контракты")
    class Contracts {

        @Test
        @DisplayName("парсер не мутит вход и возвращает новый список")
        void immutability() {
            String markup = "{+b}текст{/b}";
            List<TextRun> first = parser.parse(markup);
            List<TextRun> second = parser.parse(markup);
            assertEquals(first.size(), second.size());
            assertEquals(first.get(0).getText(), second.get(0).getText());
            assertEquals(first.get(0).getStyle().getBold(),
                    second.get(0).getStyle().getBold());
            assertThrows(UnsupportedOperationException.class,
                    () -> first.add(new TextRun("x", null)));
        }

        @Test
        @DisplayName("границы форматирования совпадают с разметкой")
        void noMergingOfAdjacentRuns() {
            List<TextRun> runs = parser.parse("{+b}один{/b}{+b}два{/b}");
            assertEquals(2, runs.size());
        }

        @Test
        @DisplayName("текст до и после разметки сохраняется полностью")
        void textPreserved() {
            List<TextRun> runs = parser.parse(
                    "  до {+i}среднего{/i} после  ");
            assertEquals(3, runs.size());
            assertEquals("  до ", runs.get(0).getText());
            assertEquals(" после  ", runs.get(2).getText());
        }

        @Test
        @DisplayName("все run'ы имеют непустой текст")
        void runsNonEmptyText() {
            for (TextRun run : parser.parse("a {+b}b{/b} {nbsp} c")) {
                assertNotNull(run.getText());
                assertTrue(run.getText().length() > 0);
            }
        }
    }
}