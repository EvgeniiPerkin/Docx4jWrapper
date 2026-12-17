package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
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
import org.docx4j.wml.CTSimpleField;
import org.docx4j.wml.FldChar;
import org.docx4j.wml.Id;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.SdtBlock;
import org.docx4j.wml.CTSdtContentRun;
import org.docx4j.wml.SdtContentBlock;
import org.docx4j.wml.SdtPr;
import org.docx4j.wml.STFldCharType;
import org.docx4j.wml.SdtRun;
import org.docx4j.wml.Tag;
import org.docx4j.wml.Text;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTextReplacer;
import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;
import ru.dev.docx4j_wrapper.template.FormattedValue;
import ru.dev.docx4j_wrapper.template.TemplateReplacements;

/**
 * Тесты замены плейсхолдеров внутри {@code w:sdt} (SdtRun и SdtBlock).
 *
 * <p>Контракт: sdtContent обходится рекурсивно; SdtRun и SdtBlock не
 * пересоздаются; sdtPr, id, tag, alias остаются неизменными; границы
 * сегментов сохраняются — плейсхолдер не пересекает границу SDT.</p>
 */
@DisplayName("Docx4jTextReplacer: w:sdt")
class Docx4jTextReplacerSdtTest {

    private final ObjectFactory F = new ObjectFactory();
    private WordprocessingMLPackage pkg;

    @BeforeEach
    void setUp() throws Exception {
        pkg = WordprocessingMLPackage.createPackage();
    }

    private R run(String text) {
        R r = F.createR();
        Text t = F.createText();
        t.setValue(text);
        r.getContent().add(t);
        return r;
    }

    private SdtRun sdtRun(long idVal, String tagVal, Object... runs) {
        SdtRun s = F.createSdtRun();
        SdtPr pr = F.createSdtPr();
        Id id = new Id();
        id.setVal(BigInteger.valueOf(idVal));
        pr.setId(id);
        if (tagVal != null) {
            Tag tag = new Tag();
            tag.setVal(tagVal);
            pr.setTag(tag);
        }
        s.setSdtPr(pr);
        CTSdtContentRun content = new CTSdtContentRun();
        for (Object o : runs) {
            content.getContent().add(o);
        }
        s.setSdtContent(content);
        return s;
    }

    private SdtBlock sdtBlock(long idVal, Object... blockContent) {
        SdtBlock s = F.createSdtBlock();
        SdtPr pr = F.createSdtPr();
        Id id = new Id();
        id.setVal(BigInteger.valueOf(idVal));
        pr.setId(id);
        s.setSdtPr(pr);
        SdtContentBlock content = new SdtContentBlock();
        for (Object o : blockContent) {
            content.getContent().add(o);
        }
        s.setSdtContent(content);
        return s;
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
        pkg.getMainDocumentPart().getContent().add(p);
        return p;
    }

    private String paragraphText(P p) {
        StringBuilder sb = new StringBuilder();
        appendText(p.getContent(), sb);
        return sb.toString();
    }

    private String paragraphText(SdtBlock s) {
        StringBuilder sb = new StringBuilder();
        appendText(((SdtContentBlock) s.getSdtContent()).getContent(), sb);
        return sb.toString();
    }

    private String paragraphText(SdtRun s) {
        StringBuilder sb = new StringBuilder();
        appendText(s.getSdtContent().getContent(), sb);
        return sb.toString();
    }

    private void appendText(List<Object> content, StringBuilder sb) {
        for (Object o : content) {
            Object u = o instanceof jakarta.xml.bind.JAXBElement<?> je
                    ? je.getValue() : o;
            if (u instanceof R r) {
                appendText(r.getContent(), sb);
            } else if (u instanceof P p2) {
                appendText(p2.getContent(), sb);
            } else if (u instanceof P.Hyperlink h) {
                appendText(h.getContent(), sb);
            } else if (u instanceof CTSimpleField f) {
                appendText(f.getContent(), sb);
            } else if (u instanceof SdtRun s) {
                appendText(s.getSdtContent().getContent(), sb);
            } else if (u instanceof SdtBlock s) {
                appendText(s.getSdtContent().getContent(), sb);
            } else if (u instanceof Text t) {
                sb.append(t.getValue());
            }
        }
    }

    @Nested
    @DisplayName("замена внутри SdtRun")
    class SdtRunReplacement {

        @Test
        @DisplayName("обычная замена внутри SdtRun")
        void plainReplacementInsideSdtRun() {
            P p = paragraph("до ", sdtRun(1, "t", run("значение {{x}}")), " после");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "ЗАМЕНА"))).replace();

            assertEquals(1, count);
            assertEquals("до значение ЗАМЕНА после", paragraphText(p));
        }

        @Test
        @DisplayName("форматированная замена: run вставляется в sdtContent, а не в абзац")
        void formattedReplacementInsideSdtRun() {
            SdtRun s = sdtRun(2, "t", run("итог: {{num}}"));
            paragraph(s);

            var style = new TextStyleBuilder().bold().build();
            Map<String, FormattedValue> values = new LinkedHashMap<>();
            values.put("num", new FormattedValue("42", style));

            int count = new Docx4jTextReplacer(pkg,
                    TemplateReplacements.ofFormatted(values)).replace();

            assertEquals(1, count);
            assertEquals("итог: 42", paragraphText(s));

            // Styled-run должен остаться внутри sdtContent исходного SdtRun
            boolean styledInside = false;
            for (Object child : s.getSdtContent().getContent()) {
                Object u = child instanceof jakarta.xml.bind.JAXBElement<?> je
                        ? je.getValue() : child;
                if (u instanceof R r && r.getRPr() != null
                        && r.getRPr().getB() != null) {
                    styledInside = true;
                }
            }
            assertTrue(styledInside,
                    "Styled-run должен вставляться внутрь sdtContent");
        }

        @Test
        @DisplayName("плейсхолдер, разбитый на несколько R внутри SdtRun")
        void splitPlaceholderInsideSdtRun() {
            SdtRun s = sdtRun(3, null, run("число {{va"), run("lue}} здесь"));
            paragraph(s);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("value", "7"))).replace();

            assertEquals(1, count);
            assertEquals("число 7 здесь", paragraphText(s));
        }
    }

    @Nested
    @DisplayName("замена внутри SdtBlock")
    class SdtBlockReplacement {

        @Test
        @DisplayName("замена внутри SdtBlock с абзацем")
        void replacementInsideSdtBlock() {
            P p2 = F.createP();
            p2.getContent().add(run("блочный {{y}}"));
            SdtBlock s = sdtBlock(4, p2);
            pkg.getMainDocumentPart().getContent().add(s);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("y", "ЗАМЕНА"))).replace();

            assertEquals(1, count);
            assertEquals("блочный ЗАМЕНА", paragraphText(s));
        }
    }

    @Nested
    @DisplayName("сохранность структуры SDT")
    class ContainerPreservation {

        @Test
        @DisplayName("sdtPr, id и tag остаются неизменными")
        void metadataPreserved() {
            SdtRun s = sdtRun(42, "tag1", run("{{x}}"));
            paragraph(s);

            new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "замена"))).replace();

            assertEquals(BigInteger.valueOf(42), s.getSdtPr().getId().getVal());
            assertEquals("tag1", s.getSdtPr().getTag().getVal());
        }

        @Test
        @DisplayName("объект SdtRun не пересоздаётся")
        void sdtRunNotRecreated() {
            SdtRun s = sdtRun(5, null, run("{{x}}"));
            paragraph(s);

            new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "замена"))).replace();

            P p = (P) pkg.getMainDocumentPart().getContent().get(0);
            Object child = p.getContent().get(0);
            Object u = child instanceof jakarta.xml.bind.JAXBElement<?> je
                    ? je.getValue() : child;
            assertSame(s, u, "Объект SdtRun должен остаться тем же");
        }

        @Test
        @DisplayName("вложенные SDT: плейсхолдер в каждом заменяется независимо")
        void multiplePlaceholdersInNestedSdts() {
            SdtRun inner1 = sdtRun(6, null, run("{{a}}"));
            SdtRun inner2 = sdtRun(7, null, run("{{b}}"));
            SdtRun outer = sdtRun(8, null, run("start "), inner1, run(" mid "), inner2);
            paragraph(outer);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("a", "X", "b", "Y"))).replace();

            assertEquals(2, count);
            assertEquals("start X mid Y", paragraphText(outer));
        }

        @Test
        @DisplayName("форматированная замена во вложенном SdtRun остаётся в его sdtContent")
        void formattedReplacementInNestedSdtRun() {
            SdtRun inner = sdtRun(9, null, run("{{n}}"));
            SdtRun outer = sdtRun(10, null, run("outer "), inner);
            paragraph(outer);

            var style = new TextStyleBuilder().italic().build();
            Map<String, FormattedValue> values = new LinkedHashMap<>();
            values.put("n", new FormattedValue("99", style));

            int count = new Docx4jTextReplacer(pkg,
                    TemplateReplacements.ofFormatted(values)).replace();

            assertEquals(1, count);
            assertEquals("outer 99", paragraphText(outer));

            boolean styledInsideInner = false;
            for (Object child : inner.getSdtContent().getContent()) {
                Object u = child instanceof jakarta.xml.bind.JAXBElement<?> je
                        ? je.getValue() : child;
                if (u instanceof R r && r.getRPr() != null
                        && r.getRPr().getI() != null) {
                    styledInsideInner = true;
                }
            }
            assertTrue(styledInsideInner,
                    "Styled-run должен остаться в sdtContent вложенного SdtRun");
        }

        @Test
        @DisplayName("граница SDT: плейсхолдер на границе не собирается из текста внутри и снаружи")
        void boundaryPlaceholderNotMatched() {
            P p = paragraph("текст {{sd", sdtRun(11, null, run("t}} конец")));

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("sdt", "ЗАМЕНА"))).replace();

            assertEquals(0, count);
            assertEquals("текст {{sdt}} конец", paragraphText(p));
        }

        @Test
        @DisplayName("сложные поля (fldChar/instrText) внутри SDT по-прежнему исключаются")
        void fieldRunsInsideSdtStillExcluded() {
            SdtRun s = sdtRun(12, null);
            R fieldRun = F.createR();
            FldChar fc = F.createFldChar();
            fc.setFldCharType(STFldCharType.SEPARATE);
            fieldRun.getContent().add(fc);
            s.getSdtContent().getContent().add(fieldRun);
            s.getSdtContent().getContent().add(run("видимый {{x}}"));
            paragraph(s);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "ЗАМЕНА"))).replace();

            assertEquals(1, count);
            assertEquals("видимый ЗАМЕНА", paragraphText(s));
        }
    }

    @Test
    @DisplayName("round-trip: SdtRun и SdtBlock с заменой сохраняются в DOCX")
    void roundTrip() throws Exception {
        SdtRun sRun = sdtRun(100, "tagR", run("строка {{a}}"));
        paragraph("до ", sRun);
        P blockP = F.createP();
        blockP.getContent().add(run("блок {{b}}"));
        SdtBlock sBlock = sdtBlock(101, blockP);
        pkg.getMainDocumentPart().getContent().add(sBlock);

        Map<String, String> values = new LinkedHashMap<>();
        values.put("a", "X");
        values.put("b", "Y");
        new Docx4jTextReplacer(pkg, new TemplateReplacements(values)).replace();

        File out = new File("target/test-docs/sdt-roundtrip.docx");
        out.getParentFile().mkdirs();
        pkg.save(out);

        WordprocessingMLPackage reopened = WordprocessingMLPackage.load(out);
        boolean runFound = false;
        boolean blockFound = false;
        for (Object content : reopened.getMainDocumentPart().getContent()) {
            Object u = content instanceof jakarta.xml.bind.JAXBElement<?> je
                    ? je.getValue() : content;
            if (u instanceof P p) {
                for (Object child : p.getContent()) {
                    Object cu = child instanceof jakarta.xml.bind.JAXBElement<?> je
                            ? je.getValue() : child;
                    if (cu instanceof SdtRun sr) {
                        runFound = true;
                        assertEquals(BigInteger.valueOf(100),
                                sr.getSdtPr().getId().getVal());
                        assertEquals("tagR", sr.getSdtPr().getTag().getVal());
                    }
                }
            } else if (u instanceof SdtBlock sb) {
                blockFound = true;
                assertEquals(BigInteger.valueOf(101),
                        sb.getSdtPr().getId().getVal());
                assertEquals("блок Y", paragraphText(sb));
            }
        }
        assertTrue(runFound, "SdtRun должен сохраниться в структуре");
        assertTrue(blockFound, "SdtBlock должен сохраниться в структуре");
    }
}