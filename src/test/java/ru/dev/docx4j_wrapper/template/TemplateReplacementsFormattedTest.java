package ru.dev.docx4j_wrapper.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;

@DisplayName("TemplateReplacements с форматированными значениями")
class TemplateReplacementsFormattedTest {

    @Test
    @DisplayName("старый конструктор оборачивает строки в FormattedValue")
    void stringConstructorWrapsValues() {
        TemplateReplacements r = new TemplateReplacements(Map.of("a", "1"));

        assertEquals("1", r.get("a"));
        assertEquals(new FormattedValue("1"), r.getFormatted("a"));
        assertNull(r.getFormatted("a").getStyle());
    }

    @Test
    @DisplayName("ofFormatted сохраняет значения и стили")
    void ofFormattedKeepsStyles() {
        var style = new TextStyleBuilder().bold().color("FF0000").build();
        TemplateReplacements r = TemplateReplacements.ofFormatted(
                Map.of("customer", new FormattedValue("Иван", style)));

        assertEquals("Иван", r.get("customer"));
        assertEquals(style, r.getFormatted("customer").getStyle());
        assertTrue(r.contains("customer"));
        assertEquals(1, r.size());
    }

    @Test
    @DisplayName("get(null) и getFormatted(null) отклоняются")
    void rejectsNullKeys() {
        TemplateReplacements r = TemplateReplacements.ofFormatted(Map.of());

        assertThrows(NullPointerException.class, () -> r.get(null));
        assertThrows(NullPointerException.class, () -> r.getFormatted(null));
    }

    @Test
    @DisplayName("get на отсутствующий ключ возвращает null")
    void getMissingReturnsNull() {
        TemplateReplacements r = new TemplateReplacements(Map.of("a", "1"));

        assertNull(r.get("b"));
        assertNull(r.getFormatted("b"));
    }

    @Test
    @DisplayName("отклоняет null-карту и null-значения")
    void rejectsNulls() {
        assertThrows(NullPointerException.class,
                () -> TemplateReplacements.ofFormatted(null));

        Map<String, FormattedValue> withNull = new HashMap<>();
        withNull.put("a", null);
        assertThrows(NullPointerException.class,
                () -> TemplateReplacements.ofFormatted(withNull));

        Map<String, FormattedValue> withNullKey = new HashMap<>();
        withNullKey.put(null, new FormattedValue("x"));
        assertThrows(NullPointerException.class,
                () -> TemplateReplacements.ofFormatted(withNullKey));
    }

    @Test
    @DisplayName("проверяет ключи одинаково с обычным конструктором")
    void validatesKeys() {
        assertThrows(IllegalArgumentException.class,
                () -> TemplateReplacements.ofFormatted(
                        Map.of("  ", new FormattedValue("x"))));
        assertThrows(IllegalArgumentException.class,
                () -> TemplateReplacements.ofFormatted(
                        Map.of("{{client", new FormattedValue("x"))));
        assertThrows(IllegalArgumentException.class,
                () -> TemplateReplacements.ofFormatted(
                        Map.of("client}}", new FormattedValue("x"))));
    }

    @Test
    @DisplayName("копирует входную карту")
    void copiesInputMap() {
        Map<String, FormattedValue> input = new LinkedHashMap<>();
        input.put("a", new FormattedValue("1"));
        TemplateReplacements r = TemplateReplacements.ofFormatted(input);

        input.put("b", new FormattedValue("2"));

        assertEquals(1, r.size());
        assertFalse(r.contains("b"));
    }

    @Test
    @DisplayName("asMap и asFormattedMap неизменяемы")
    void mapsAreUnmodifiable() {
        TemplateReplacements r = new TemplateReplacements(Map.of("a", "1"));

        assertThrows(UnsupportedOperationException.class,
                () -> r.asMap().put("b", "2"));
        assertThrows(UnsupportedOperationException.class,
                () -> r.asFormattedMap().put("b", new FormattedValue("2")));
    }

    @Test
    @DisplayName("asMap возвращает только строковые значения")
    void asMapDropsStyles() {
        var style = new TextStyleBuilder().italic().build();
        TemplateReplacements r = TemplateReplacements.ofFormatted(
                Map.of("a", new FormattedValue("1", style)));

        assertEquals(Map.of("a", "1"), r.asMap());
    }

    @Test
    @DisplayName("equals учитывает стили")
    void equalsConsiderStyles() {
        var style = new TextStyleBuilder().bold().build();
        TemplateReplacements a = TemplateReplacements.ofFormatted(
                Map.of("x", new FormattedValue("1", style)));
        TemplateReplacements b = new TemplateReplacements(Map.of("x", "1"));

        assertFalse(a.equals(b));
        assertEquals(a, TemplateReplacements.ofFormatted(
                Map.of("x", new FormattedValue("1", style))));
    }
}