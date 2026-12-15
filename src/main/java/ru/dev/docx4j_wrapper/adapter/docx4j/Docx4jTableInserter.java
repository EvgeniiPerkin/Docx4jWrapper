package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.List;
import java.util.Objects;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.Tbl;

/**
 * Вставка таблиц в основной тело DOCX (адаптерный компонент).
 *
 * <p>Таблицы вставляются напрямую в основной документ, не копируясь.
 * Порядок существующих элементов сохраняется.</p>
 */
public final class Docx4jTableInserter {

    private final WordprocessingMLPackage pkg;

    /**
     * Создаёт инсертер таблиц.
     *
     * @param pkg пакет DOCX; обязателен
     * @throws NullPointerException если {@code pkg} — {@code null}
     */
    public Docx4jTableInserter(WordprocessingMLPackage pkg) {
        Objects.requireNonNull(pkg, "Package must not be null");
        this.pkg = pkg;
    }

    /**
     * Добавляет таблицу в конец основного тела.
     *
     * @param table таблица; обязательна
     * @throws NullPointerException если {@code table} — {@code null}
     */
    public void append(Tbl table) {
        Objects.requireNonNull(table, "Table must not be null");
        getBody().add(table);
    }

    /**
     * Вставляет таблицу после указанной таблицы-ориентира.
     * Ориентир может находиться во вложенной таблице; вставка
     * выполняется в контейнер, содержащий ориентир.
     *
     * @param reference таблица-ориентир; должна находиться в документе
     * @param newTable  вставляемая таблица; обязательна
     * @throws NullPointerException если {@code reference} или {@code newTable} — {@code null}
     * @throws IllegalArgumentException если {@code reference} не найдена в документе
     */
    public void insertAfter(Tbl reference, Tbl newTable) {
        Objects.requireNonNull(reference, "Reference must not be null");
        Objects.requireNonNull(newTable, "New table must not be null");

        List<Object> content = getBody();
        if (!insertAfterIn(content, reference, newTable)) {
            throw new IllegalArgumentException(
                    "Reference table not found in document body");
        }
    }

    /** Рекурсивный поиск ориентира и вставка после него. */
    private boolean insertAfterIn(List<Object> content, Tbl reference,
                                  Tbl newTable) {
        int index = content.indexOf(reference);
        if (index >= 0) {
            content.add(index + 1, newTable);
            return true;
        }
        for (Object element : content) {
            if (element instanceof Tbl table) {
                for (Object row : table.getContent()) {
                    if (row instanceof org.docx4j.wml.Tr tr) {
                        for (Object cell : tr.getContent()) {
                            if (cell instanceof org.docx4j.wml.Tc tc) {
                                if (insertAfterIn(tc.getContent(),
                                        reference, newTable)) {
                                    return true;
                                }
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    private List<Object> getBody() {
        return pkg.getMainDocumentPart().getJaxbElement().getBody().getContent();
    }
}