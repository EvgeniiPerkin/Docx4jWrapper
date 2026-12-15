package ru.dev.docx4j_wrapper.template;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemplateReplacementsTest {

    @Test
    void createsFromMap() {
        TemplateReplacements r =
                new TemplateReplacements(Map.of("client", "ООО Ромашка"));

        assertEquals("ООО Ромашка", r.get("client"));
        assertTrue(r.contains("client"));
        assertFalse(r.contains("date"));
        assertEquals(1, r.size());
    }

    @Test
    void allowsEmptyValue() {
        TemplateReplacements r =
                new TemplateReplacements(Map.of("note", ""));

        assertEquals("", r.get("note"));
    }

    @Test
    void allowsEmptyMap() {
        TemplateReplacements r = new TemplateReplacements(Map.of());

        assertEquals(0, r.size());
        assertEquals(Map.of(), r.asMap());
    }

    @Test
    void rejectsNullMap() {
        assertThrows(NullPointerException.class,
                () -> new TemplateReplacements(null));
    }

    @Test
    void rejectsNullKeyAndValue() {
        Map<String, String> map = new HashMap<>();
        map.put(null, "x");
        assertThrows(NullPointerException.class,
                () -> new TemplateReplacements(map));

        Map<String, String> map2 = new HashMap<>();
        map2.put("a", null);
        assertThrows(NullPointerException.class,
                () -> new TemplateReplacements(map2));
    }

    @Test
    void rejectsBlankKey() {
        assertThrows(IllegalArgumentException.class,
                () -> new TemplateReplacements(Map.of("  ", "x")));
    }

    @Test
    void rejectsKeyWithBraces() {
        assertThrows(IllegalArgumentException.class,
                () -> new TemplateReplacements(Map.of("{{client", "x")));
        assertThrows(IllegalArgumentException.class,
                () -> new TemplateReplacements(Map.of("client}}", "x")));
    }

    @Test
    void copiesInputMap() {
        Map<String, String> input = new HashMap<>();
        input.put("a", "1");
        TemplateReplacements r = new TemplateReplacements(input);

        input.put("b", "2");

        assertEquals(1, r.size());
        assertFalse(r.contains("b"));
        assertNotSame(input, r.asMap());
    }

    @Test
    void asMapIsUnmodifiable() {
        TemplateReplacements r =
                new TemplateReplacements(Map.of("a", "1"));

        assertThrows(UnsupportedOperationException.class,
                () -> r.asMap().put("b", "2"));
    }

    @Test
    void getRejectsNullKey() {
        TemplateReplacements r =
                new TemplateReplacements(Map.of("a", "1"));

        assertThrows(NullPointerException.class, () -> r.get(null));
        assertThrows(NullPointerException.class, () -> r.contains(null));
    }

    @Test
    void equalsAndHashCode() {
        TemplateReplacements a =
                new TemplateReplacements(Map.of("x", "1", "y", "2"));
        TemplateReplacements b =
                new TemplateReplacements(Map.of("y", "2", "x", "1"));

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}