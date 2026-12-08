package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.PageNumberPosition;

@DisplayName("PageNumberPosition тесты")
public class PageNumberPositionTest {

    // =====================================================================
    // 1. Состав enum'а
    // =====================================================================

    @Test
    @DisplayName("состав enum'а — ровно 6 значений в заданном порядке")
    void shouldContainExactlySixValuesInOrder() {
        List<PageNumberPosition> expected = List.of(
                PageNumberPosition.FOOTER_LEFT,
                PageNumberPosition.FOOTER_CENTER,
                PageNumberPosition.FOOTER_RIGHT,
                PageNumberPosition.HEADER_LEFT,
                PageNumberPosition.HEADER_CENTER,
                PageNumberPosition.HEADER_RIGHT);

        assertEquals(expected, Arrays.asList(PageNumberPosition.values()));
    }
}
