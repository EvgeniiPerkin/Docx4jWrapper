package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("BorderSize тесты")
public class BorderSizeTest {

    @Test
    @DisplayName("Сохраняет переданные значения всех шести сторон")
    void shouldStoreAllValues() {
        BorderSize size = new BorderSize(1.0, 2.0, 1.5, 0.5, 3.0, 2.5);

        assertEquals(1.0, size.getTop());
        assertEquals(2.0, size.getBottom());
        assertEquals(1.5, size.getLeft());
        assertEquals(0.5, size.getRight());
        assertEquals(3.0, size.getInsideH());
        assertEquals(2.5, size.getInsideV());
    }

    @Test
    @DisplayName("Допускает null для каждой стороны независимо")
    void shouldSupportNullValues() {
        BorderSize onlyTop = new BorderSize(1.0, null, null, null, null, null);
        BorderSize onlyBottom = new BorderSize(null, 2.0, null, null, null, null);
        BorderSize onlyLeft = new BorderSize(null, null, 1.5, null, null, null);
        BorderSize onlyRight = new BorderSize(null, null, null, 0.5, null, null);
        BorderSize onlyInsideH = new BorderSize(null, null, null, null, 3.0, null);
        BorderSize onlyInsideV = new BorderSize(null, null, null, null, null, 2.5);

        assertEquals(1.0, onlyTop.getTop());
        assertNull(onlyTop.getBottom());
        assertNull(onlyTop.getLeft());
        assertNull(onlyTop.getRight());
        assertNull(onlyTop.getInsideH());
        assertNull(onlyTop.getInsideV());

        assertEquals(2.0, onlyBottom.getBottom());
        assertNull(onlyBottom.getTop());
        assertNull(onlyBottom.getLeft());
        assertNull(onlyBottom.getRight());
        assertNull(onlyBottom.getInsideH());
        assertNull(onlyBottom.getInsideV());

        assertEquals(1.5, onlyLeft.getLeft());
        assertNull(onlyLeft.getTop());
        assertNull(onlyLeft.getBottom());
        assertNull(onlyLeft.getRight());
        assertNull(onlyLeft.getInsideH());
        assertNull(onlyLeft.getInsideV());

        assertEquals(0.5, onlyRight.getRight());
        assertNull(onlyRight.getTop());
        assertNull(onlyRight.getBottom());
        assertNull(onlyRight.getLeft());
        assertNull(onlyRight.getInsideH());
        assertNull(onlyRight.getInsideV());

        assertEquals(3.0, onlyInsideH.getInsideH());
        assertNull(onlyInsideH.getTop());
        assertNull(onlyInsideH.getBottom());
        assertNull(onlyInsideH.getLeft());
        assertNull(onlyInsideH.getRight());
        assertNull(onlyInsideH.getInsideV());

        assertEquals(2.5, onlyInsideV.getInsideV());
        assertNull(onlyInsideV.getTop());
        assertNull(onlyInsideV.getBottom());
        assertNull(onlyInsideV.getLeft());
        assertNull(onlyInsideV.getRight());
        assertNull(onlyInsideV.getInsideH());
    }

    @Test
    @DisplayName("Допускает смешанные заданные и null значения")
    void shouldSupportMixedValues() {
        BorderSize size = new BorderSize(1.0, null, 2.0, null, null, 0.5);

        assertEquals(1.0, size.getTop());
        assertNull(size.getBottom());
        assertEquals(2.0, size.getLeft());
        assertNull(size.getRight());
        assertNull(size.getInsideH());
        assertEquals(0.5, size.getInsideV());
    }

    @Test
    @DisplayName("Нулевая толщина вызывает IllegalArgumentException")
    void shouldThrowWhenValueIsZero() {
        assertThrows(IllegalArgumentException.class,
                () -> new BorderSize(0.0, null, null, null, null, null));
    }

    @Test
    @DisplayName("Отрицательная толщина вызывает IllegalArgumentException")
    void shouldThrowWhenValueIsNegative() {
        assertThrows(IllegalArgumentException.class,
                () -> new BorderSize(null, null, -1.0, null, null, null));
    }

    @Test
    @DisplayName("Валидация применяется к каждой стороне независимо")
    void shouldValidateEachSideIndependently() {
        assertThrows(IllegalArgumentException.class,
                () -> new BorderSize(null, null, null, null, null, 0.0));
    }

    @Test
    @DisplayName("Положительные значения и null не вызывают исключение")
    void shouldNotThrowForValidValues() {
        assertDoesNotThrow(() -> new BorderSize(1.0, null, 2.0, 0.5, null, 3.0));
    }
}
