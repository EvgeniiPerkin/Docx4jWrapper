package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.TabAlignment;

@DisplayName("TabStop тесты")
public class TabStopTest {

    @Test
    @DisplayName("Сохраняет переданные позицию и выравнивание")
    void shouldStoreValues() {
        TabStop stop = new TabStop(BigInteger.valueOf(9350), TabAlignment.RIGHT);

        assertEquals(BigInteger.valueOf(9350), stop.getPosition());
        assertEquals(TabAlignment.RIGHT, stop.getAlignment());
    }

    @Test
    @DisplayName("Поддерживает все значения выравнивания")
    void shouldSupportAllAlignments() {
        for (TabAlignment alignment : TabAlignment.values()) {
            TabStop stop = new TabStop(BigInteger.ONE, alignment);
            assertEquals(alignment, stop.getAlignment());
        }
    }

    @Test
    @DisplayName("Отклоняет неположительную позицию")
    void shouldRejectNonPositivePosition() {
        assertThrows(IllegalArgumentException.class,
                () -> new TabStop(BigInteger.ZERO, TabAlignment.RIGHT));
        assertThrows(IllegalArgumentException.class,
                () -> new TabStop(BigInteger.valueOf(-1), TabAlignment.LEFT));
    }

    @Test
    @DisplayName("Отклоняет null позиции и выравнивания")
    void shouldRejectNulls() {
        assertThrows(NullPointerException.class,
                () -> new TabStop(null, TabAlignment.RIGHT));
        assertThrows(NullPointerException.class,
                () -> new TabStop(BigInteger.ONE, null));
    }

    @Test
    @DisplayName("equals и hashCode учитывают позицию и выравнивание")
    void shouldCompareByValues() {
        TabStop first = new TabStop(BigInteger.valueOf(9350), TabAlignment.RIGHT);
        TabStop same = new TabStop(BigInteger.valueOf(9350), TabAlignment.RIGHT);
        TabStop different = new TabStop(BigInteger.valueOf(9350), TabAlignment.LEFT);

        assertEquals(first, same);
        assertEquals(first.hashCode(), same.hashCode());
        assertNotEquals(first, different);
    }

    @Test
    @DisplayName("toString содержит позицию и выравнивание")
    void toStringContainsValues() {
        String text = new TabStop(BigInteger.valueOf(9350), TabAlignment.RIGHT)
                .toString();

        assertEquals(true, text.contains("9350"));
        assertEquals(true, text.contains("RIGHT"));
    }
}