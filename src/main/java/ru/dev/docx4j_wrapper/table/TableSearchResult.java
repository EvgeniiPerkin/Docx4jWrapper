package ru.dev.docx4j_wrapper.table;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.docx4j.wml.Tbl;

/**
 * Неизменяемый результат поиска таблицы: заголовок запроса, позиция
 * таблицы и текстовый снимок её содержимого.
 *
 * <p>Снимок {@code rows} — упрощённое текстовое представление таблицы:
 * список строк, каждая строка — список текстов ячеек. Полная WML-структура
 * и форматирование здесь не сохраняются: для переноса таблицы реализован
 * отдельный адаптерный механизм.</p>
 *
 * <p>Ограничения:</p>
 * <ul>
 *   <li>{@code requestedHeader} — непустая строка, иначе
 *       {@link IllegalArgumentException};</li>
 *   <li>{@code documentIndex} — неотрицательный ({@code >= 0}), иначе
 *       {@link IllegalArgumentException};</li>
 *   <li>{@code rows} — список строк; допустим пустой; {@code null}-строки
 *       и {@code null}-ячейки запрещены ({@link NullPointerException});
 *       ячейки могут быть пустыми строками;</li>
 * </ul>
 *
 * <p>Результаты, созданные сервисом поиска, несут внутренний токен —
 * слабую ссылку на экземпляр {@link Tbl} для проверки принадлежности
 * документу; токен недоступен через публичный API.</p>
 *
 * <p>Все списки копируются при создании (defensive copy на всех уровнях);
 * геттеры возвращают неизменяемое представление.</p>
 */
public final class TableSearchResult {

    private final String requestedHeader;
    private final int documentIndex;
    private final List<List<String>> rows;

    /**
     * Внутренний токен: слабая ссылка на конкретный экземпляр {@link Tbl},
     * найденный сервисом поиска. Публичному API недоступен.
     * {@code null} для результатов, созданных вручную вне поиска.
     */
    private WeakReference<Tbl> tableToken;
    private boolean hasToken;

    /**
     * Создаёт результат поиска таблицы.
     *
     * @param requestedHeader заголовок, по которому искали; непустая строка
     * @param documentIndex   позиция таблицы в документе, начиная с нуля;
     *                        должен быть {@code >= 0}
     * @param rows            текстовый снимок таблицы: строки и ячейки;
     *                        обязателен, копируется на всех уровнях; пустой
     *                        список допустим; пустые ячейки допустимы
     * @throws NullPointerException       если {@code rows} — {@code null},
     *                                    содержит {@code null}-строку или
     *                                    {@code null}-ячейку
     * @throws IllegalArgumentException   если {@code requestedHeader} пуст,
     *                                    {@code documentIndex < 0} или
     *                                    строка содержит {@code null}-ссылок
     */
    public TableSearchResult(String requestedHeader, int documentIndex,
                             List<List<String>> rows) {
        Objects.requireNonNull(requestedHeader,
                "Requested header must not be null");
        if (requestedHeader.isBlank()) {
            throw new IllegalArgumentException(
                    "Requested header must not be blank");
        }
        if (documentIndex < 0) {
            throw new IllegalArgumentException(
                    "Document index must not be negative");
        }
        Objects.requireNonNull(rows, "Rows must not be null");

        List<List<String>> copy = new ArrayList<>(rows.size());
        for (List<String> row : rows) {
            Objects.requireNonNull(row, "Row must not be null");
            List<String> rowCopy = new ArrayList<>(row.size());
            for (String cell : row) {
                Objects.requireNonNull(cell, "Cell must not be null");
                rowCopy.add(cell);
            }
            copy.add(Collections.unmodifiableList(rowCopy));
        }

        this.requestedHeader = requestedHeader;
        this.documentIndex = documentIndex;
        this.rows = Collections.unmodifiableList(copy);
        this.tableToken = null;
        this.hasToken = false;
    }

    /**
     * Приватный конструктор с токеном таблицы; используется только
     * пакетной фабрикой {@link #searchResult} для {@link TableSearchService}.
     */
    private TableSearchResult(String requestedHeader, int documentIndex,
                              List<List<String>> rows, Tbl table,
                              boolean hasToken) {
        this(requestedHeader, documentIndex, rows);
        this.tableToken = new WeakReference<>(Objects.requireNonNull(
                table, "Table must not be null"));
        this.hasToken = hasToken;
    }

    /**
     * Пакетная фабрика результата с токеном таблицы; используется
     * только {@link TableSearchService}.
     */
    static TableSearchResult searchResult(String requestedHeader,
                                          int documentIndex,
                                          List<List<String>> rows,
                                          Tbl table) {
        return new TableSearchResult(requestedHeader, documentIndex,
                rows, table, true);
    }

    /**
     * Был ли результат создан поиском с токеном таблицы (пакетный
     * метод). {@code true}, даже если слабая ссылка уже очищена.
     */
    boolean hasToken() {
        return hasToken;
    }

    /**
     * Возвращает таблицу из внутреннего токена или {@code null}, если
     * токен отсутствует либо ссылка очищена сборщиком мусора.
     * Пакетный метод; используется {@link TableTransfer}.
     */
    Tbl tokenTable() {
        return tableToken == null ? null : tableToken.get();
    }

    /**
     * Заголовок, по которому выполнялся поиск.
     *
     * @return исходный заголовок запроса
     */
    public String getRequestedHeader() {
        return requestedHeader;
    }

    /**
     * Позиция таблицы в документе.
     *
     * @return индекс таблицы, начиная с нуля
     */
    public int getDocumentIndex() {
        return documentIndex;
    }

    /**
     * Текстовый снимок таблицы.
     *
     * @return неизменяемый список строк; каждая строка — неизменяемый
     *         список текстов ячеек
     */
    public List<List<String>> getRows() {
        return rows;
    }

    /** Количество строк снимка. */
    public int rowCount() {
        return rows.size();
    }

    /** Количество ячеек в строке. */
    public int cellCount(int rowIndex) {
        return rows.get(rowIndex).size();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TableSearchResult other)) {
            return false;
        }
        return documentIndex == other.documentIndex
                && requestedHeader.equals(other.requestedHeader)
                && rows.equals(other.rows);
    }

    @Override
    public int hashCode() {
        return Objects.hash(requestedHeader, documentIndex, rows);
    }

    @Override
    public String toString() {
        return "TableSearchResult{header=" + requestedHeader
                + ", index=" + documentIndex
                + ", rows=" + rows.size() + "}";
    }
}