package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.PageBreakRun;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.ParagraphContentElement;
import ru.dev.docx4j_wrapper.content.TextRun;

/**
 * Тесты {@link ParagraphBuilder#addPageBreak()}.
 *
 * Проверяем: добавление {@link PageBreakRun} в общий список элементов,
 * сохранение порядка элементов (text → разрыв → text), возвращаемое
 * значение {@code this} и независимость результата {@code build()}.
 */
@DisplayName("ParagraphBuilder: разрыв страницы")
class ParagraphBuilderPageBreakTest {

    @Test
    @DisplayName("addPageBreak() добавляет PageBreakRun")
    void addPageBreak_addsPageBreakRun() {
        ParagraphContent content = new ParagraphBuilder()
                .addPageBreak()
                .build();

        List<ParagraphContentElement> elements = content.getElements();
        assertEquals(1, elements.size());
        assertInstanceOf(PageBreakRun.class, elements.get(0));
    }

    @Test
    @DisplayName("Порядок элементов сохраняется: text → разрыв → text")
    void addPageBreak_preservesOrderWithTextRuns() {
        ParagraphContent content = new ParagraphBuilder()
                .text("До разрыва")
                .addPageBreak()
                .text("После разрыва")
                .build();

        List<ParagraphContentElement> elements = content.getElements();
        assertEquals(3, elements.size());
        assertInstanceOf(TextRun.class, elements.get(0));
        assertInstanceOf(PageBreakRun.class, elements.get(1));
        assertInstanceOf(TextRun.class, elements.get(2));
    }

    @Test
    @DisplayName("Метод возвращает тот же билдер (this)")
    void addPageBreak_returnsSameBuilder() {
        ParagraphBuilder builder = new ParagraphBuilder();

        ParagraphBuilder result = builder.addPageBreak();

        assertSame(builder, result,
                "addPageBreak() must return the same builder instance");
    }

    @Test
    @DisplayName("Несколько вызовов addPageBreak создают несколько элементов")
    void addPageBreak_multipleCallsCreateMultipleElements() {
        ParagraphContent content = new ParagraphBuilder()
                .addPageBreak()
                .addPageBreak()
                .build();

        assertEquals(2, content.getElements().size());
        for (ParagraphContentElement element : content.getElements()) {
            assertInstanceOf(PageBreakRun.class, element);
        }
    }

    @Test
    @DisplayName("PageBreakRun не попадает в getRuns()")
    void addPageBreak_notIncludedInRuns() {
        ParagraphContent content = new ParagraphBuilder()
                .text("Текст")
                .addPageBreak()
                .build();

        assertEquals(1, content.getRuns().size(),
                "getRuns() must contain only TextRun elements");
        assertInstanceOf(TextRun.class, content.getRuns().get(0));
    }

    @Test
    @DisplayName("Результат build() не зависит от последующих изменений билдера")
    void build_resultIndependentOfSubsequentChanges() {
        ParagraphBuilder builder = new ParagraphBuilder()
                .addPageBreak();

        ParagraphContent first = builder.build();
        builder.addPageBreak();
        ParagraphContent second = builder.build();

        assertEquals(1, first.getElements().size(),
                "first build() must keep its own snapshot");
        assertEquals(2, second.getElements().size());
        assertTrue(first.getElements().get(0) instanceof PageBreakRun);
    }
}
