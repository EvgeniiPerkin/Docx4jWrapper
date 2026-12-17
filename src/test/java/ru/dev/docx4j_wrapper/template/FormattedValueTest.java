package ru.dev.docx4j_wrapper.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;

@DisplayName("FormattedValue")
class FormattedValueTest {

    @Test
    @DisplayName("создаёт значение без стиля")
    void createsWithoutStyle() {
        FormattedValue v = new FormattedValue("text");

        assertEquals("text", v.getValue());
        assertNull(v.getStyle());
    }

    @Test
    @DisplayName("допускает пустую строку")
    void allowsEmptyValue() {
        assertEquals("", new FormattedValue("").getValue());
    }

    @Test
    @DisplayName("отклоняет null-значение")
    void rejectsNullValue() {
        assertThrows(NullPointerException.class, () -> new FormattedValue(null));
    }

    @Test
    @DisplayName("хранит стиль")
    void keepsStyle() {
        var style = new TextStyleBuilder().bold().color("FF0000").build();

        FormattedValue v = new FormattedValue("Иван", style);

        assertEquals(style, v.getStyle());
        assertEquals("Иван", v.getValue());
    }

    @Test
    @DisplayName("equals и hashCode учитывают стиль")
    void equalsAndHashCode() {
        var style = new TextStyleBuilder().bold().build();

        assertEquals(new FormattedValue("a", style), new FormattedValue("a", style));
        assertNotEquals(new FormattedValue("a"), new FormattedValue("a", style));
        assertNotEquals(new FormattedValue("a"), new FormattedValue("b"));
        assertEquals(
                new FormattedValue("a", style).hashCode(),
                new FormattedValue("a", style).hashCode());
    }
}