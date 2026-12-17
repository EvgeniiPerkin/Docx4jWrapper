package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.CTSimpleField;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.RPr;
import org.docx4j.wml.Text;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTextReplacer;
import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;
import ru.dev.docx4j_wrapper.template.FormattedValue;
import ru.dev.docx4j_wrapper.template.TemplateReplacements;

/**
 * Тесты замены плейсхолдеров внутри {@code w:fldSimple}.
 *
 * <p>Контракт: instr остаётся неизменным, сам объект поля не
 * пересоздаётся, изменяется только content; styled-run получает
 * собственный RPr; границы поля не пересекаются с обычным текстом.</p>
 */
@DisplayName("Docx4jTextReplacer: w:fldSimple")
class Docx4jTextReplacerFieldSimpleTest {

    private final ObjectFactory F = new ObjectFactory();
    private WordprocessingMLPackage pkg;

    @BeforeEach
    void setUp() throws Exception {
        pkg = WordprocessingMLPackage.createPackage();
    }

    private CTSimpleField field(String instr, Object... children) {
        CTSimpleField f = F.createCTSimpleField();
        f.setInstr(instr);
        for (Object child : children) {
            if (child instanceof String text) {
                R r = F.createR();
                Text t = F.createText();
                t.setValue(text);
                r.getContent().add(t);
                f.getContent().add(r);
            } else {
                f.getContent().add(child);
            }
        }
        return f;
    }

    private P paragraph(Object... elements) {
        P p = F.createP();
        for (Object element : elements) {
            if (element instanceof String text) {
                R r = F.createR();
                Text t = F.createText();
                t.setValue(text);
                r.getContent().add(t);
                p.getContent().add(r);
            } else {
                p.getContent().add(element);
            }
        }
        pkg.getMainDocumentPart().getContent().add(p);
        return p;
    }

    private String paragraphText(P p) {
        StringBuilder sb = new StringBuilder();
        appendText(p.getContent(), sb);
        return sb.toString();
    }

    private String paragraphText(CTSimpleField f) {
        StringBuilder sb = new StringBuilder();
        appendText(f.getContent(), sb);
        return sb.toString();
    }

    private void appendText(java.util.List<Object> content, StringBuilder sb) {
        for (Object o : content) {
            Object u = o instanceof jakarta.xml.bind.JAXBElement<?> je
                    ? je.getValue() : o;
            if (u instanceof R r) {
                appendText(r.getContent(), sb);
            } else if (u instanceof P.Hyperlink h) {
                appendText(h.getContent(), sb);
            } else if (u instanceof CTSimpleField f) {
                appendText(f.getContent(), sb);
            } else if (u instanceof Text t) {
                sb.append(t.getValue());
            }
        }
    }

    @Nested
    @DisplayName("замена внутри поля")
    class Replacement {

        @Test
        @DisplayName("простая замена внутри поля")
        void plainReplacementInsideField() {
            P p = paragraph("до ", field(" PAGE ", "значение {{page}}"), " после");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("page", "1"))).replace();

            assertEquals(1, count);
            assertEquals("до значение 1 после", paragraphText(p));
        }

        @Test
        @DisplayName("форматированная замена: отдельный styled-run с собственным RPr")
        void formattedReplacementInsideField() {
            CTSimpleField f = field(" PAGE ", "итог: {{num}}");
            paragraph(f);

            var style = new TextStyleBuilder().bold().build();
            Map<String, FormattedValue> values = new LinkedHashMap<>();
            values.put("num", new FormattedValue("42", style));

            int count = new Docx4jTextReplacer(pkg,
                    TemplateReplacements.ofFormatted(values)).replace();

            assertEquals(1, count);
            assertEquals("итог: 42", paragraphText(f));

            // Styled-run вставлен внутрь content поля, со своим RPr
            R styledRun = null;
            for (Object child : f.getContent()) {
                Object u = child instanceof jakarta.xml.bind.JAXBElement<?> je
                        ? je.getValue() : child;
                if (u instanceof R r && r.getRPr() != null
                        && r.getRPr().getB() != null) {
                    styledRun = r;
                }
            }
            assertNotNull(styledRun, "Styled-run с RPr должен быть внутри поля");
        }

        @Test
        @DisplayName("split-placeholder между run'ами внутри поля")
        void splitPlaceholderInsideField() {
            P p = paragraph(field(" PAGE ", "число {{va", "lue}} здесь"));

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("value", "7"))).replace();

            assertEquals(1, count);
            assertEquals("число 7 здесь", paragraphText(p));
        }

        @Test
        @DisplayName("несколько плейсхолдеров внутри одного поля")
        void multiplePlaceholdersInsideField() {
            P p = paragraph(field(" PAGE ", "{{a}} и {{b}}"));

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("a", "X", "b", "Y"))).replace();

            assertEquals(2, count);
            assertEquals("X и Y", paragraphText(p));
        }
    }

    @Nested
    @DisplayName("сохранность структуры поля")
    class ContainerPreservation {

        @Test
        @DisplayName("instr остаётся неизменным после замены")
        void instrPreserved() {
            CTSimpleField f = field(" PAGE \\* MERGEFORMAT ", "{{x}}");
            paragraph("текст ", f);

            new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "замена"))).replace();

            assertEquals(" PAGE \\* MERGEFORMAT ", f.getInstr());
        }

        @Test
        @DisplayName("сам объект поля не пересоздаётся")
        void fieldObjectNotRecreated() {
            CTSimpleField f = field(" PAGE ", "{{x}}");
            paragraph(f);

            new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "замена"))).replace();

            P p = (P) pkg.getMainDocumentPart().getContent().get(0);
            Object child = p.getContent().get(0);
            Object u = child instanceof jakarta.xml.bind.JAXBElement<?> je
                    ? je.getValue() : child;
            assertSame(f, u, "Объект поля должен остаться тем же");
        }

        @Test
        @DisplayName("плейсхолдер на границе поля и обычного текста не заменяется")
        void boundaryPlaceholderNotMatched() {
            P p = paragraph("текст {{fi", field(" PAGE ", "eld}} конец"));

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("field", "ЗАМЕНА"))).replace();

            assertEquals(0, count);
            assertEquals("текст {{field}} конец", paragraphText(p));
        }

        @Test
        @DisplayName("вложенный fldSimple обходится, плейсхолдер внутри него заменяется")
        void nestedFieldReplaced() {
            CTSimpleField inner = field(" X ", "{{inner}}");
            CTSimpleField outer = field(" PAGE ", "снаружи ", inner, "Inside");
            paragraph(outer);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("inner", "ЗАМЕНА"))).replace();

            assertEquals(1, count);
            assertEquals("снаружи ЗАМЕНАInside", paragraphText(outer));
        }
    }

    @Test
    @DisplayName("round-trip: fldSimple с заменой сохраняется в DOCX и переоткрывается")
    void roundTrip() throws Exception {
        CTSimpleField f = field(" PAGE ", "страница {{page}}");
        paragraph("до ", f, " после");

        Map<String, String> values = new LinkedHashMap<>();
        values.put("page", "5");
        new Docx4jTextReplacer(pkg, new TemplateReplacements(values)).replace();

        File out = new File("target/test-docs/fldsimple-roundtrip.docx");
        out.getParentFile().mkdirs();
        pkg.save(out);

        WordprocessingMLPackage reopened = WordprocessingMLPackage.load(out);
        P p = null;
        for (Object content : reopened.getMainDocumentPart().getContent()) {
            if (content instanceof P candidate && !paragraphText(candidate).isEmpty()) {
                p = candidate;
                break;
            }
        }
        assertNotNull(p, "Абзац с текстом должен сохраниться в DOCX");
        assertEquals("до страница 5 после", paragraphText(p));

        boolean fieldPresent = false;
        for (Object o : p.getContent()) {
            Object u = o instanceof jakarta.xml.bind.JAXBElement<?> je ? je.getValue() : o;
            if (u instanceof CTSimpleField cf) {
                fieldPresent = true;
                assertEquals(" PAGE ", cf.getInstr());
            }
        }
        assertTrue(fieldPresent, "w:fldSimple должен сохраниться в структуре");
    }
}