package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("BorderColor тесты")
public class BorderColorTest {

    @Test
    @DisplayName("Сохраняет переданные значения всех шести сторон")
    void shouldStoreAllValues() {
        BorderColor color = new BorderColor("FF0000", "00FF00", "0000FF", "FFFF00", "FF00FF", "00FFFF");

        assertEquals("FF0000", color.getTop());
        assertEquals("00FF00", color.getBottom());
        assertEquals("0000FF", color.getLeft());
        assertEquals("FFFF00", color.getRight());
        assertEquals("FF00FF", color.getInsideH());
        assertEquals("00FFFF", color.getInsideV());
    }

    @Test
    @DisplayName("Допускает null для каждой стороны независимо")
    void shouldSupportNullValues() {
        BorderColor onlyTop = new BorderColor("FF0000", null, null, null, null, null);
        BorderColor onlyBottom = new BorderColor(null, "00FF00", null, null, null, null);
        BorderColor onlyLeft = new BorderColor(null, null, "0000FF", null, null, null);
        BorderColor onlyRight = new BorderColor(null, null, null, "FFFF00", null, null);
        BorderColor onlyInsideH = new BorderColor(null, null, null, null, "FF00FF", null);
        BorderColor onlyInsideV = new BorderColor(null, null, null, null, null, "00FFFF");

        assertEquals("FF0000", onlyTop.getTop());
        assertNull(onlyTop.getBottom());
        assertNull(onlyTop.getLeft());
        assertNull(onlyTop.getRight());
        assertNull(onlyTop.getInsideH());
        assertNull(onlyTop.getInsideV());

        assertEquals("00FF00", onlyBottom.getBottom());
        assertNull(onlyBottom.getTop());
        assertNull(onlyBottom.getLeft());
        assertNull(onlyBottom.getRight());
        assertNull(onlyBottom.getInsideH());
        assertNull(onlyBottom.getInsideV());

        assertEquals("0000FF", onlyLeft.getLeft());
        assertNull(onlyLeft.getTop());
        assertNull(onlyLeft.getBottom());
        assertNull(onlyLeft.getRight());
        assertNull(onlyLeft.getInsideH());
        assertNull(onlyLeft.getInsideV());

        assertEquals("FFFF00", onlyRight.getRight());
        assertNull(onlyRight.getTop());
        assertNull(onlyRight.getBottom());
        assertNull(onlyRight.getLeft());
        assertNull(onlyRight.getInsideH());
        assertNull(onlyRight.getInsideV());

        assertEquals("FF00FF", onlyInsideH.getInsideH());
        assertNull(onlyInsideH.getTop());
        assertNull(onlyInsideH.getBottom());
        assertNull(onlyInsideH.getLeft());
        assertNull(onlyInsideH.getRight());
        assertNull(onlyInsideH.getInsideV());

        assertEquals("00FFFF", onlyInsideV.getInsideV());
        assertNull(onlyInsideV.getTop());
        assertNull(onlyInsideV.getBottom());
        assertNull(onlyInsideV.getLeft());
        assertNull(onlyInsideV.getRight());
        assertNull(onlyInsideV.getInsideH());
    }

    @Test
    @DisplayName("Допускает смешанные заданные и null значения")
    void shouldSupportMixedValues() {
        BorderColor color = new BorderColor("FF0000", null, "0000FF", null, null, "00FFFF");

        assertEquals("FF0000", color.getTop());
        assertNull(color.getBottom());
        assertEquals("0000FF", color.getLeft());
        assertNull(color.getRight());
        assertNull(color.getInsideH());
        assertEquals("00FFFF", color.getInsideV());
    }

    @Test
    @DisplayName("Приводит шестизначный HEX к uppercase")
    void shouldNormalizeToUpperCase() {
        BorderColor color = new BorderColor("ff0000", null, "00ff00", null, null, null);

        assertEquals("FF0000", color.getTop());
        assertEquals("00FF00", color.getLeft());
    }

    @Test
    @DisplayName("Некорректный HEX вызывает IllegalArgumentException")
    void shouldThrowOnInvalidHex() {
        assertThrows(IllegalArgumentException.class,
                () -> new BorderColor("GGGGGG", null, null, null, null, null),
                "invalid hex should throw IllegalArgumentException");
    }

    @Test
    @DisplayName("HEX неверной длины вызывает IllegalArgumentException")
    void shouldThrowOnWrongLength() {
        assertThrows(IllegalArgumentException.class,
                () -> new BorderColor(null, "FFF", null, null, null, null),
                "wrong-length hex should throw IllegalArgumentException");
    }
}
