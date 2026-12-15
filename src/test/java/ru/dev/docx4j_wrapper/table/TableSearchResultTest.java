package ru.dev.docx4j_wrapper.table;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("TableSearchResult тесты")
public class TableSearchResultTest {

    private TableSearchResult sample() {
        return new TableSearchResult("Заголовок", 2,
                List.of(List.of("A", "B"), List.of("C")));
    }

    @Test
    @DisplayName("Сохраняет заголовок, индекс и строки")
    void shouldStoreValues() {
        TableSearchResult r = sample();

        assertEquals("Заголовок", r.getRequestedHeader());
        assertEquals(2, r.getDocumentIndex());
        assertEquals(List.of(List.of("A", "B"), List.of("C")), r.getRows());
        assertEquals(2, r.rowCount());
        assertEquals(2, r.cellCount(0));
        assertEquals(1, r.cellCount(1));
    }

    @Test
    @DisplayName("Допускает пустой снимок строк")
    void shouldAllowEmptyRows() {
        TableSearchResult r = new TableSearchResult("H", 0, List.of());

        assertEquals(0, r.rowCount());
        assertTrue(r.getRows().isEmpty());
    }

    @Test
    @DisplayName("Допускает пустые ячейки")
    void shouldAllowEmptyCells() {
        TableSearchResult r = new TableSearchResult("H", 0,
                List.of(List.of("", "")));

        assertEquals(2, r.cellCount(0));
        assertEquals("", r.getRows().get(0).get(1));
    }

    @Test
    @DisplayName("Defensive copy: исходные списки не влияют на результат")
    void shouldMakeDefensiveCopyAtAllLevels() {
        List<String> row = new ArrayList<>(List.of("A"));
        List<List<String>> rows = new ArrayList<>();
        rows.add(row);
        TableSearchResult r = new TableSearchResult("H", 0, rows);

        row.add("B");
        rows.add(List.of("X"));

        assertEquals(1, r.rowCount());
        assertEquals(1, r.cellCount(0));
    }

    @Test
    @DisplayName("Геттеры возвращают неизменяемые списки")
    void shouldReturnUnmodifiableLists() {
        TableSearchResult r = sample();

        assertThrows(UnsupportedOperationException.class,
                () -> r.getRows().add(List.of("X")));
        assertThrows(UnsupportedOperationException.class,
                () -> r.getRows().get(0).add("X"));
    }

    @Test
    @DisplayName("Пустой заголовок вызывает IllegalArgumentException")
    void shouldThrowOnBlankHeader() {
        assertThrows(IllegalArgumentException.class,
                () -> new TableSearchResult("", 0, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new TableSearchResult("   ", 0, List.of()));
    }

    @Test
    @DisplayName("null-заголовок вызывает NullPointerException")
    void shouldThrowOnNullHeader() {
        assertThrows(NullPointerException.class,
                () -> new TableSearchResult(null, 0, List.of()));
    }

    @Test
    @DisplayName("Отрицательный индекс вызывает IllegalArgumentException")
    void shouldThrowOnNegativeIndex() {
        assertThrows(IllegalArgumentException.class,
                () -> new TableSearchResult("H", -1, List.of()));
    }

    @Test
    @DisplayName("null-список строк и null-строка в списке — NullPointerException")
    void shouldThrowOnNullRows() {
        assertThrows(NullPointerException.class,
                () -> new TableSearchResult("H", 0, null));
        List<List<String>> withNullRow = new ArrayList<>();
        withNullRow.add(null);
        assertThrows(NullPointerException.class,
                () -> new TableSearchResult("H", 0, withNullRow));
    }

    @Test
    @DisplayName("null-ячейка вызывает NullPointerException")
    void shouldThrowOnNullCell() {
        List<String> row = new ArrayList<>();
        row.add(null);
        assertThrows(NullPointerException.class,
                () -> new TableSearchResult("H", 0, List.of(row)));
    }

    @Test
    @DisplayName("Одинаковые результаты равны")
    void shouldSupportEquality() {
        TableSearchResult a = sample();
        TableSearchResult b = sample();

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, new TableSearchResult("Другой", 2,
                List.of(List.of("A", "B"), List.of("C"))));
    }
}