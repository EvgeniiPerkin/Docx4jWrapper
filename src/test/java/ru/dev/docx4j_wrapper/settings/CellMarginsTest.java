package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CellMargins тесты")
public class CellMarginsTest {

    @Test
    @DisplayName("Сохраняет переданные значения всех сторон")
    void shouldStoreAllSides() {
        CellMargins margins = new CellMargins(
                BigInteger.valueOf(100),
                BigInteger.valueOf(200),
                BigInteger.valueOf(300),
                BigInteger.valueOf(400));

        assertEquals(BigInteger.valueOf(100), margins.getTop());
        assertEquals(BigInteger.valueOf(200), margins.getRight());
        assertEquals(BigInteger.valueOf(300), margins.getBottom());
        assertEquals(BigInteger.valueOf(400), margins.getLeft());
    }

    @Test
    @DisplayName("Допускает null для каждой стороны независимо")
    void shouldAllowNullSides() {
        CellMargins onlyTop = new CellMargins(BigInteger.valueOf(100), null, null, null);
        CellMargins onlyRight = new CellMargins(null, BigInteger.valueOf(200), null, null);
        CellMargins onlyBottom = new CellMargins(null, null, BigInteger.valueOf(300), null);
        CellMargins onlyLeft = new CellMargins(null, null, null, BigInteger.valueOf(400));

        assertEquals(BigInteger.valueOf(100), onlyTop.getTop());
        assertNull(onlyTop.getRight());
        assertNull(onlyTop.getBottom());
        assertNull(onlyTop.getLeft());

        assertEquals(BigInteger.valueOf(200), onlyRight.getRight());
        assertNull(onlyRight.getTop());
        assertNull(onlyRight.getBottom());
        assertNull(onlyRight.getLeft());

        assertEquals(BigInteger.valueOf(300), onlyBottom.getBottom());
        assertNull(onlyBottom.getTop());
        assertNull(onlyBottom.getRight());
        assertNull(onlyBottom.getLeft());

        assertEquals(BigInteger.valueOf(400), onlyLeft.getLeft());
        assertNull(onlyLeft.getTop());
        assertNull(onlyLeft.getRight());
        assertNull(onlyLeft.getBottom());
    }

    @Test
    @DisplayName("Допускает все стороны null — ничего не задано")
    void shouldAllowAllNull() {
        CellMargins margins = new CellMargins(null, null, null, null);

        assertNull(margins.getTop());
        assertNull(margins.getRight());
        assertNull(margins.getBottom());
        assertNull(margins.getLeft());
    }

    @Test
    @DisplayName("Поддерживает отрицательные и нулевые значения")
    void shouldSupportZeroAndNegativeValues() {
        CellMargins margins = new CellMargins(
                BigInteger.ZERO,
                BigInteger.valueOf(-10),
                BigInteger.valueOf(-20),
                BigInteger.valueOf(-30));

        assertEquals(BigInteger.ZERO, margins.getTop());
        assertEquals(BigInteger.valueOf(-10), margins.getRight());
        assertEquals(BigInteger.valueOf(-20), margins.getBottom());
        assertEquals(BigInteger.valueOf(-30), margins.getLeft());
    }
}
