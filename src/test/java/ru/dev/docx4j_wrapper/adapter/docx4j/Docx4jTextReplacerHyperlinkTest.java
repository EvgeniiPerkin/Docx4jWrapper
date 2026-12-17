package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

import org.docx4j.openpackaging.exceptions.Docx4JException;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.RPr;
import org.docx4j.wml.R;
import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;
import org.docx4j.wml.Text;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.template.FormattedValue;
import ru.dev.docx4j_wrapper.template.TemplateReplacements;

/**
 * Поддержка {@code w:hyperlink}: плейсхолдеры внутри гиперссылок
 * заменяются, границы контейнера сохраняются, свойства ссылки
 * (r:id, anchor, history) не изменяются.
 */
@DisplayName("Docx4jTextReplacer — hyperlink")
class Docx4jTextReplacerHyperlinkTest {

    private static final ObjectFactory F = new ObjectFactory();

    private WordprocessingMLPackage pkg;

    @BeforeEach
    void setUp() throws Docx4JException {
        pkg = WordprocessingMLPackage.createPackage();
    }

    // --- хелперы ---------------------------------------------------------

    /** Абзац: текст + гиперссылка с run'ами + текст; ссылка добавляется в абзац. */
    private P paragraphWithLink(String before, P.Hyperlink link, String after) {
        P p = F.createP();
        addRun(p, before);
        p.getContent().add(link);
        addRun(p, after);
        pkg.getMainDocumentPart().getContent().add(p);
        return p;
    }

    private P.Hyperlink link(String... runTexts) {
        P.Hyperlink h = F.createPHyperlink();
        for (String t : runTexts) {
            R r = F.createR();
            Text text = F.createText();
            text.setValue(t);
            r.getContent().add(text);
            h.getContent().add(r);
        }
        return h;
    }

    private void addRun(P p, String text) {
        if (text.isEmpty()) {
            return;
        }
        R r = F.createR();
        Text t = F.createText();
        t.setValue(text);
        r.getContent().add(t);
        p.getContent().add(r);
    }

    private String paragraphText(P p) {
        StringBuilder sb = new StringBuilder();
        appendText(p.getContent(), sb);
        return sb.toString();
    }

    /** Собирает текст, раскрывая JAXBElement на всех уровнях. */
    private void appendText(java.util.List<Object> content, StringBuilder sb) {
        for (Object o : content) {
            Object u = o instanceof jakarta.xml.bind.JAXBElement<?> je
                    ? je.getValue() : o;
            if (u instanceof R r) {
                appendText(r.getContent(), sb);
            } else if (u instanceof P.Hyperlink h) {
                appendText(h.getContent(), sb);
            } else if (u instanceof Text t) {
                sb.append(t.getValue());
            }
        }
    }

    // --- замена внутри гиперссылки ---------------------------------------

    @Nested
    @DisplayName("Замена")
    class Replacement {

        @Test
        @DisplayName("простая замена внутри ссылки сохраняет RPr первого run'а")
        void plainInsideLink() {
            R first = F.createR();
            RPr rPr = F.createRPr();
            org.docx4j.wml.BooleanDefaultTrue bold =
                    F.createBooleanDefaultTrue();
            bold.setVal(true);
            rPr.setB(bold);
            first.setRPr(rPr);
            Text t = F.createText();
            t.setValue("{{link}}");
            first.getContent().add(t);

            P.Hyperlink h = F.createPHyperlink();
            h.getContent().add(first);
            P p = paragraphWithLink("до ", h, " после");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("link", "ССЫЛКА"))).replace();

            assertEquals(1, count);
            assertEquals("до ССЫЛКА после", paragraphText(p));
            // RPr первого run'а сохранён
            assertSame(rPr, first.getRPr());
        }

        @Test
        @DisplayName("форматированная замена создаёт отдельный styled-run внутри ссылки")
        void formattedInsideLink() {
            P.Hyperlink h = link("{{site}}");
            P p = paragraphWithLink("сайт: ", h, "");

            Map<String, FormattedValue> values = new LinkedHashMap<>();
            values.put("site", new FormattedValue("example.com",
                    new TextStyleBuilder()
                            .color("0563C1").build()));

            int count = new Docx4jTextReplacer(pkg,
                    TemplateReplacements.ofFormatted(values)).replace();

            assertEquals(1, count);
            assertEquals("сайт: example.com", paragraphText(p));
            // Структура: контейнер Hyperlink не тронут, внутри — styled-run
            assertEquals(1, p.getContent().stream()
                    .filter(o -> o instanceof P.Hyperlink).count());
        }

        @Test
        @DisplayName("плейсхолдер, разбитый между run'ами ссылки")
        void splitAcrossLinkRuns() {
            P.Hyperlink h = link("{{te", "xt}}");
            P p = paragraphWithLink("", h, "");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("text", "ГОТОВО"))).replace();

            assertEquals(1, count);
            assertEquals("ГОТОВО", paragraphText(p));
        }

        @Test
        @DisplayName("несколько плейсхолдеров в одной ссылке")
        void severalInOneLink() {
            P.Hyperlink h = link("{{a}}-", "{{b}}");
            P p = paragraphWithLink("", h, "");

            Map<String, String> values = new LinkedHashMap<>();
            values.put("a", "1");
            values.put("b", "2");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(values)).replace();

            assertEquals(2, count);
            assertEquals("1-2", paragraphText(p));
        }
    }

    // --- сохранность контейнера ------------------------------------------

    @Nested
    @DisplayName("Сохранность контейнера")
    class ContainerPreservation {

        @Test
        @DisplayName("r:id, anchor и history гиперссылки не изменяются")
        void linkPropertiesPreserved() {
            P.Hyperlink h = link("{{target}}");
            h.setId("rId42");
            h.setAnchor("sect1");
            h.setHistory(Boolean.TRUE);

            P p = paragraphWithLink("", h, "");

            new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("target", "цель"))).replace();

            assertEquals("rId42", h.getId());
            assertEquals("sect1", h.getAnchor());
            assertEquals(Boolean.TRUE, h.isHistory());
        }

        @Test
        @DisplayName("форматирование соседнего текста не затрагивается")
        void neighbourFormattingUntouched() {
            R before = F.createR();
            RPr beforeRPr = F.createRPr();
            org.docx4j.wml.BooleanDefaultTrue italic =
                    F.createBooleanDefaultTrue();
            italic.setVal(true);
            beforeRPr.setI(italic);
            before.setRPr(beforeRPr);
            Text beforeText = F.createText();
            beforeText.setValue("курсив ");
            before.getContent().add(beforeText);

            P.Hyperlink h = link("{{x}}");
            P p = F.createP();
            p.getContent().add(before);
            p.getContent().add(h);
            pkg.getMainDocumentPart().getContent().add(p);

            new Docx4jTextReplacer(pkg,
                    TemplateReplacements.ofFormatted(Map.of("x",
                            new FormattedValue("жирный",
                                    new TextStyleBuilder()
                                            .bold().build())))).replace();

            assertSame(beforeRPr, before.getRPr());
            assertEquals("курсив жирный", paragraphText(p));
        }

        @Test
        @DisplayName("обычный текст рядом со ссылкой не затрагивается")
        void plainTextUntouched() {
            P p = paragraphWithLink("обычный {{no}} текст", link("{{y}}"), "");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("y", "внутри"))).replace();

            assertEquals(1, count);
            assertEquals("обычный {{no}} текствнутри", paragraphText(p));
        }
        @Test
        @DisplayName("плейсхолдер на границе текста и ссылки не заменяется")
        void boundaryPlaceholderNotMatched() {
            P p = paragraphWithLink("текст {{li", link("nk}} конец"), "");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("link", "ЗАМЕНА"))).replace();

            assertEquals(0, count);
            assertEquals("текст {{link}} конец", paragraphText(p));
        }
    }

    @Test
    @DisplayName("round-trip: hyperlink с заменой сохраняется в DOCX и переоткрывается")
    void roundTrip() throws Exception {
        P.Hyperlink h = link("{{site}}");
        // Внешняя relationship (как в ComplexRoundTripTest): TargetMode="External"
        org.docx4j.relationships.Relationship rel = new org.docx4j.relationships.Relationship();
        rel.setId("rIdExternal");
        rel.setType("http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink");
        rel.setTarget("https://example.com");
        rel.setTargetMode("External");
        pkg.getMainDocumentPart().getRelationshipsPart().addRelationship(rel);
        h.setId(rel.getId());
        paragraphWithLink("Перейти на ", h, " — {{reason}}");

        Map<String, String> values = new LinkedHashMap<>();
        values.put("site", "example.com");
        values.put("reason", "документация");
        new Docx4jTextReplacer(pkg, new TemplateReplacements(values)).replace();

        File out = new File("target/test-docs/hyperlink-roundtrip.docx");
        out.getParentFile().mkdirs();
        pkg.save(out);

        WordprocessingMLPackage reopened = WordprocessingMLPackage.load(out);
        P p = null;
        for (Object content : reopened.getMainDocumentPart().getContent()) {
            if (content instanceof P candidate
                    && !paragraphText(candidate).isEmpty()) {
                p = candidate;
                break;
            }
        }
        assertNotNull(p, "Абзац с текстом должен сохраниться в DOCX");
        assertEquals("Перейти на example.com — документация", paragraphText(p));
        // Гиперссылка всё ещё присутствует в структуре
        boolean linkPresent = p.getContent().stream().anyMatch(o -> {
            Object u = o instanceof jakarta.xml.bind.JAXBElement<?> je
                    ? je.getValue() : o;
            return u instanceof P.Hyperlink;
        });
        assertTrue(linkPresent, "Гиперссылка должна сохраниться в структуре");
    }
}