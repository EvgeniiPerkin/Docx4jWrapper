package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.DocumentLanguage;

@DisplayName("DocumentBuilder тесты языка документа")
public class DocumentBuilderLanguageTest {

    private DocumentContext context() throws Exception {
        return DocumentFactory.create();
    }

    @Test
    @DisplayName("По умолчанию язык документа не задан")
    void shouldHaveNoLanguageByDefault() throws Exception {
        DocumentBuilder builder = new DocumentBuilder(context());

        assertNull(builder.getLanguage());
    }

    @Test
    @DisplayName("Сохраняет переданный язык и возвращает тот же билдер")
    void shouldStoreLanguageAndReturnSelf() throws Exception {
        DocumentBuilder builder = new DocumentBuilder(context());
        DocumentLanguage language = new DocumentLanguage("ru-RU");

        DocumentBuilder result = builder.language(language);

        assertSame(builder, result);
        assertSame(language, builder.getLanguage());
    }

    @Test
    @DisplayName("Отвергает null-язык")
    void shouldRejectNullLanguage() throws Exception {
        DocumentBuilder builder = new DocumentBuilder(context());

        assertThrows(NullPointerException.class,
                () -> builder.language(null));
        assertNull(builder.getLanguage());
    }
}