package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TextRun;

@DisplayName("ParagraphBuilder: разметка textMarkup")
class ParagraphBuilderMarkupTest {

    private static List<TextRun> runs(ParagraphContent content) {
        return content.getRuns();
    }

    @Test
    @DisplayName("разметка добавляет фрагменты в последовательность абзаца")
    void markupAddsFragments() {
        ParagraphContent content = new ParagraphBuilder()
                .textMarkup("Обычный {+b}жирный{/b} текст")
                .build();

        List<TextRun> runs = runs(content);
        assertEquals(3, runs.size());
        assertEquals("Обычный ", runs.get(0).getText());
        assertNull(runs.get(0).getStyle());
        assertEquals("жирный", runs.get(1).getText());
        assertTrue(runs.get(1).getStyle().getBold());
        assertEquals(" текст", runs.get(2).getText());
    }

    @Test
    @DisplayName("пустая разметка не добавляет элементов")
    void emptyMarkupAddsNothing() {
        ParagraphContent content = new ParagraphBuilder()
                .textMarkup("")
                .build();

        assertTrue(runs(content).isEmpty());
    }

    @Test
    @DisplayName("textMarkup не смешивается с существующими элементами")
    void markupAppendsToExisting() {
        ParagraphContent content = new ParagraphBuilder()
                .text("до ")
                .textMarkup("{+i}курсив{/i}")
                .text(" после")
                .build();

        List<TextRun> runs = runs(content);
        assertEquals(3, runs.size());
        assertEquals("до ", runs.get(0).getText());
        assertTrue(runs.get(1).getStyle().getItalic());
        assertEquals(" после", runs.get(2).getText());
    }

    @Test
    @DisplayName("старое поведение text()/addText() не изменилось")
    void legacyMethodsUnchanged() {
        ParagraphContent content = new ParagraphBuilder()
                .text("текст")
                .addText(" ещё")
                .build();

        List<TextRun> runs = runs(content);
        assertEquals(2, runs.size());
        assertNull(runs.get(0).getStyle());
        assertNull(runs.get(1).getStyle());
    }

    @Test
    @DisplayName("ошибки разметки пробрасываются как IllegalArgumentException")
    void markupErrorsPropagate() {
        assertThrows(IllegalArgumentException.class,
                () -> new ParagraphBuilder().textMarkup("{+b}текст"));
        assertThrows(IllegalArgumentException.class,
                () -> new ParagraphBuilder().textMarkup("{unknown}"));
    }

    @Test
    @DisplayName("null разметки — NullPointerException")
    void nullMarkup() {
        assertThrows(NullPointerException.class,
                () -> new ParagraphBuilder().textMarkup(null));
    }

    @Test
    @DisplayName("вложенная разметка в builder даёт накопленный стиль")
    void nestedMarkupInBuilder() {
        ParagraphContent content = new ParagraphBuilder()
                .textMarkup("{+b}ж {+color=FF0000}красн{/color} ж{/b}")
                .build();

        List<TextRun> runs = runs(content);
        assertEquals(3, runs.size());
        assertEquals("ж ", runs.get(0).getText());
        assertTrue(runs.get(0).getStyle().getBold());
        assertEquals("красн", runs.get(1).getText());
        assertTrue(runs.get(1).getStyle().getBold());
        assertEquals("FF0000", runs.get(1).getStyle().getColor());
        assertEquals(" ж", runs.get(2).getText());
        assertTrue(runs.get(2).getStyle().getBold());
    }

    @Test
    @DisplayName("спецсимволы в разметке встраиваются в поток")
    void specialCharactersInMarkup() {
        ParagraphContent content = new ParagraphBuilder()
                .textMarkup("a{nbsp}b{mdash}c")
                .build();

        List<TextRun> runs = runs(content);
        assertEquals(5, runs.size());
        assertEquals("a", runs.get(0).getText());
        assertEquals("\u00A0", runs.get(1).getText());
        assertEquals("b", runs.get(2).getText());
        assertEquals("\u2014", runs.get(3).getText());
        assertEquals("c", runs.get(4).getText());
    }

    @Test
    @DisplayName("экранирование в разметке builder'а")
    void escapingInBuilder() {
        ParagraphContent content = new ParagraphBuilder()
                .textMarkup("{{не тег}}")
                .build();

        assertEquals(1, runs(content).size());
        assertEquals("{не тег}", runs(content).get(0).getText());
    }
}