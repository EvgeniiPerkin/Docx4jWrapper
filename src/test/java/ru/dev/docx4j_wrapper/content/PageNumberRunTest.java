package ru.dev.docx4j_wrapper.content;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.TextStyle;

/**
 * Тесты модели PageNumberRun.
 *
 * Проверяем:
 * 1. Nullable-семантику style ({@code null} = «не задано»).
 * 2. Геттер возвращает переданный инстанс style.
 * 3. Реализацию маркерного интерфейса {@link ParagraphContentElement}.
 */
@DisplayName("Тесты модели PageNumberRun")
class PageNumberRunTest {

    @Test
    @DisplayName("Конструктор принимает null вместо style")
    void constructor_acceptsNullStyle() {
        PageNumberRun run = new PageNumberRun(null);

        assertNull(run.getStyle(), "null style must mean 'not set'");
    }

    @Test
    @DisplayName("Геттер возвращает переданный инстанс style")
    void getter_returnsSameStyleInstance() {
        TextStyle style = new TextStyle(null, null, true, null, null, null);

        PageNumberRun run = new PageNumberRun(style);

        assertSame(style, run.getStyle(),
                "getStyle() must return the exact instance passed in");
    }

    @Test
    @DisplayName("PageNumberRun реализует ParagraphContentElement")
    void implementsParagraphContentElement() {
        PageNumberRun run = new PageNumberRun(null);

        assertInstanceOf(ParagraphContentElement.class, run,
                "PageNumberRun must be a paragraph content element");
    }
}
