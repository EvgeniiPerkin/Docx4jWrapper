package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.WordprocessingML.EndnotesPart;
import org.docx4j.openpackaging.parts.WordprocessingML.FootnotesPart;
import org.docx4j.wml.CTEndnotes;
import org.docx4j.wml.CTFootnotes;
import org.docx4j.wml.CTFtnEdn;
import org.docx4j.wml.CTSimpleField;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.SdtBlock;
import org.docx4j.wml.SdtContentBlock;
import org.docx4j.wml.SdtRun;
import org.docx4j.wml.SdtPr;
import org.docx4j.wml.Id;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Text;
import org.docx4j.wml.Tr;
import org.docx4j.wml.Tc;

import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;
import ru.dev.docx4j_wrapper.template.FormattedValue;
import ru.dev.docx4j_wrapper.template.TemplateReplacements;

/**
 * Тесты замены плейсхолдеров в сносках и концевых сносках
 * ({@code FootnotesPart}/{@code EndnotesPart}).
 *
 * <p>Контракт: содержимое каждой {@code CTFtnEdn} обходится через
 * существующий механизм (абзацы, таблицы, SDT); системные записи не
 * фильтруются; id и количество записей не изменяются.</p>
 */
@DisplayName("Docx4jTextReplacer: сноски и концевые сноски")
class Docx4jTextReplacerFootnotesTest {

    private final ObjectFactory F = new ObjectFactory();
    private WordprocessingMLPackage pkg;
    private FootnotesPart footnotesPart;
    private EndnotesPart endnotesPart;

    @BeforeEach
    void setUp() throws Exception {
        pkg = WordprocessingMLPackage.createPackage();
        footnotesPart = new FootnotesPart();
        footnotesPart.setJaxbElement(F.createCTFootnotes());
        pkg.getMainDocumentPart().addTargetPart(footnotesPart);
        endnotesPart = new EndnotesPart();
        endnotesPart.setJaxbElement(F.createCTEndnotes());
        pkg.getMainDocumentPart().addTargetPart(endnotesPart);
    }

    private R run(String text) {
        R r = F.createR();
        Text t = F.createText();
        t.setValue(text);
        r.getContent().add(t);
        return r;
    }

    private P paragraph(Object... elements) {
        P p = F.createP();
        for (Object element : elements) {
            if (element instanceof String text) {
                p.getContent().add(run(text));
            } else {
                p.getContent().add(element);
            }
        }
        return p;
    }

    private CTFtnEdn note(long id, Object... content) {
        CTFtnEdn note = new CTFtnEdn();
        note.setId(BigInteger.valueOf(id));
        for (Object o : content) {
            note.getContent().add(o);
        }
        return note;
    }

    private String noteText(CTFtnEdn note) {
        StringBuilder sb = new StringBuilder();
        appendText(note.getContent(), sb);
        return sb.toString();
    }

    private void appendText(List<Object> content, StringBuilder sb) {
        for (Object o : content) {
            Object u = o instanceof jakarta.xml.bind.JAXBElement<?> je
                    ? je.getValue() : o;
            if (u instanceof R r) {
                appendText(r.getContent(), sb);
            } else if (u instanceof P p) {
                appendText(p.getContent(), sb);
            } else if (u instanceof Tbl tbl) {
                for (Object tr : tbl.getContent()) {
                    Object tru = tr instanceof jakarta.xml.bind.JAXBElement<?> je
                            ? je.getValue() : tr;
                    if (tru instanceof Tr row) {
                        for (Object tc : row.getContent()) {
                            Object tcu = tc instanceof jakarta.xml.bind.JAXBElement<?> je
                                    ? je.getValue() : tc;
                            if (tcu instanceof Tc cell) {
                                appendText(cell.getContent(), sb);
                            }
                        }
                    }
                }
            } else if (u instanceof CTSimpleField f) {
                appendText(f.getContent(), sb);
            } else if (u instanceof SdtRun s) {
                appendText(s.getSdtContent().getContent(), sb);
            } else if (u instanceof SdtBlock s) {
                appendText(((SdtContentBlock) s.getSdtContent()).getContent(), sb);
            } else if (u instanceof Text t) {
                sb.append(t.getValue());
            }
        }
    }

    @Nested
    @DisplayName("footnotes")
    class FootnotesReplacement {

        @Test
        @DisplayName("обычная замена в сноске")
        void plainReplacement() {
            CTFtnEdn n = note(1, paragraph("текст сноски {{x}}"));
            footnotesPart.getJaxbElement().getFootnote().add(n);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "ЗАМЕНА"))).replace();

            assertEquals(1, count);
            assertEquals("текст сноски ЗАМЕНА", noteText(n));
        }

        @Test
        @DisplayName("форматированная замена в сноске")
        void formattedReplacement() {
            CTFtnEdn n = note(1, paragraph("итог: {{num}}"));
            footnotesPart.getJaxbElement().getFootnote().add(n);

            var style = new TextStyleBuilder().bold().build();
            Map<String, FormattedValue> values = new LinkedHashMap<>();
            values.put("num", new FormattedValue("42", style));

            int count = new Docx4jTextReplacer(pkg,
                    TemplateReplacements.ofFormatted(values)).replace();

            assertEquals(1, count);
            assertEquals("итог: 42", noteText(n));
        }

        @Test
        @DisplayName("плейсхолдер, разбитый на несколько R в абзаце сноски")
        void splitPlaceholder() {
            P p = F.createP();
            p.getContent().add(run("число {{va"));
            p.getContent().add(run("lue}} здесь"));
            CTFtnEdn n = note(1, p);
            footnotesPart.getJaxbElement().getFootnote().add(n);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("value", "7"))).replace();

            assertEquals(1, count);
            assertEquals("число 7 здесь", noteText(n));
        }

        @Test
        @DisplayName("таблица внутри сноски обходится")
        void tableInsideNote() {
            P cellP = F.createP();
            cellP.getContent().add(run("ячейка {{x}}"));
            Tc cell = F.createTc();
            cell.getContent().add(cellP);
            Tr row = F.createTr();
            row.getContent().add(cell);
            Tbl tbl = F.createTbl();
            tbl.getContent().add(row);
            CTFtnEdn n = note(1, paragraph("до"), tbl);
            footnotesPart.getJaxbElement().getFootnote().add(n);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "ЗАМЕНА"))).replace();

            assertEquals(1, count);
            assertEquals("доячейка ЗАМЕНА", noteText(n));
        }

        @Test
        @DisplayName("вложенные SDT внутри сноски обходятся")
        void sdtInsideNote() {
            SdtRun s = F.createSdtRun();
            SdtPr pr = F.createSdtPr();
            Id id = new Id();
            id.setVal(BigInteger.valueOf(5));
            pr.setId(id);
            s.setSdtPr(pr);
            s.setSdtContent(new org.docx4j.wml.CTSdtContentRun());
            s.getSdtContent().getContent().add(run("{{x}}"));
            CTFtnEdn n = note(1, paragraph("до ", s));
            footnotesPart.getJaxbElement().getFootnote().add(n);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "ЗАМЕНА"))).replace();

            assertEquals(1, count);
            assertEquals("до ЗАМЕНА", noteText(n));
        }

        @Test
        @DisplayName("id и количество записей не изменяются")
        void metadataPreserved() {
            footnotesPart.getJaxbElement().getFootnote().add(note(1, paragraph("a {{x}}")));
            footnotesPart.getJaxbElement().getFootnote().add(note(2, paragraph("b {{y}}")));

            new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "X", "y", "Y"))).replace();

            List<CTFtnEdn> notes = footnotesPart.getJaxbElement().getFootnote();
            assertEquals(2, notes.size());
            assertEquals(BigInteger.valueOf(1), notes.get(0).getId());
            assertEquals(BigInteger.valueOf(2), notes.get(1).getId());
        }

        @Test
        @DisplayName("граница: плейсхолдер через два абзаца сноски не совпадает")
        void boundaryBetweenParagraphs() {
            CTFtnEdn n = note(1, paragraph("начало {{x"), paragraph("y}} конец"));
            footnotesPart.getJaxbElement().getFootnote().add(n);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "ЗАМЕНА"))).replace();

            assertEquals(0, count);
            assertEquals("начало {{xy}} конец", noteText(n));
        }
    }

    @Nested
    @DisplayName("endnotes")
    class EndnotesReplacement {

        @Test
        @DisplayName("обычная замена в концевой сноске")
        void plainReplacement() {
            CTFtnEdn n = note(1, paragraph("конец {{x}}"));
            endnotesPart.getJaxbElement().getEndnote().add(n);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "ЗАМЕНА"))).replace();

            assertEquals(1, count);
            assertEquals("конец ЗАМЕНА", noteText(n));
        }

        @Test
        @DisplayName("таблица внутри концевой сноски обходится")
        void tableInsideNote() {
            P cellP = F.createP();
            cellP.getContent().add(run("ячейка {{x}}"));
            Tc cell = F.createTc();
            cell.getContent().add(cellP);
            Tr row = F.createTr();
            row.getContent().add(cell);
            Tbl tbl = F.createTbl();
            tbl.getContent().add(row);
            CTFtnEdn n = note(1, tbl);
            endnotesPart.getJaxbElement().getEndnote().add(n);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "ЗАМЕНА"))).replace();

            assertEquals(1, count);
            assertEquals("ячейка ЗАМЕНА", noteText(n));
        }
    }

    @Nested
    @DisplayName("несколько частей и повторный вызов")
    class MultiplePartsAndIdempotency {

        @Test
        @DisplayName("обработка не зависит от порядка частей: только footnotes, только endnotes")
        void partOrderIndependence() {
            CTFtnEdn fn = note(1, paragraph("футнот {{a}}"));
            footnotesPart.getJaxbElement().getFootnote().add(fn);
            CTFtnEdn en = note(2, paragraph("энднот {{b}}"));
            endnotesPart.getJaxbElement().getEndnote().add(en);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("a", "X", "b", "Y"))).replace();

            assertEquals(2, count);
            assertEquals("футнот X", noteText(fn));
            assertEquals("энднот Y", noteText(en));
        }

        @Test
        @DisplayName("второй вызов не изменяет уже заменённые сноски")
        void secondCallIsIdempotent() {
            CTFtnEdn n = note(1, paragraph("текст {{x}}"));
            footnotesPart.getJaxbElement().getFootnote().add(n);

            Docx4jTextReplacer replacer = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "ЗАМЕНА")));

            assertEquals(1, replacer.replace());
            assertEquals("текст ЗАМЕНА", noteText(n));

            int second = replacer.replace();
            assertEquals(0, second);
            assertEquals("текст ЗАМЕНА", noteText(n));
        }

        @Test
        @DisplayName("только одна из двух частей: замена работает, вторая не мешается")
        void onlyOnePartPresent() throws Exception {
            CTFtnEdn en = note(3, paragraph("только энднот {{x}}"));
            endnotesPart.getJaxbElement().getEndnote().add(en);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "ЗАМЕНА"))).replace();

            assertEquals(1, count);
            assertEquals("только энднот ЗАМЕНА", noteText(en));
            assertTrue(footnotesPart.getJaxbElement().getFootnote().isEmpty());
        }

        @Test
        @DisplayName("системная запись separator не ломает обход")
        void separatorNoteSkipped() {
            CTFtnEdn sep = new CTFtnEdn();
            sep.setId(BigInteger.valueOf(-1));
            P sepP = F.createP();
            sepP.getContent().add(F.createR());
            sep.getContent().add(sepP);
            footnotesPart.getJaxbElement().getFootnote().add(sep);
            CTFtnEdn n = note(1, paragraph("текст {{x}}"));
            footnotesPart.getJaxbElement().getFootnote().add(n);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "ЗАМЕНА"))).replace();

            assertEquals(1, count);
            assertEquals("текст ЗАМЕНА", noteText(n));
            assertFalse(sep.getContent().isEmpty());
        }
    }

    @Test
    @DisplayName("round-trip: footnotes и endnotes с заменой сохраняются в DOCX")
    void roundTrip() throws Exception {
        CTFtnEdn fn = note(1, paragraph("футнот {{a}}"));
        footnotesPart.getJaxbElement().getFootnote().add(fn);
        CTFtnEdn en = note(2, paragraph("энднот {{b}}"));
        endnotesPart.getJaxbElement().getEndnote().add(en);

        new Docx4jTextReplacer(pkg,
                new TemplateReplacements(Map.of("a", "X", "b", "Y"))).replace();

        File out = new File("target/test-docs/footnotes-roundtrip.docx");
        out.getParentFile().mkdirs();
        pkg.save(out);

        WordprocessingMLPackage reopened = WordprocessingMLPackage.load(out);
        FootnotesPart reFoot = null;
        EndnotesPart reEnd = null;
        for (Object part : reopened.getParts().getParts().values()) {
            if (part instanceof FootnotesPart fp) {
                reFoot = fp;
            } else if (part instanceof EndnotesPart ep) {
                reEnd = ep;
            }
        }
        assertTrue(reFoot != null, "FootnotesPart должен сохраниться");
        assertTrue(reEnd != null, "EndnotesPart должен сохраниться");

        List<CTFtnEdn> footNotes = reFoot.getJaxbElement().getFootnote();
        assertEquals(1, footNotes.size());
        assertEquals(BigInteger.valueOf(1), footNotes.get(0).getId());
        assertEquals("футнот X", noteText(footNotes.get(0)));

        List<CTFtnEdn> endNotes = reEnd.getJaxbElement().getEndnote();
        assertEquals(1, endNotes.size());
        assertEquals(BigInteger.valueOf(2), endNotes.get(0).getId());
        assertEquals("энднот Y", noteText(endNotes.get(0)));
    }
}