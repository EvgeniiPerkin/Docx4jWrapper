package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import org.docx4j.openpackaging.exceptions.Docx4JException;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.wml.FldChar;
import org.docx4j.wml.STFldCharType;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Text;
import org.docx4j.wml.Tr;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.template.TemplateReplacements;

@DisplayName("Docx4jTextReplacer")
class Docx4jTextReplacerTest {

    private static final ObjectFactory F = new ObjectFactory();

    private WordprocessingMLPackage pkg;

    @BeforeEach
    void setUp() throws Docx4JException {
        pkg = WordprocessingMLPackage.createPackage();
    }

    // --- хелперы ---------------------------------------------------------

    private P paragraph(String... runTexts) {
        P p = F.createP();
        for (String t : runTexts) {
            R r = F.createR();
            Text text = F.createText();
            text.setValue(t);
            r.getContent().add(text);
            p.getContent().add(r);
        }
        pkg.getMainDocumentPart().getContent().add(p);
        return p;
    }

    private P cellParagraph(Tbl table, int row, int cell, String... runTexts) {
        Tr tr = F.createTr();
        table.getContent().add(tr);
        Tc tc = F.createTc();
        tr.getContent().add(tc);
        P p = F.createP();
        tc.getContent().add(p);
        for (String t : runTexts) {
            R r = F.createR();
            Text text = F.createText();
            text.setValue(t);
            r.getContent().add(text);
            p.getContent().add(r);
        }
        return p;
    }

    private String paragraphText(P p) {
        StringBuilder sb = new StringBuilder();
        for (Object o : p.getContent()) {
            if (o instanceof R r) {
                for (Object c : r.getContent()) {
                    if (c instanceof Text t) {
                        sb.append(t.getValue());
                    }
                }
            }
        }
        return sb.toString();
    }

    private Docx4jTextReplacer replacer(String key, String value) {
        return new Docx4jTextReplacer(pkg,
                new TemplateReplacements(Map.of(key, value)));
    }

    // --- тесты -----------------------------------------------------------

    @Test
    @DisplayName("rejects null arguments")
    void rejectsNulls() {
        assertThrows(NullPointerException.class,
                () -> new Docx4jTextReplacer(null,
                        new TemplateReplacements(Map.of())));
        assertThrows(NullPointerException.class,
                () -> new Docx4jTextReplacer(pkg, null));
    }

    @Test
    @DisplayName("replaces placeholder in single run")
    void replacesInSingleRun() {
        P p = paragraph("Договор {{client}} от {{date}}");

        int count = replacer("client", "ООО Ромашка").replace();

        assertEquals(1, count);
        assertEquals("Договор ООО Ромашка от {{date}}", paragraphText(p));
    }

    @Test
    @DisplayName("replaces placeholder split across runs")
    void replacesSplitAcrossRuns() {
        P p = paragraph("Привет, ", "{{na", "me}}!");

        int count = replacer("name", "Мир").replace();

        assertEquals(1, count);
        assertEquals("Привет, Мир!", paragraphText(p));
    }

    @Test
    @DisplayName("keeps text before and after placeholder")
    void keepsSurroundingText() {
        P p = paragraph("Начало {{x}} Конец");

        replacer("x", "З").replace();

        assertEquals("Начало З Конец", paragraphText(p));
    }

    @Test
    @DisplayName("replaces several placeholders in one paragraph")
    void replacesSeveralPlaceholders() {
        P p = paragraph("A{{a}}B{{b}}C");

        int count = replacer("a", "1").replace();
        count += new Docx4jTextReplacer(pkg,
                new TemplateReplacements(Map.of("b", "2"))).replace();

        assertEquals(2, count);
        assertEquals("A1B2C", paragraphText(p));
    }

    @Test
    @DisplayName("does not touch paragraphs without matches")
    void doesNotTouchUnmatched() {
        P p = paragraph("Обычный текст PAGE и поле");

        int count = replacer("key", "value").replace();

        assertEquals(0, count);
        assertEquals("Обычный текст PAGE и поле", paragraphText(p));
    }

    @Test
    @DisplayName("does not touch Word fields")
    void doesNotTouchFields() {
        P p = paragraph("Страница ");
        R fieldRun = F.createR();
        FldChar fldChar = F.createFldChar();
        fldChar.setFldCharType(STFldCharType.BEGIN);
        fieldRun.getContent().add(fldChar);
        p.getContent().add(fieldRun);

        replacer("key", "value").replace();

        assertEquals("Страница ", paragraphText(p));
        assertEquals(2, p.getContent().size());
    }

    @Test
    @DisplayName("replaces placeholders in tables, including nested")
    void replacesInTables() {
        Tbl outer = F.createTbl();
        pkg.getMainDocumentPart().getContent().add(outer);
        P inCell = cellParagraph(outer, 0, 0, "Ячейка {{v}}");

        // Вложенная таблица во второй ячейке той же строки.
        Tr row = (Tr) outer.getContent().get(0);
        Tc outerCell2 = F.createTc();
        row.getContent().add(outerCell2);
        P nestedP = F.createP();
        R r = F.createR();
        Text t = F.createText();
        t.setValue("Вложено {{w}}");
        r.getContent().add(t);
        nestedP.getContent().add(r);
        Tbl nested = F.createTbl();
        Tr nestedRow = F.createTr();
        Tc nestedCell = F.createTc();
        nestedCell.getContent().add(nestedP);
        nestedRow.getContent().add(nestedCell);
        nested.getContent().add(nestedRow);
        outerCell2.getContent().add(nested);

        int count = replacer("v", "X").replace();
        count += new Docx4jTextReplacer(pkg,
                new TemplateReplacements(Map.of("w", "Y"))).replace();

        assertEquals(2, count);
        assertEquals("Ячейка X", paragraphText(inCell));
        assertEquals("Вложено Y", paragraphText(nestedP));
    }

    @Test
    @DisplayName("replaces placeholders in header and footer")
    void replacesInHeaderAndFooter() throws Docx4JException {
        Docx4jHeaderFooterPartFactory partFactory =
                new Docx4jHeaderFooterPartFactory();
        HeaderPart header = partFactory.createHeaderPart(
                new org.docx4j.openpackaging.parts.PartName("/word/header1.xml"));
        P headerP = F.createP();
        R hr = F.createR();
        Text ht = F.createText();
        ht.setValue("Шапка {{h}}");
        hr.getContent().add(ht);
        headerP.getContent().add(hr);
        header.getJaxbElement().getContent().add(headerP);
        pkg.getParts().put(header);

        FooterPart footer = partFactory.createFooterPart(
                new org.docx4j.openpackaging.parts.PartName("/word/footer1.xml"));
        P footerP = F.createP();
        R fr = F.createR();
        Text ft = F.createText();
        ft.setValue("Подвал {{f}}");
        fr.getContent().add(ft);
        footerP.getContent().add(fr);
        footer.getJaxbElement().getContent().add(footerP);
        pkg.getParts().put(footer);

        int count = replacer("h", "1").replace();
        count += new Docx4jTextReplacer(pkg,
                new TemplateReplacements(Map.of("f", "2"))).replace();

        assertEquals(2, count);
        assertEquals("Шапка 1", paragraphText(headerP));
        assertEquals("Подвал 2", paragraphText(footerP));
    }

    @Test
    @DisplayName("replaces with empty value")
    void replacesWithEmptyValue() {
        P p = paragraph("до {{x}} после");

        replacer("x", "").replace();

        assertEquals("до  после", paragraphText(p));
    }

    @Test
    @DisplayName("no changes when replacements are empty")
    void noChangesWithEmptyReplacements() {
        P p = paragraph("{{key}}");

        int count = new Docx4jTextReplacer(pkg,
                new TemplateReplacements(Map.of())).replace();

        assertEquals(0, count);
        assertEquals("{{key}}", paragraphText(p));
    }
}