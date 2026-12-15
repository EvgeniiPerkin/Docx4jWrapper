package ru.dev.docx4j_wrapper.table;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("TableSearchCriteria тесты")
public class TableSearchCriteriaTest {

    @Test
    @DisplayName("Сохраняет заголовки и их порядок")
    void shouldStoreHeadingsInOrder() {
        TableSearchCriteria criteria = new TableSearchCriteria(
                List.of("Заголовок 1", "Заголовок 2", "Заголовок 3"));

        assertEquals(3, criteria.size());
        assertEquals(List.of("Заголовок 1", "Заголовок 2", "Заголовок 3"),
                criteria.getHeadings());
    }

    @Test
    @DisplayName("Сохраняет порядок даже при повторяющихся заголовках")
    void shouldPreserveDuplicatesOrder() {
        TableSearchCriteria criteria = new TableSearchCriteria(
                List.of("A", "Б", "A"));

        assertEquals(List.of("A", "Б", "A"), criteria.getHeadings());
    }

    @Test
    @DisplayName("Допускает пустой список")
    void shouldAllowEmptyList() {
        TableSearchCriteria criteria = new TableSearchCriteria(List.of());

        assertEquals(0, criteria.size());
        assertTrue(criteria.getHeadings().isEmpty());
    }

    @Test
    @DisplayName("Делает defensive copy: исходный список не влияет на критерий")
    void shouldMakeDefensiveCopy() {
        List<String> source = new ArrayList<>();
        source.add("Заголовок 1");
        TableSearchCriteria criteria = new TableSearchCriteria(source);

        source.add("Заголовок 2");
        source.set(0, "Изменённый заголовок");

        assertEquals(1, criteria.size());
        assertEquals(List.of("Заголовок 1"), criteria.getHeadings());
    }

    @Test
    @DisplayName("Геттер возвращает неизменяемый список")
    void shouldReturnUnmodifiableList() {
        TableSearchCriteria criteria = new TableSearchCriteria(
                List.of("Заголовок 1"));

        assertThrows(UnsupportedOperationException.class,
                () -> criteria.getHeadings().add("Новый заголовок"));
    }

    @Test
    @DisplayName("null-список вызывает NullPointerException")
    void shouldThrowOnNullList() {
        assertThrows(NullPointerException.class,
                () -> new TableSearchCriteria(null),
                "null list should throw NullPointerException");
    }

    @Test
    @DisplayName("null-элемент в списке вызывает NullPointerException")
    void shouldThrowOnNullElement() {
        List<String> headings = new ArrayList<>();
        headings.add("Заголовок 1");
        headings.add(null);

        assertThrows(NullPointerException.class,
                () -> new TableSearchCriteria(headings),
                "null element should throw NullPointerException");
    }

    @Test
    @DisplayName("Пустая строка вызывает IllegalArgumentException")
    void shouldThrowOnEmptyString() {
        assertThrows(IllegalArgumentException.class,
                () -> new TableSearchCriteria(List.of("")),
                "empty string should throw IllegalArgumentException");
    }

    @Test
    @DisplayName("Строка из пробелов вызывает IllegalArgumentException")
    void shouldThrowOnBlankString() {
        assertThrows(IllegalArgumentException.class,
                () -> new TableSearchCriteria(List.of("Заголовок 1", "   ")),
                "blank string should throw IllegalArgumentException");
    }

    @Test
    @DisplayName("Одинаковые критерии равны")
    void shouldSupportEquality() {
        TableSearchCriteria a = new TableSearchCriteria(
                List.of("A", "Б"));
        TableSearchCriteria b = new TableSearchCriteria(
                List.of("A", "Б"));
        TableSearchCriteria c = new TableSearchCriteria(
                List.of("Б", "A"));

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
    }
}