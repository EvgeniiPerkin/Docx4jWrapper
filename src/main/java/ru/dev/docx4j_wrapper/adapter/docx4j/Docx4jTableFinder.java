package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.xml.bind.JAXBElement;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Text;
import org.docx4j.wml.Tr;

import ru.dev.docx4j_wrapper.table.TableSearchCriteria;

/**
 * Поиск таблиц по заголовкам в загруженном DOCX (адаптерный компонент).
 *
 * <p>Обходит таблицы основного документа, включая вложенные. Для каждой
 * таблицы читается текст только <b>первой строки</b>: текст всех абзацев
 * и run'ов ({@code w:p} → {@code w:r} → {@code w:t}) её ячеек склеивается
 * в одну строку и нормализуется — CR, LF, табуляции и последовательности
 * пробелов приводятся к одному пробелу, строка обрезается по краям.
 * Сравнение нормализованного заголовка с нормализованным текстом первой
 * строки выполняется <b>без учёта регистра</b> и <b>на вхождение</b>
 * (подстрока).</p>
 *
 * <p>Для каждого заголовка находится первая подходящая таблица в порядке
 * расположения в документе; один и тот же заголовок не ищет несколько
 * таблиц, разные заголовки могут найти разные таблицы. Если таблица не
 * найдена — исключение не выбрасывается: в результат попадают только
 * найденные таблицы. Исходный документ не изменяется; возвращаются
 * исходные {@link Tbl} без копирования.</p>
 */
public final class Docx4jTableFinder {

    private final WordprocessingMLPackage pkg;

    /**
     * Создаёт искатель таблиц.
     *
     * @param pkg пакет DOCX; обязательна, только для чтения
     * @throws NullPointerException если {@code pkg} — {@code null}
     */
    public Docx4jTableFinder(WordprocessingMLPackage pkg) {
        Objects.requireNonNull(pkg, "Package must not be null");
        this.pkg = pkg;
    }

    /**
     * Находит таблицы по заголовкам критериев.
     *
     * @param criteria критерий поиска; обязателен
     * @return найденные таблицы в порядке заголовков критерия; для
     *         ненайденного заголовка результат пропускается; исходные
     *         {@link Tbl} без копирования
     * @throws NullPointerException если {@code criteria} — {@code null}
     */
    public List<Tbl> findAll(TableSearchCriteria criteria) {
        Objects.requireNonNull(criteria, "Criteria must not be null");

        List<Tbl> found = new ArrayList<>();
        for (String heading : criteria.getHeadings()) {
            Tbl table = findFirst(pkg.getMainDocumentPart().getJaxbElement()
                            .getBody().getContent(),
                    normalize(heading).toLowerCase());
            if (table != null) {
                found.add(table);
            }
        }
        return found;
    }

    /**
     * Рекурсивный обход содержимого: первая таблица, первая строка
     * которой содержит нормализованный заголовок.
     */
    private Tbl findFirst(List<Object> content, String normalizedHeading) {
        for (Object element : content) {
            if (unwrap(element) instanceof Tbl table) {
                if (firstRowContains(table, normalizedHeading)) {
                    return table;
                }
                // Вложенные таблицы — во всех строках и ячейках.
                for (Object rowElement : table.getContent()) {
                    if (unwrap(rowElement) instanceof Tr row) {
                        for (Object cellElement : row.getContent()) {
                            if (unwrap(cellElement) instanceof Tc cell) {
                                Tbl nested = findFirst(
                                        cell.getContent(), normalizedHeading);
                                if (nested != null) {
                                    return nested;
                                }
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    /**
     * {@code true}, если нормализованный текст первой строки таблицы
     * содержит нормализованный заголовок.
     */
    private boolean firstRowContains(Tbl table, String normalizedHeading) {
        for (Object rowElement : table.getContent()) {
            if (unwrap(rowElement) instanceof Tr row) {
                String rowText = normalize(rowText(row)).toLowerCase();
                return rowText.contains(normalizedHeading);
            }
        }
        return false;
    }

    /** Склеивает текст всех абзацев и run'ов ячеек строки. */
    private String rowText(Tr row) {
        StringBuilder sb = new StringBuilder();
        for (Object cellElement : row.getContent()) {
            if (unwrap(cellElement) instanceof Tc cell) {
                appendCellText(sb, cell);
            }
        }
        return sb.toString();
    }

    /** Добавляет текст всех абзацев ячейки (вложенные таблицы пропускаются —
     * они ищутся рекурсией отдельно, их текст не относится к первой строке). */
    private void appendCellText(StringBuilder sb, Tc cell) {
        for (Object element : cell.getContent()) {
            if (unwrap(element) instanceof P paragraph) {
                appendParagraphText(sb, paragraph);
            }
        }
    }

    /** Добавляет текст всех run'ов абзаца. */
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

    /**
     * Все таблицы документа в порядке обхода (обход до-вглубь,
     * включая вложенные таблицы ячеек); только основное тело,
     * headers/footers не обходятся. Документ не изменяется.
     *
     * @param pkg пакет DOCX; обязателен
     * @return список таблиц в порядке обхода
     */
    public static List<Tbl> collectTables(WordprocessingMLPackage pkg) {
        List<Tbl> tables = new ArrayList<>();
        collectTablesInto(
                pkg.getMainDocumentPart().getJaxbElement()
                        .getBody().getContent(),
                tables);
        return tables;
    }

    private static void collectTablesInto(List<Object> content,
                                          List<Tbl> tables) {
        for (Object element : content) {
            if (unwrap(element) instanceof Tbl table) {
                tables.add(table);
                for (Object rowElement : table.getContent()) {
                    if (unwrap(rowElement) instanceof Tr row) {
                        for (Object cellElement : row.getContent()) {
                            if (unwrap(cellElement) instanceof Tc cell) {
                                collectTablesInto(cell.getContent(), tables);
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Нормализация: CR, LF, табуляции и любые последовательности
     * пробелов приводятся к одному пробелу, пробелы по краям удаляются.
     */
    static String normalize(String text) {
        return text.replaceAll("\\s+", " ").trim();
    }

    /** Снимает JAXB-обёртку {@link JAXBElement}, если есть. */
    private static Object unwrap(Object element) {
        return element instanceof JAXBElement<?> jaxbElement
                ? jaxbElement.getValue()
                : element;
    }
}