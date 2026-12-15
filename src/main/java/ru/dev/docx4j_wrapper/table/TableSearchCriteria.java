package ru.dev.docx4j_wrapper.table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Неизменяемый критерий поиска таблиц по заголовкам.
 *
 * <p>Список текстовых заголовков, по которым выполняется поиск таблиц.
 * Каждый заголовок сопоставляется с нормализованным текстом первой строки
 * таблицы. Класс не зависит от docx4j.</p>
 *
 * <p>Ограничения:</p>
 * <ul>
 *   <li>список заголовков обязателен, {@code null}-список запрещён
 *       ({@link NullPointerException});</li>
 *   <li>{@code null}-элементы запрещены ({@link NullPointerException});</li>
 *   <li>пустые и состоящие из пробелов строки запрещены
 *       ({@link IllegalArgumentException});</li>
 *   <li>порядок заголовков сохраняется.</li>
 * </ul>
 *
 * <p>Список копируется при создании (defensive copy); геттер возвращает
 * неизменяемое представление.</p>
 */
public final class TableSearchCriteria {

    private final List<String> headings;

    /**
     * Создаёт критерий поиска из списка заголовков.
     *
     * @param headings список непустых заголовков; обязателен, копируется,
     *                 порядок сохраняется; пустой список допустим
     * @throws NullPointerException       если {@code headings} — {@code null}
     *                                    или содержит {@code null}-элемент
     * @throws IllegalArgumentException   если заголовок пуст или состоит
     *                                    только из пробелов
     */
    public TableSearchCriteria(List<String> headings) {
        Objects.requireNonNull(headings, "Headings must not be null");

        List<String> copy = new ArrayList<>(headings.size());
        for (String heading : headings) {
            Objects.requireNonNull(heading, "Heading must not be null");
            if (heading.isBlank()) {
                throw new IllegalArgumentException(
                        "Heading must not be blank");
            }
            copy.add(heading);
        }

        this.headings = Collections.unmodifiableList(copy);
    }

    /**
     * Список заголовков в исходном порядке.
     *
     * @return неизменяемый список заголовков
     */
    public List<String> getHeadings() {
        return headings;
    }

    /**
     * Количество заголовков.
     *
     * @return число заголовков
     */
    public int size() {
        return headings.size();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TableSearchCriteria other)) {
            return false;
        }
        return headings.equals(other.headings);
    }

    @Override
    public int hashCode() {
        return headings.hashCode();
    }

    @Override
    public String toString() {
        return "TableSearchCriteria" + headings;
    }
}