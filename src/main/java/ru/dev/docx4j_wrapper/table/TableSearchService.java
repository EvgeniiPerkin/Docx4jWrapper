package ru.dev.docx4j_wrapper.table;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import jakarta.xml.bind.JAXBElement;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Text;
import org.docx4j.wml.Tr;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableFinder;

/**
 * Публичный сервис поиска таблиц по заголовкам.
 *
 * <p>Связывает {@link TableSearchCriteria} и {@link TableSearchResult}
 * с адаптером {@link Docx4jTableFinder}: для каждого заголовка критерия
 * находит первую подходящую таблицу (текст первой строки, нормализация,
 * регистронезависимое вхождение) и формирует её текстовый снимок —
 * все строки и ячейки таблицы. ненайденные заголовки пропускаются.</p>
 *
 * <p>{@code WordprocessingMLPackage} принимается конструктором, но не
 * раскрывается: публичные методы возвращают только {@link TableSearchResult}.
 * Документ не изменяется; результат — неизменяемый список.</p>
 *
 * <p>{@code documentIndex} — позиция таблицы в порядке обхода всех таблиц
 * документа (включая вложенные), начиная с нуля; это индекс среди таблиц
 * документа, а не индекс результата поиска.</p>
 */
public final class TableSearchService {

    private final WordprocessingMLPackage pkg;

    /**
     * Создаёт сервис поиска.
     *
     * @param pkg пакет DOCX; обязательна, только для чтения
     * @throws NullPointerException если {@code pkg} — {@code null}
     */
    public TableSearchService(WordprocessingMLPackage pkg) {
        Objects.requireNonNull(pkg, "Package must not be null");
        this.pkg = pkg;
    }

    /**
     * Ищет таблицы по заголовкам критериев.
     *
     * @param criteria критерий поиска; обязателен
     * @return неизменяемый список результатов в порядке заголовков
     *         критерия; для ненайденных заголовков результаты отсутствуют
     * @throws NullPointerException если {@code criteria} — {@code null}
     */
    public List<TableSearchResult> find(TableSearchCriteria criteria) {
        Objects.requireNonNull(criteria, "Criteria must not be null");

        Docx4jTableFinder finder = new Docx4jTableFinder(pkg);
        Map<Tbl, Integer> indexes = collectTableIndexes();

        List<TableSearchResult> results = new ArrayList<>();
        for (String heading : criteria.getHeadings()) {
            List<Tbl> found = finder.findAll(
                    new TableSearchCriteria(List.of(heading)));
            if (found.isEmpty()) {
                continue;
            }
            Tbl table = found.get(0);
            Integer index = indexes.get(table);
            results.add(TableSearchResult.searchResult(heading,
                    index == null ? -1 : index,
                    snapshot(table), table));
        }
        return List.copyOf(results);
    }

    /**
     * Обход всех таблиц документа в порядке расположения (включая
     * вложенные): {@link Tbl} → его индекс, начиная с нуля.
     * Переиспользует обход {@link Docx4jTableFinder#collectTables}.
     */
    private Map<Tbl, Integer> collectTableIndexes() {
        Map<Tbl, Integer> indexes = new IdentityHashMap<>();
        List<Tbl> tables = Docx4jTableFinder.collectTables(pkg);
        for (int i = 0; i < tables.size(); i++) {
            indexes.put(tables.get(i), i);
        }
        return indexes;
    }

    /** Рекурсивный сбор индексов таблиц. */
    private void collectIndexes(List<Object> content,
                                Map<Tbl, Integer> indexes, int[] counter) {
        for (Object element : content) {
            if (unwrap(element) instanceof Tbl table) {
                indexes.put(table, counter[0]++);
                for (Object rowElement : table.getContent()) {
                    if (unwrap(rowElement) instanceof Tr row) {
                        for (Object cellElement : row.getContent()) {
                            if (unwrap(cellElement) instanceof Tc cell) {
                                collectIndexes(cell.getContent(), indexes,
                                        counter);
                            }
                        }
                    }
                }
            }
        }
    }

    /** Текстовый снимок таблицы: все строки и ячейки. */
    private List<List<String>> snapshot(Tbl table) {
        List<List<String>> rows = new ArrayList<>();
        for (Object rowElement : table.getContent()) {
            if (unwrap(rowElement) instanceof Tr row) {
                rows.add(rowSnapshot(row));
            }
        }
        return rows;
    }

    /** Снимок одной строки: текст ячеек; вложенные таблицы ячеек
     * учитываются рекурсивно. */
    private List<String> rowSnapshot(Tr row) {
        List<String> cells = new ArrayList<>();
        for (Object cellElement : row.getContent()) {
            if (unwrap(cellElement) instanceof Tc cell) {
                cells.add(cellText(cell));
            }
        }
        return cells;
    }

    /** Текст ячейки: все абзацы и run'ы; вложенные таблицы — рекурсивно. */
    private String cellText(Tc cell) {
        StringBuilder sb = new StringBuilder();
        for (Object element : cell.getContent()) {
            Object unwrapped = unwrap(element);
            if (unwrapped instanceof P paragraph) {
                appendParagraphText(sb, paragraph);
            } else if (unwrapped instanceof Tbl nested) {
                for (Object rowElement : nested.getContent()) {
                    if (unwrap(rowElement) instanceof Tr row) {
                        for (Object cellElement : row.getContent()) {
                            if (unwrap(cellElement) instanceof Tc nestedCell) {
                                if (sb.length() > 0) {
                                    sb.append(' ');
                                }
                                sb.append(cellText(nestedCell));
                            }
                        }
                    }
                }
            }
        }
        return sb.toString();
    }

    /** Текст абзаца: все run'ы. */
    private void appendParagraphText(StringBuilder sb, P paragraph) {
        for (Object element : paragraph.getContent()) {
            if (unwrap(element) instanceof R run) {
                for (Object runElement : run.getContent()) {
                    if (unwrap(runElement) instanceof Text text
                            && text.getValue() != null) {
                        sb.append(text.getValue());
                    }
                }
            }
        }
    }

    /** Снимает JAXB-обёртку {@link JAXBElement}, если есть. */
    private static Object unwrap(Object element) {
        return element instanceof JAXBElement<?> jaxbElement
                ? jaxbElement.getValue()
                : element;
    }
}