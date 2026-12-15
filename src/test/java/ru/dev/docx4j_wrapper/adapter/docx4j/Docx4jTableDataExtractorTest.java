package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.util.List;

import org.docx4j.openpackaging.exceptions.Docx4JException;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.TcPr;
import org.docx4j.wml.TcPrInner;
import org.docx4j.wml.Text;
import org.docx4j.wml.Tr;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.table.TableData;
import ru.dev.docx4j_wrapper.table.TableCell;

@DisplayName("Docx4jTableDataExtractor")
class Docx4jTableDataExtractorTest {

    private static final ObjectFactory F = new ObjectFactory();
    private WordprocessingMLPackage pkg;

    @BeforeEach
    void setUp() throws Docx4JException {
        pkg = WordprocessingMLPackage.createPackage();
    }

    private Tc makeCell(String... texts) {
        Tc tc = F.createTc();
        for (String s : texts) {
            P p = F.createP();
            R r = F.createR();
            Text txt = F.createText();
            txt.setValue(s);
            r.getContent().add(txt);
            p.getContent().add(r);
            tc.getContent().add(p);
        }
        return tc;
    }

    private Tbl addTable(Tr... rows) {
        Tbl t = F.createTbl();
        pkg.getMainDocumentPart().getContent().add(t);
        for (Tr row : rows) {
            t.getContent().add(row);
        }
        return t;
    }

    private Tr row(Tc... cells) {
        Tr tr = F.createTr();
        for (Tc c : cells) {
            tr.getContent().add(c);
        }
        return tr;
    }

    @Test
    @DisplayName("Обычная таблица: строки, ячейки и текст")
    void shouldExtractSimpleTable() {
        Tbl t = addTable(row(makeCell("A"), makeCell("B")),
                row(makeCell("C"), makeCell("D")));
        TableData data = Docx4jTableDataExtractor.extract(t);

        assertEquals(2, data.getRowCount());
        assertEquals(2, data.getColumnCount());
        assertEquals("A", data.getCells().get(0).getText());
        assertEquals("D", data.getCells().get(3).getText());
    }

    @Test
    @DisplayName("Несколько параграфов в ячейке склеиваются через \\n")
    void shouldJoinParagraphs() {
        Tbl t = addTable(row(makeCell("first", "second")));
        TableData data = Docx4jTableDataExtractor.extract(t);
        assertEquals("first\nsecond", data.getCells().get(0).getText());
    }

    @Test
    @DisplayName("gridSpan задаёт colSpan")
    void shouldExtractGridSpan() {
        Tc wide = makeCell("Wide");
        TcPr tcPr = F.createTcPr();
        TcPrInner.GridSpan gs = F.createTcPrInnerGridSpan();
        gs.setVal(BigInteger.valueOf(2));
        tcPr.setGridSpan(gs);
        wide.setTcPr(tcPr);
        Tbl t = addTable(row(wide, makeCell("B")));

        TableData data = Docx4jTableDataExtractor.extract(t);
        assertEquals(3, data.getColumnCount());
        assertEquals(2, data.getCells().get(0).getColSpan());
        assertEquals(2, data.getCells().get(1).getColIndex());
    }

    @Test
    @DisplayName("vMerge restart и continue распознаются")
    void shouldExtractVMerge() {
        Tc start = makeCell("Merged");
        TcPr startPr = F.createTcPr();
        TcPrInner.VMerge vmStart = F.createTcPrInnerVMerge();
        vmStart.setVal("restart");
        startPr.setVMerge(vmStart);
        start.setTcPr(startPr);

        Tc cont = makeCell();
        TcPr contPr = F.createTcPr();
        TcPrInner.VMerge vmCont = F.createTcPrInnerVMerge();
        vmCont.setVal("continue");
        contPr.setVMerge(vmCont);
        cont.setTcPr(contPr);

        Tbl t = addTable(row(start), row(cont));
        TableData data = Docx4jTableDataExtractor.extract(t);
        List<TableCell> cells = data.getCells();
        assertTrue(cells.get(0).isVMergeStart());
        assertTrue(cells.get(1).isVMergeContinue());
    }

    @Test
    @DisplayName("Пустая ячейка даёт null-текст")
    void shouldExtractEmptyCellAsNull() {
        Tbl t = addTable(row(makeCell(), makeCell("X")));
        TableData data = Docx4jTableDataExtractor.extract(t);
        assertNull(data.getCells().get(0).getText());
        assertEquals("X", data.getCells().get(1).getText());
    }

    @Test
    @DisplayName("Исходная таблица не изменяется")
    void shouldNotMutateSource() {
        Tbl t = addTable(row(makeCell("Keep")));
        int before = t.getContent().size();
        Docx4jTableDataExtractor.extract(t);
        assertEquals(before, t.getContent().size());
        assertEquals("Keep", data0Text(t));
    }

    private String data0Text(Tbl t) {
        Tr tr = (Tr) t.getContent().get(0);
        Tc tc = (Tc) tr.getContent().get(0);
        P p = (P) tc.getContent().get(0);
        R r = (R) p.getContent().get(0);
        return ((Text) r.getContent().get(0)).getValue();
    }

    @Test
    @DisplayName("null-таблица — NullPointerException")
    void shouldRejectNull() {
        assertThrows(NullPointerException.class,
                () -> Docx4jTableDataExtractor.extract(null));
    }
}