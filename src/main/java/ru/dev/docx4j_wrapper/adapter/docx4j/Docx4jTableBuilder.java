package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.math.BigInteger;
import java.util.Objects;

import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.TblGrid;
import org.docx4j.wml.TblGridCol;
import org.docx4j.wml.Tc;
import org.docx4j.wml.TcPr;
import org.docx4j.wml.TcPrInner;
import org.docx4j.wml.Text;
import org.docx4j.wml.Tr;

import ru.dev.docx4j_wrapper.table.TableData;
import ru.dev.docx4j_wrapper.table.TableCell;
import ru.dev.docx4j_wrapper.table.TableRow;

/**
 * Строит WML-таблицу из модели {@link TableData} (адаптерный компонент).
 *
 * <p>Создаёт таблицу с нейтральным оформлением: границы, шрифты, заливки
 * и размеры на этом этапе не задаются. Поддерживаются текст ячеек
 * (каждый параграф — отдельный {@code P}, текст разделён {@code \n}),
 * пустые ячейки, {@code colSpan} ({@code w:gridSpan}) и вертикальное
 * объединение ({@code w:vMerge restart/continue}). Вставка таблицы в
 * документ и оформление выполняются отдельными этапами.</p>
 */
public final class Docx4jTableBuilder {

    private static final ObjectFactory F = new ObjectFactory();

    private Docx4jTableBuilder() {
    }

    /**
     * Создаёт {@link Tbl} по модели данных.
     *
     * @param data модель таблицы; обязательна
     * @return WML-таблица без привязки к документу
     * @throws NullPointerException если {@code data} — {@code null}
     */
    public static Tbl build(TableData data) {
        Objects.requireNonNull(data, "TableData must not be null");
        Tbl table = F.createTbl();
        TblGrid grid = F.createTblGrid();
        for (int i = 0; i < data.getColumnCount(); i++) {
            TblGridCol col = F.createTblGridCol();
            col.setW(BigInteger.valueOf(0));
            grid.getGridCol().add(col);
        }
        table.setTblGrid(grid);
        for (TableRow row : data.getRows()) {
            Tr tr = F.createTr();
            for (TableCell cell : row.getCells()) {
                tr.getContent().add(buildCell(cell));
            }
            table.getContent().add(tr);
        }
        return table;
    }

    private static Tc buildCell(TableCell cell) {
        Tc tc = F.createTc();
        if (cell.getColSpan() > 1 || cell.isVMergeStart()
                || cell.isVMergeContinue()) {
            TcPr tcPr = F.createTcPr();
            if (cell.getColSpan() > 1) {
                TcPrInner.GridSpan gridSpan = F.createTcPrInnerGridSpan();
                gridSpan.setVal(BigInteger.valueOf(cell.getColSpan()));
                tcPr.setGridSpan(gridSpan);
            }
            if (cell.isVMergeStart() || cell.isVMergeContinue()) {
                TcPrInner.VMerge vMerge = F.createTcPrInnerVMerge();
                vMerge.setVal(cell.isVMergeStart() ? "restart" : "continue");
                tcPr.setVMerge(vMerge);
            }
            tc.setTcPr(tcPr);
        }
        String text = cell.getText();
        String[] paragraphs = text == null
                ? new String[0] : text.split("\n", -1);
        if (paragraphs.length == 0) {
            tc.getContent().add(F.createP());
        } else {
            for (String paragraph : paragraphs) {
                tc.getContent().add(buildParagraph(paragraph));
            }
        }
        return tc;
    }

    private static P buildParagraph(String text) {
        P p = F.createP();
        if (!text.isEmpty()) {
            R r = F.createR();
            Text t = F.createText();
            t.setValue(text);
            r.getContent().add(t);
            p.getContent().add(r);
        }
        return p;
    }
}