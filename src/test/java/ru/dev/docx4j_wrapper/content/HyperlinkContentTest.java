package ru.dev.docx4j_wrapper.content;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import ru.dev.docx4j_wrapper.settings.TextStyle;

/**
 * Тесты модели HyperlinkContent.
 *
 * Проверяем:
 * 1. Nullable-семантику style ({@code null} = «не задано»).
 * 2. Валидацию URI: null, относительный URI, чужие схемы, пустой host.
 * 3. Допустимость http/https с учётом регистра схемы.
 * 4. Допустимость пустого текста ссылки.
 * 5. Реализацию маркерного интерфейса {@link ParagraphContentElement}.
 */
@DisplayName("Тесты модели HyperlinkContent")
class HyperlinkContentTest {

    @Test
    @DisplayName("Конструктор принимает null вместо style")
    void constructor_acceptsNullStyle() {
        HyperlinkContent link = new HyperlinkContent(
                "Ссылка", URI.create("https://example.com"), null);

        assertNull(link.getStyle(), "null style must mean 'not set'");
    }

    @Test
    @DisplayName("Геттер возвращает переданный инстанс style")
    void getter_returnsSameStyleInstance() {
        TextStyle style = new TextStyle(null, null, true, null, null, null);

        HyperlinkContent link = new HyperlinkContent(
                "Ссылка", URI.create("https://example.com"), style);

        assertSame(style, link.getStyle(),
                "getStyle() must return the exact instance passed in");
    }

    @Test
    @DisplayName("Геттеры возвращают text и uri")
    void getters_returnTextAndUri() {
        URI uri = URI.create("https://example.com/docs");

        HyperlinkContent link = new HyperlinkContent("Текст", uri, null);

        assertEquals("Текст", link.getText());
        assertEquals(uri, link.getUri());
    }

    @Test
    @DisplayName("Пустой текст ссылки допускается")
    void constructor_acceptsEmptyText() {
        HyperlinkContent link = new HyperlinkContent(
                "", URI.create("https://example.com"), null);

        assertEquals("", link.getText());
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://example.com", "https://example.com"})
    @DisplayName("Схемы http и https разрешены")
    void constructor_acceptsHttpAndHttps(String url) {
        HyperlinkContent link = new HyperlinkContent(
                "Ссылка", URI.create(url), null);

        assertEquals(url, link.getUri().toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "HTTPS://EXAMPLE.COM",
            "HtTp://example.com"
    })
    @DisplayName("Схема проверяется без учёта регистра")
    void constructor_acceptsSchemeAnyCase(String url) {
        HyperlinkContent link = new HyperlinkContent(
                "Ссылка", URI.create(url), null);

        assertEquals(url, link.getUri().toString());
    }

    @Test
    @DisplayName("null text — NullPointerException")
    void constructor_rejectsNullText() {
        assertThrows(NullPointerException.class, () ->
                new HyperlinkContent(
                        null, URI.create("https://example.com"), null));
    }

    @Test
    @DisplayName("null uri — NullPointerException")
    void constructor_rejectsNullUri() {
        assertThrows(NullPointerException.class, () ->
                new HyperlinkContent("Ссылка", null, null));
    }

    @Test
    @DisplayName("Относительный URI — IllegalArgumentException")
    void constructor_rejectsRelativeUri() {
        assertThrows(IllegalArgumentException.class, () ->
                new HyperlinkContent("Ссылка", URI.create("docs/page"), null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ftp://example.com",
            "file:///etc/passwd",
            "mailto:user@example.com"
    })
    @DisplayName("Чужая схема — IllegalArgumentException")
    void constructor_rejectsForeignScheme(String url) {
        assertThrows(IllegalArgumentException.class, () ->
                new HyperlinkContent("Ссылка", URI.create(url), null));
    }

    @Test
    @DisplayName("Пустой host — IllegalArgumentException")
    void constructor_rejectsEmptyHost() {
        // http:///path — authority пуст, host == null.
        URI uri = URI.create("http:///path");
        assertThrows(IllegalArgumentException.class, () ->
                new HyperlinkContent("Ссылка", uri, null));
    }

    @Test
    @DisplayName("HyperlinkContent реализует ParagraphContentElement")
    void implementsParagraphContentElement() {
        HyperlinkContent link = new HyperlinkContent(
                "Ссылка", URI.create("https://example.com"), null);

        assertInstanceOf(ParagraphContentElement.class, link,
                "HyperlinkContent must be a paragraph content element");
    }
}