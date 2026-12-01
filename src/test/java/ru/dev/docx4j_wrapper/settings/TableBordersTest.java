package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("TableBorders тесты")
public class TableBordersTest {

    @Test
    @DisplayName("Сохраняет переданные значения всех шести сторон")
    void shouldStoreAllValues() {
        TableBorders borders = new TableBorders(
                true, true, true, true, true, true);

        assertEquals(Boolean.TRUE, borders.getTop());
        assertEquals(Boolean.TRUE, borders.getBottom());
        assertEquals(Boolean.TRUE, borders.getLeft());
        assertEquals(Boolean.TRUE, borders.getRight());
        assertEquals(Boolean.TRUE, borders.getInsideH());
        assertEquals(Boolean.TRUE, borders.getInsideV());
    }

    @Test
    @DisplayName("Допускает null для каждой стороны независимо")
    void shouldSupportNullValues() {
        TableBorders onlyTop = new TableBorders(true, null, null, null, null, null);
        TableBorders onlyBottom = new TableBorders(null, true, null, null, null, null);
        TableBorders onlyLeft = new TableBorders(null, null, true, null, null, null);
        TableBorders onlyRight = new TableBorders(null, null, null, true, null, null);
        TableBorders onlyInsideH = new TableBorders(null, null, null, null, true, null);
        TableBorders onlyInsideV = new TableBorders(null, null, null, null, null, true);

        assertEquals(Boolean.TRUE, onlyTop.getTop());
        assertNull(onlyTop.getBottom());
        assertNull(onlyTop.getLeft());
        assertNull(onlyTop.getRight());
        assertNull(onlyTop.getInsideH());
        assertNull(onlyTop.getInsideV());

        assertEquals(Boolean.TRUE, onlyBottom.getBottom());
        assertNull(onlyBottom.getTop());
        assertNull(onlyBottom.getLeft());
        assertNull(onlyBottom.getRight());
        assertNull(onlyBottom.getInsideH());
        assertNull(onlyBottom.getInsideV());

        assertEquals(Boolean.TRUE, onlyLeft.getLeft());
        assertNull(onlyLeft.getTop());
        assertNull(onlyLeft.getBottom());
        assertNull(onlyLeft.getRight());
        assertNull(onlyLeft.getInsideH());
        assertNull(onlyLeft.getInsideV());

        assertEquals(Boolean.TRUE, onlyRight.getRight());
        assertNull(onlyRight.getTop());
        assertNull(onlyRight.getBottom());
        assertNull(onlyRight.getLeft());
        assertNull(onlyRight.getInsideH());
        assertNull(onlyRight.getInsideV());

        assertEquals(Boolean.TRUE, onlyInsideH.getInsideH());
        assertNull(onlyInsideH.getTop());
        assertNull(onlyInsideH.getBottom());
        assertNull(onlyInsideH.getLeft());
        assertNull(onlyInsideH.getRight());
        assertNull(onlyInsideH.getInsideV());

        assertEquals(Boolean.TRUE, onlyInsideV.getInsideV());
        assertNull(onlyInsideV.getTop());
        assertNull(onlyInsideV.getBottom());
        assertNull(onlyInsideV.getLeft());
        assertNull(onlyInsideV.getRight());
        assertNull(onlyInsideV.getInsideH());
    }

    @Test
    @DisplayName("Допускает явные false для каждой стороны независимо")
    void shouldSupportExplicitFalseValues() {
        TableBorders onlyTopFalse = new TableBorders(false, null, null, null, null, null);
        TableBorders onlyBottomFalse = new TableBorders(null, false, null, null, null, null);
        TableBorders onlyLeftFalse = new TableBorders(null, null, false, null, null, null);
        TableBorders onlyRightFalse = new TableBorders(null, null, null, false, null, null);
        TableBorders onlyInsideHFalse = new TableBorders(null, null, null, null, false, null);
        TableBorders onlyInsideVFalse = new TableBorders(null, null, null, null, null, false);

        assertEquals(Boolean.FALSE, onlyTopFalse.getTop());
        assertNull(onlyTopFalse.getBottom());
        assertNull(onlyTopFalse.getLeft());
        assertNull(onlyTopFalse.getRight());
        assertNull(onlyTopFalse.getInsideH());
        assertNull(onlyTopFalse.getInsideV());

        assertEquals(Boolean.FALSE, onlyBottomFalse.getBottom());
        assertNull(onlyBottomFalse.getTop());
        assertNull(onlyBottomFalse.getLeft());
        assertNull(onlyBottomFalse.getRight());
        assertNull(onlyBottomFalse.getInsideH());
        assertNull(onlyBottomFalse.getInsideV());

        assertEquals(Boolean.FALSE, onlyLeftFalse.getLeft());
        assertNull(onlyLeftFalse.getTop());
        assertNull(onlyLeftFalse.getBottom());
        assertNull(onlyLeftFalse.getRight());
        assertNull(onlyLeftFalse.getInsideH());
        assertNull(onlyLeftFalse.getInsideV());

        assertEquals(Boolean.FALSE, onlyRightFalse.getRight());
        assertNull(onlyRightFalse.getTop());
        assertNull(onlyRightFalse.getBottom());
        assertNull(onlyRightFalse.getLeft());
        assertNull(onlyRightFalse.getInsideH());
        assertNull(onlyRightFalse.getInsideV());

        assertEquals(Boolean.FALSE, onlyInsideHFalse.getInsideH());
        assertNull(onlyInsideHFalse.getTop());
        assertNull(onlyInsideHFalse.getBottom());
        assertNull(onlyInsideHFalse.getLeft());
        assertNull(onlyInsideHFalse.getRight());
        assertNull(onlyInsideHFalse.getInsideV());

        assertEquals(Boolean.FALSE, onlyInsideVFalse.getInsideV());
        assertNull(onlyInsideVFalse.getTop());
        assertNull(onlyInsideVFalse.getBottom());
        assertNull(onlyInsideVFalse.getLeft());
        assertNull(onlyInsideVFalse.getRight());
        assertNull(onlyInsideVFalse.getInsideH());
    }
}
