package ru.dev.docx4j_wrapper.table;

import java.util.List;
import java.util.Objects;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.Tbl;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableDataExtractor;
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
     */
    public TableData extract(TableSearchResult result) {
        Objects.requireNonNull(result, "Result must not be null");
        List<Tbl> tables = findAllTables();
        if (result.getDocumentIndex() >= tables.size()) {
            throw new IllegalStateException(
                    "Document index out of bounds: " + result.getDocumentIndex());
        }
        Tbl table = tables.get(result.getDocumentIndex());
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
     */
    public TableTransfer insertAfter(TableSearchResult result) {
        Objects.requireNonNull(result, "Result must not be null");
        requirePendingTable();
        
        List<Tbl> tables = findAllTables();
        if (result.getDocumentIndex() >= tables.size()) {
            throw new IllegalStateException(
                    "Document index out of bounds: " + result.getDocumentIndex());
        }
        Tbl reference = tables.get(result.getDocumentIndex());
        inserter.insertAfter(reference, pendingTable);
        pendingTable = null;
        return this;
    }

    private void requirePendingTable() {
        if (pendingTable == null) {
            throw new IllegalStateException(
                    "No pending table: call buildTable() first");
        }
    }

    private List<Tbl> findAllTables() {
        // TODO: рекурсивный обход для получения всех таблиц в порядке следования
        // Временно: только таблицы основного тела
        return pkg.getMainDocumentPart()
                .getJaxbElement().getBody().getContent()
                .stream()
                .filter(obj -> obj instanceof Tbl)
                .map(obj -> (Tbl) obj)
                .toList();
    }
}