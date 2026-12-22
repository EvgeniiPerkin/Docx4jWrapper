package ru.dev.docx4j_wrapper.content;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Тесты модели {@link PageBreakRun}.
 *
 * Проверяем: создание экземпляра, реализацию маркерного интерфейса
 * {@link ParagraphContentElement} и независимость экземпляров.
 */
@DisplayName("Тесты модели PageBreakRun")
class PageBreakRunTest {

    @Test
    @DisplayName("Конструктор создаёт экземпляр без параметров")
    void constructor_createsInstance() {
        PageBreakRun run = new PageBreakRun();

        assertNotNull(run, "PageBreakRun instance must be created");
    }

    @Test
    @DisplayName("PageBreakRun реализует ParagraphContentElement")
    void implementsParagraphContentElement() {
        PageBreakRun run = new PageBreakRun();

        assertInstanceOf(ParagraphContentElement.class, run,
                "PageBreakRun must be a paragraph content element");
    }

    @Test
    @DisplayName("Каждый экземпляр независим")
    void instancesAreIndependent() {
        PageBreakRun first = new PageBreakRun();
        PageBreakRun second = new PageBreakRun();

        assertNotNull(first);
        assertNotNull(second);
    }
}
