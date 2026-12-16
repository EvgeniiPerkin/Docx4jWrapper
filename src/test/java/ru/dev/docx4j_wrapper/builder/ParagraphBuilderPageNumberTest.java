package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.PageNumberRun;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.ParagraphContentElement;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.TextStyle;

/**
 * Тесты {@link ParagraphBuilder#addPageNumber()} и
 * {@link ParagraphBuilder#addPageNumber(TextStyle)}.
 *
 * Проверяем: добавление {@link PageNumberRun} в общий список элементов,
 * nullable-семантику style, сохранение порядка элементов
 * (text → field → text) и независимость результата {@code build()}.
 */
@DisplayName("ParagraphBuilder: поле номера страницы")
class ParagraphBuilderPageNumberTest {

    @Test
    @DisplayName("addPageNumber() добавляет PageNumberRun со style = null")
    void addPageNumber_addsRunWithNullStyle() {
        ParagraphContent content = new ParagraphBuilder()
                .addPageNumber()
                .build();

        List<ParagraphContentElement> elements = content.getElements();
        assertEquals(1, elements.size());
        assertInstanceOf(PageNumberRun.class, elements.get(0));
        assertNull(((PageNumberRun) elements.get(0)).getStyle(),
                "style must be null when not specified");
    }

    @Test
    @DisplayName("addPageNumber(style) сохраняет переданный style")
    void addPageNumberWithStyle_preservesStyle() {
        TextStyle style = new TextStyle(null, null, true, null, null, null);

        ParagraphContent content = new ParagraphBuilder()
                .addPageNumber(style)
                .build();

        List<ParagraphContentElement> elements = content.getElements();
        assertEquals(1, elements.size());
        PageNumberRun run = (PageNumberRun) elements.get(0);
        assertSame(style, run.getStyle(),
                "builder must keep the exact style instance");
    }

    @Test
    @DisplayName("Порядок элементов сохраняется: text → поле → text")
    void addPageNumber_preservesOrderWithTextRuns() {
        ParagraphContent content = new ParagraphBuilder()
                .text("Страница ")
                .addPageNumber()
                .text(" из 10")
                .build();

        List<ParagraphContentElement> elements = content.getElements();
        assertEquals(3, elements.size());
        assertInstanceOf(TextRun.class, elements.get(0));
        assertInstanceOf(PageNumberRun.class, elements.get(1));
        assertInstanceOf(TextRun.class, elements.get(2));
    }

    @Test
    @DisplayName("Несколько вызовов addPageNumber создают несколько элементов")
    void addPageNumber_multipleCallsCreateMultipleElements() {
        ParagraphContent content = new ParagraphBuilder()
                .addPageNumber()
                .addPageNumber()
                .addPageNumber()
                .build();

        assertEquals(3, content.getElements().size());
        for (ParagraphContentElement element : content.getElements()) {
            assertInstanceOf(PageNumberRun.class, element);
        }
    }

    @Test
    @DisplayName("PageNumberRun не попадает в getRuns()")
    void addPageNumber_notIncludedInRuns() {
        ParagraphContent content = new ParagraphBuilder()
                .text("Текст")
                .addPageNumber()
                .build();

        assertEquals(1, content.getRuns().size(),
                "getRuns() must contain only TextRun elements");
        assertInstanceOf(TextRun.class, content.getRuns().get(0));
    }

    @Test
    @DisplayName("Результат build() не зависит от последующих изменений билдера")
    void build_resultIndependentOfSubsequentChanges() {
        ParagraphBuilder builder = new ParagraphBuilder()
                .addPageNumber();

        ParagraphContent first = builder.build();
        builder.addPageNumber();
        ParagraphContent second = builder.build();

        assertEquals(1, first.getElements().size(),
                "first build() must keep its own snapshot");
        assertEquals(2, second.getElements().size());
        assertTrue(first.getElements().get(0) instanceof PageNumberRun);
    }
}
