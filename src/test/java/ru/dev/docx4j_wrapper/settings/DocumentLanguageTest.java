package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("DocumentLanguage тесты")
public class DocumentLanguageTest {

    @Test
    @DisplayName("Сохраняет переданный тег языка")
    void shouldStoreVal() {
        DocumentLanguage language = new DocumentLanguage("ru-RU");

        assertEquals("ru-RU", language.getVal());
    }

    @Test
    @DisplayName("Сохраняет все три слота w:lang")
    void shouldStoreAllSlots() {
        DocumentLanguage language =
                new DocumentLanguage("ru-RU", "zh-CN", "ar-SA");

        assertEquals("ru-RU", language.getVal());
        assertEquals("zh-CN", language.getEastAsia());
        assertEquals("ar-SA", language.getBidi());
    }

    @Test
    @DisplayName("Одноаргументный конструктор оставляет eastAsia и bidi равными null")
    void shouldSupportNullOptionalSlots() {
        DocumentLanguage language = new DocumentLanguage("en-US");

        assertNull(language.getEastAsia());
        assertNull(language.getBidi());
    }

    @Test
    @DisplayName("Отвергает null-тег языка")
    void shouldRejectNullVal() {
        assertThrows(NullPointerException.class,
                () -> new DocumentLanguage(null));
    }

    @Test
    @DisplayName("Отвергает пустой и состоящий из пробелов тег языка")
    void shouldRejectBlankVal() {
        assertThrows(IllegalArgumentException.class,
                () -> new DocumentLanguage(""));
        assertThrows(IllegalArgumentException.class,
                () -> new DocumentLanguage("   "));
    }
}