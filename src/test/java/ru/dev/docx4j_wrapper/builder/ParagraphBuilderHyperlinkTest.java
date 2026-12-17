package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.HyperlinkContent;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.ParagraphContentElement;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.TextStyle;

/**
 * Тесты добавления гиперссылок в ParagraphBuilder.
 *
 * Проверяем: добавление, nullable-стиль, порядок элементов,
 * несколько ссылок, fluent chaining, проброс валидации URI.
 */
@DisplayName("Тесты гиперссылок в ParagraphBuilder")
class ParagraphBuilderHyperlinkTest {

    @Test
    @DisplayName("Добавление ссылки без стиля")
    void hyperlink_addsWithoutStyle() {
        ParagraphContent paragraph = new ParagraphBuilder()
                .hyperlink("Открыть сайт", URI.create("https://example.com"))
                .build();

        List<ParagraphContentElement> elements = paragraph.getElements();
        assertEquals(1, elements.size());

        HyperlinkContent link = assertInstanceOf(
                HyperlinkContent.class, elements.get(0));
        assertEquals("Открыть сайт", link.getText());
        assertEquals(URI.create("https://example.com"), link.getUri());
        assertNull(link.getStyle(), "null style must mean 'not set'");
    }

    @Test
    @DisplayName("Добавление ссылки с TextStyle")
    void hyperlink_addsWithStyle() {
        TextStyle style = new TextStyle(null, null, true, null, null, null);

        ParagraphContent paragraph = new ParagraphBuilder()
                .hyperlink("Ссылка", URI.create("https://example.com"), style)
                .build();

        HyperlinkContent link = assertInstanceOf(HyperlinkContent.class,
                paragraph.getElements().get(0));
        assertSame(style, link.getStyle(),
                "getStyle() must return the exact instance passed in");
    }

    @Test
    @DisplayName("Порядок TextRun → HyperlinkContent → TextRun сохраняется")
    void hyperlink_preservesOrder() {
        ParagraphContent paragraph = new ParagraphBuilder()
                .text("До: ")
                .hyperlink("сайт", URI.create("https://example.com"))
                .text(" после")
                .build();

        List<ParagraphContentElement> elements = paragraph.getElements();
        assertEquals(3, elements.size());
        assertInstanceOf(TextRun.class, elements.get(0));
        assertInstanceOf(HyperlinkContent.class, elements.get(1));
        assertInstanceOf(TextRun.class, elements.get(2));
    }

    @Test
    @DisplayName("Несколько ссылок в одном абзаце")
    void hyperlink_multipleLinks() {
        ParagraphContent paragraph = new ParagraphBuilder()
                .hyperlink("Первая", URI.create("https://one.com"))
                .hyperlink("Вторая", URI.create("https://two.com"))
                .build();

        List<ParagraphContentElement> elements = paragraph.getElements();
        assertEquals(2, elements.size());
        assertEquals("Первая",
                assertInstanceOf(HyperlinkContent.class, elements.get(0)).getText());
        assertEquals("Вторая",
                assertInstanceOf(HyperlinkContent.class, elements.get(1)).getText());
    }

    @Test
    @DisplayName("Fluent chaining возвращает тот же билдер")
    void hyperlink_fluentChaining() {
        ParagraphBuilder builder = new ParagraphBuilder();

        ParagraphBuilder returned = builder
                .text("Текст ")
                .hyperlink("ссылка", URI.create("https://example.com"));

        assertSame(builder, returned,
                "hyperlink() must return the same builder instance");

        ParagraphContent paragraph = returned.build();
        assertEquals(2, paragraph.getElements().size());
    }

    @Test
    @DisplayName("Некорректный URI пробрасывает IllegalArgumentException")
    void hyperlink_invalidUriThrows() {
        ParagraphBuilder builder = new ParagraphBuilder();

        assertThrows(IllegalArgumentException.class, () ->
                builder.hyperlink("Ссылка", URI.create("ftp://example.com")));
    }
}