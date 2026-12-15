package ru.dev.docx4j_wrapper.table;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.Tbl;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableDataExtractor;
import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableFinder;
import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableDataMapper;
import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableInserter;
import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableApplier;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.settings.TableSettings;

/**
 * Публичный фасад для работы с таблицами в DOCX-документе.
 *
 * <p>Скрывает все {@code org.docx4j.*} типы: поиск, извлечение, построение
 * и вставка таблиц выполняются через нейтральные типы библиотеки.</p>
 */
public final class TableTransfer {

    private final WordprocessingMLPackage pkg;
    private final Docx4jTableInserter inserter;
    private Tbl pendingTable;

    /**
     * Создаёт фасад для работы с документом.
     *
     * @param context контекст документа; обязателен
     * @throws NullPointerException если {@code context} — {@code null}
     */
    public TableTransfer(DocumentContext context) {
        Objects.requireNonNull(context, "Context must not be null");
        this.pkg = context.getWordPackage();
        this.inserter = new Docx4jTableInserter(pkg);
    }

    /**
     * Ищет таблицы по критериям.
     *
     * @param criteria критерии поиска; обязательны
     * @return результаты поиска; для ненайденных заголовков записи пропускаются
     * @throws NullPointerException если {@code criteria} — {@code null}
     */
    public List<TableSearchResult> find(TableSearchCriteria criteria) {
        Objects.requireNonNull(criteria, "Criteria must not be null");
        return new TableSearchService(pkg).find(criteria);
    }

    /**
     * Извлекает данные таблицы из результата поиска.
     *
     * @param result результат поиска; обязателен
     * @return извлечённые данные таблицы
     * @throws NullPointerException если {@code result} — {@code null}
     * @throws IllegalArgumentException если результат не принадлежит
     *         этому документу (индекс вне границ или снимок не совпадает)
     */
    public TableData extract(TableSearchResult result) {
        Objects.requireNonNull(result, "Result must not be null");
        Tbl table = requireOwnedTable(result);
        return Docx4jTableDataExtractor.extract(table);
    }

    /**
     * Строит таблицу из данных и настраивает оформление.
     *
     * <p>Построенная таблица сохраняется во внутреннем состоянии и будет
     * вставлена при вызове {@link #append()} или {@link #insertAfter(TableSearchResult)}.</p>
     *
     * @param data данные таблицы; обязательны
     * @param settings настройки оформления; обязательны
     * @return этот фасад для chaining
     * @throws NullPointerException если {@code data} или {@code settings} — {@code null}
     */
    public TableTransfer buildTable(TableData data, TableSettings settings) {
        Objects.requireNonNull(data, "Data must not be null");
        Objects.requireNonNull(settings, "Settings must not be null");
        
        // TableData → TableContent, затем настройка и построение Tbl
        TableContent mapped = Docx4jTableDataMapper.map(data);
        TableContent configured = new TableContent(mapped.getRows(), settings);
        this.pendingTable = new Docx4jTableApplier().apply(configured);
        return this;
    }

    /**
     * Вставляет построенную таблицу в конец документа.
     *
     * @return этот фасад для chaining
     * @throws IllegalStateException если {@link #buildTable} ещё не вызывался
     */
    public TableTransfer append() {
        requirePendingTable();
        inserter.append(pendingTable);
        pendingTable = null;
        return this;
    }

    /**
     * Вставляет построенную таблицу после указанной таблицы.
     *
     * @param result результат поиска таблицы-ориентира; обязателен
     * @return этот фасад для chaining
     * @throws NullPointerException если {@code result} — {@code null}
     * @throws IllegalStateException если {@link #buildTable} ещё не вызывался
     * @throws IllegalArgumentException если результат не принадлежит
     *         этому документу (индекс вне границ или снимок не совпадает)
     */
    public TableTransfer insertAfter(TableSearchResult result) {
        Objects.requireNonNull(result, "Result must not be null");
        requirePendingTable();
        Tbl reference = requireOwnedTable(result);
        inserter.insertAfter(reference, pendingTable);
        pendingTable = null;
        return this;
    }

    /**
     * Возвращает таблицу, которой принадлежит результат поиска.
     *
     * <p>Приоритет — внутренний токен результата (слабая ссылка на
     * конкретный экземпляр {@code Tbl}): таблица проверяется по
     * идентичности через {@link java.util.IdentityHashMap} таблиц
     * текущего документа. Если токен очищен сборщиком мусора,
     * результат считается недействительным, даже если текстовый
     * снимок совпадает. Для результатов без токена (созданных вручную
     * вне поиска) действует запасная проверка по текстовому снимку.</p>
     *
     * @param result результат поиска; обязателен
     * @return таблица документа
     * @throws IllegalArgumentException если результат не принадлежит
     *         этому документу (токен отсутствует/очищен, таблица не
     *         найдена по идентичности или снимок не совпадает)
     */
    private Tbl requireOwnedTable(TableSearchResult result) {
        List<Tbl> tables = findAllTables();
        if (result.hasToken()) {
            Tbl tokenTable = result.tokenTable();
            if (tokenTable == null) {
                // Слабая ссылка очищена — результат недействителен,
                // даже если текстовый снимок совпадает
                throw new IllegalArgumentException(
                        "Search result table reference was released");
            }
            // Проверка по идентичности экземпляра, а не по содержимому
            Map<Tbl, Boolean> present = new IdentityHashMap<>();
            for (Tbl table : tables) {
                present.put(table, Boolean.TRUE);
            }
            if (!present.containsKey(tokenTable)) {
                throw new IllegalArgumentException(
                        "Search result does not belong to this document");
            }
            if (!matchesSnapshot(tokenTable, result.getRows())) {
                throw new IllegalArgumentException(
                        "Search result snapshot does not match the table");
            }
            return tokenTable;
        }
        // Результат без токена (создан вручную вне поиска):
        // запасная проверка по индексу и снимку
        int index = result.getDocumentIndex();
        if (index < 0 || index >= tables.size()) {
            throw new IllegalArgumentException(
                    "Document index out of bounds: " + index);
        }
        Tbl table = tables.get(index);
        if (!matchesSnapshot(table, result.getRows())) {
            throw new IllegalArgumentException(
                    "Search result does not belong to this document");
        }
        return table;
    }

    /** Сверка снимка строк с текущим содержимым таблицы. */
    private boolean matchesSnapshot(Tbl table, List<List<String>> snapshot) {
        TableData actual = Docx4jTableDataExtractor.extract(table);
        List<TableRow> rows = actual.getRows();
        if (rows.size() != snapshot.size()) {
            return false;
        }
        for (int r = 0; r < rows.size(); r++) {
            List<String> actualCells = rows.get(r).getCells().stream()
                    .map(cell -> cell.getText() == null ? "" : cell.getText())
                    .toList();
            if (!actualCells.equals(snapshot.get(r))) {
                return false;
            }
        }
        return true;
    }

    private void requirePendingTable() {
        if (pendingTable == null) {
            throw new IllegalStateException(
                    "No pending table: call buildTable() first");
        }
    }

    private List<Tbl> findAllTables() {
        return Docx4jTableFinder.collectTables(pkg);
    }
}