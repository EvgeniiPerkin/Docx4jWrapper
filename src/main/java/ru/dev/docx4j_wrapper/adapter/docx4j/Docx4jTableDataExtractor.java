package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.TcPr;
import org.docx4j.wml.Text;
import org.docx4j.wml.Tr;

import ru.dev.docx4j_wrapper.table.TableData;
import ru.dev.docx4j_wrapper.table.TableCell;
import ru.dev.docx4j_wrapper.table.TableRow;

/**
 * Извлекает WML-таблицу как независимую модель {@link TableData}
 * (адаптерный компонент).
 *
 * <p>Читает только исходную {@link Tbl} и не изменяет её; от
 * {@code TableSearchService} не зависит. Извлекаются: строки и ячейки в
 * исходном порядке, текст ячейки (все параграфы и runs, параграфы
 * склеиваются через {@code \n}), {@code colSpan} из {@code gridSpan} и
 * флаги вертикального объединения из {@code vMerge}
 * ({@code restart} → start, иначе → continue). {@code colIndex} ячеек
 * вычисляется с учётом горизонтальных объединений.</p>
 */
public final class Docx4jTableDataExtractor {

    private Docx4jTableDataExtractor() {
    }

    /**
     * Преобразует таблицу в неизменяемую модель.
     *
     * @param table исходная WML-таблица; обязательна
     * @return модель {@link TableData}
     * @throws NullPointerException если {@code table} — {@code null}
     */
    public static TableData extract(Tbl table) {
        Objects.requireNonNull(table, "Table must not be null");
        List<TableRow> rows = new ArrayList<>();
        int rowIndex = 0;
        for (Object rowObj : table.getContent()) {
            Object unwrapped = unwrap(rowObj);
            if (!(unwrapped instanceof Tr tr)) {
                rowIndex++;
                continue;
            }
            rows.add(extractRow(tr, rowIndex));
            rowIndex++;
        }
        return new TableData(rows);
    }

    private static TableRow extractRow(Tr tr, int rowIndex) {
        List<TableCell> cells = new ArrayList<>();
        int colIndex = 0;
        for (Object cellObj : tr.getContent()) {
            Object unwrapped = unwrap(cellObj);
            if (!(unwrapped instanceof Tc tc)) {
                continue;
            }
            cells.add(extractCell(tc, rowIndex, colIndex));
            colIndex += cells.get(cells.size() - 1).getColSpan();
        }
        return new TableRow(rowIndex, cells);
    }

    private static TableCell extractCell(Tc tc, int rowIndex, int colIndex) {
        TcPr tcPr = tc.getTcPr();
        int colSpan = 1;
        if (tcPr != null && tcPr.getGridSpan() != null) {
            BigInteger val = tcPr.getGridSpan().getVal();
            if (val != null && val.intValue() >= 1) {
                colSpan = val.intValue();
            }
        }
        boolean vMergeStart = false;
        boolean vMergeContinue = false;
        if (tcPr != null && tcPr.getVMerge() != null) {
            String val = tcPr.getVMerge().getVal();
            if ("restart".equals(val)) {
                vMergeStart = true;
            } else {
                vMergeContinue = true;
            }
        }
        return new TableCell(rowIndex, colIndex, cellText(tc), colSpan,
                vMergeStart, vMergeContinue);
    }

    /** Текст ячейки: все параграфы, склеенные через {@code \n}. */
    private static String cellText(Tc tc) {
        StringBuilder sb = new StringBuilder();
        for (Object obj : tc.getContent()) {
            Object unwrapped = unwrap(obj);
            if (unwrapped instanceof P p) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                appendRunText(sb, p);
            }
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    private static void appendRunText(StringBuilder sb, P p) {
        for (Object obj : p.getContent()) {
            Object unwrapped = unwrap(obj);
            if (unwrapped instanceof R r) {
                for (Object inner : r.getContent()) {
                    Object innerUnwrapped = unwrap(inner);
                    if (innerUnwrapped instanceof Text t
                            && t.getValue() != null) {
                        sb.append(t.getValue());
                    }
                }
            }
        }
    }

    /** Снимает JAXB-обёртку {@code JAXBElement}, если элемент обёрнут. */
    static Object unwrap(Object element) {
        return element instanceof jakarta.xml.bind.JAXBElement<?> je
                ? je.getValue() : element;
    }
}