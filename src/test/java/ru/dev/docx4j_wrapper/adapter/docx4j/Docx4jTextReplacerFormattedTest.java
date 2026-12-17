package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.LinkedHashMap;
import java.util.Map;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.Color;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.RPr;
import org.docx4j.wml.STVerticalAlignRun;
import org.docx4j.wml.Text;

import jakarta.xml.bind.JAXBElement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;
import ru.dev.docx4j_wrapper.settings.enums.TextVerticalAlignment;
import ru.dev.docx4j_wrapper.template.FormattedValue;
import ru.dev.docx4j_wrapper.template.TemplateReplacements;

@DisplayName("Docx4jTextReplacer — форматированные значения")
class Docx4jTextReplacerFormattedTest {

    private static final ObjectFactory F = new ObjectFactory();

    private WordprocessingMLPackage pkg;

    @BeforeEach
    void setUp() throws Exception {
        pkg = WordprocessingMLPackage.createPackage();
    }

    // --- хелперы ---------------------------------------------------------

    private P paragraph(R... runs) {
        P p = F.createP();
        for (R r : runs) {
            p.getContent().add(r);
        }
        pkg.getMainDocumentPart().getContent().add(p);
        return p;
    }

    private R run(String text, RPr rPr) {
        R r = F.createR();
        if (rPr != null) {
            r.setRPr(rPr);
        }
        Text t = F.createText();
        t.setValue(text);
        r.getContent().add(t);
        return r;
    }

    private RPr boldRPr() {
        RPr rPr = F.createRPr();
        org.docx4j.wml.BooleanDefaultTrue b = F.createBooleanDefaultTrue();
        b.setVal(true);
        rPr.setB(b);
        return rPr;
    }

    private String paragraphText(P p) {
        StringBuilder sb = new StringBuilder();
        for (Object o : p.getContent()) {
            if (o instanceof R r) {
                for (Object c : r.getContent()) {
                    Object value = c instanceof JAXBElement<?> je ? je.getValue() : c;
                    if (value instanceof Text t) {
                        sb.append(t.getValue());
                    }
                }
            }
        }
        return sb.toString();
    }

    private int replace(TemplateReplacements replacements) {
        return new Docx4jTextReplacer(pkg, replacements).replace();
    }

    private R styledRun(P p, int afterIndex) {
        return (R) p.getContent().get(afterIndex);
    }

    // --- тесты -----------------------------------------------------------

    @Nested
    @DisplayName("стиль применяется к отдельному run'у")
    class StyledRunTests {

        @Test
        @DisplayName("создаёт новый run со стилем и сохраняет соседей")
        void createsStyledRunAndKeepsNeighbours() {
            P p = paragraph(run("Договор ", null), run("{{client}}", null));

            var style = new TextStyleBuilder().bold().color("FF0000").build();
            int count = replace(TemplateReplacements.ofFormatted(
                    Map.of("client", new FormattedValue("ООО Ромашка", style))));

            assertEquals(1, count);
            assertEquals("Договор ООО Ромашка", paragraphText(p));

            // Стильный run вставляется после первого run'а плейсхолдера.
            R styled = styledRun(p, 2);
            assertNotNull(styled.getRPr());
            assertEquals("ООО Ромашка", ((Text) styled.getContent().get(0)).getValue());
            assertEquals("FF0000", styled.getRPr().getColor().getVal());
            assertNotNull(styled.getRPr().getB());
        }

        @Test
        @DisplayName("изолирует стиль от текста до и после плейсхолдера")
        void isolatesStyleFromSurroundingText() {
            P p = paragraph(run("Префикс {{x}} Суффикс", null));

            var style = new TextStyleBuilder().italic().build();
            replace(TemplateReplacements.ofFormatted(
                    Map.of("x", new FormattedValue("ЗАМЕНА", style))));

            assertEquals("Префикс ЗАМЕНА Суффикс", paragraphText(p));

            // Префиксный run не изменился и не получил стиль.
            R prefixRun = (R) p.getContent().get(0);
            assertEquals("Префикс ", ((Text) prefixRun.getContent().get(0)).getValue());
            assertNull(prefixRun.getRPr());
            assertEquals("ЗАМЕНА", ((Text) styledRun(p, 1).getContent().get(0)).getValue());
            // Суффикс живёт в отдельном run'е с исходным (пустым) rPr.
            R suffixRun = (R) p.getContent().get(2);
            assertEquals(" Суффикс", ((Text) suffixRun.getContent().get(0)).getValue());
            assertNull(suffixRun.getRPr());
        }

        @Test
        @DisplayName("не наследует w:rStyle исходного run'а")
        void doesNotInheritRStyle() {
            RPr originalRPr = F.createRPr();
            org.docx4j.wml.RStyle rStyle = F.createRStyle();
            rStyle.setVal("PlaceholderStyle");
            originalRPr.setRStyle(rStyle);
            P p = paragraph(run("{{x}}", originalRPr));

            var style = new TextStyleBuilder().bold().build();
            replace(TemplateReplacements.ofFormatted(
                    Map.of("x", new FormattedValue("V", style))));

            R styled = styledRun(p, 1);
            assertNotNull(styled.getRPr());
            assertNull(styled.getRPr().getRStyle());
            assertNotNull(styled.getRPr().getB());
        }

        @Test
        @DisplayName("применяет полный набор свойств стиля")
        void appliesFullStyleProperties() {
            P p = paragraph(run("{{x}}", null));

            var style = new TextStyleBuilder()
                    .bold()
                    .italic()
                    .fontSize(14)
                    .color("00B050")
                    .underlineType(
                            ru.dev.docx4j_wrapper.settings.enums.UnderlineType.DASH)
                    .highlight("yellow")
                    .verticalAlignment(TextVerticalAlignment.SUPERSCRIPT)
                    .build();
            replace(TemplateReplacements.ofFormatted(
                    Map.of("x", new FormattedValue("N", style))));

            RPr rPr = styledRun(p, 1).getRPr();
            assertNotNull(rPr.getB());
            assertNotNull(rPr.getI());
            assertEquals(28, rPr.getSz().getVal().intValue());
            assertEquals("00B050", rPr.getColor().getVal());
            assertEquals("yellow", rPr.getHighlight().getVal());
            assertEquals(STVerticalAlignRun.SUPERSCRIPT, rPr.getVertAlign().getVal());
        }

        @Test
        @DisplayName("ставит xml:space=preserve на w:t нового run'а")
        void setsSpacePreserve() {
            P p = paragraph(run("{{x}}", null));

            replace(TemplateReplacements.ofFormatted(
                    Map.of("x", new FormattedValue(" a ",
                            new TextStyleBuilder().bold().build()))));

            Text t = (Text) styledRun(p, 1).getContent().get(0);
            assertEquals(" a ", t.getValue());
            assertEquals("preserve", t.getSpace());
        }

        @Test
        @DisplayName("пустое форматированное значение")
        void emptyFormattedValue() {
            P p = paragraph(run("до {{x}} после", null));

            replace(TemplateReplacements.ofFormatted(
                    Map.of("x", new FormattedValue("",
                            new TextStyleBuilder().bold().build()))));

            assertEquals("до  после", paragraphText(p));
            R styled = styledRun(p, 1);
            assertEquals("", ((Text) styled.getContent().get(0)).getValue());
            assertNotNull(styled.getRPr());
        }

        @Test
        @DisplayName("пробелы в начале и конце подстановки сохраняются")
        void keepsLeadingAndTrailingSpaces() {
            P p = paragraph(run("[{{x}}]", null));

            replace(TemplateReplacements.ofFormatted(
                    Map.of("x", new FormattedValue(" значение ",
                            new TextStyleBuilder().italic().build()))));

            assertEquals("[ значение ]", paragraphText(p));
            R styled = styledRun(p, 1);
            assertEquals(" значение ",
                    ((Text) styled.getContent().get(0)).getValue());
            assertEquals("preserve",
                    ((Text) styled.getContent().get(0)).getSpace());
        }
    }

    @Nested
    @DisplayName("сохраняет прежнее поведение без стиля")
    class UnstyledTests {

        @Test
        @DisplayName("записывает в первый run без создания нового")
        void writesIntoFirstRun() {
            P p = paragraph(run("A{{x}}B", boldRPr()));

            replace(TemplateReplacements.ofFormatted(
                    Map.of("x", new FormattedValue("1"))));

            assertEquals("A1B", paragraphText(p));
            assertEquals(1, p.getContent().size());
            assertEquals("A1B", ((Text) ((R) p.getContent().get(0)).getContent().get(0)).getValue());
        }

        @Test
        @DisplayName("несколько плейсхолдеров с разными стилями")
        void severalStyledPlaceholders() {
            P p = paragraph(run("{{a}} и {{b}}", null));

            var bold = new TextStyleBuilder().bold().build();
            var italic = new TextStyleBuilder().italic().build();
            Map<String, FormattedValue> values = new LinkedHashMap<>();
            values.put("a", new FormattedValue("РАЗ", bold));
            values.put("b", new FormattedValue("ДВА", italic));
            replace(TemplateReplacements.ofFormatted(values));

            assertEquals("РАЗ и ДВА", paragraphText(p));
        }

        @Test
        @DisplayName("цепочка замен: стиль не пересчитывается")
        void chainedReplacementsKeepStyle() {
            P p = paragraph(run("{{a}}", null));

            var red = new TextStyleBuilder().color("FF0000").build();
            replace(TemplateReplacements.ofFormatted(
                    Map.of("a", new FormattedValue("{{b}}", red))));
            replace(new TemplateReplacements(Map.of("b", "итог")));

            assertEquals("итог", paragraphText(p));
            // Текст записан в run со стилем первого прохода.
            R first = (R) p.getContent().get(1);
            assertEquals("FF0000", first.getRPr().getColor().getVal());
        }

        @Test
        @DisplayName("плейсхолдер разбит между run'ами: стиль на отдельном run'е")
        void splitPlaceholderWithStyle() {
            P p = paragraph(run("Пре ", null), run("{{na", null), run("me}} суф", null));

            var style = new TextStyleBuilder().bold().build();
            replace(TemplateReplacements.ofFormatted(
                    Map.of("name", new FormattedValue("Мир", style))));

            assertEquals("Пре Мир суф", paragraphText(p));
            // Новый run со стилем, соседние run'ы без изменений.
            R prefixRun = (R) p.getContent().get(0);
            assertEquals("Пре ", ((Text) prefixRun.getContent().get(0)).getValue());
            assertNull(prefixRun.getRPr());
            assertNotNull(styledRun(p, 2).getRPr());
        }
    }

    @Test
    @DisplayName("round-trip: сохранение и повторное открытие документа")
    void saveAndReopen() throws Exception {
        paragraph(run("{{name}} ", null));
        var style = new TextStyleBuilder().bold().color("FF0000").build();
        replace(TemplateReplacements.ofFormatted(
                Map.of("name", new FormattedValue("Иван", style))));

        java.io.File out = new java.io.File("target/test-docs/stage3-formatted.docx");
        out.getParentFile().mkdirs();
        pkg.save(out);

        WordprocessingMLPackage reopened = WordprocessingMLPackage.load(out);
        P reopenedP = null;
        for (Object o : reopened.getMainDocumentPart().getJaxbElement().getContent()) {
            if (o instanceof P candidate) {
                reopenedP = candidate;
                break;
            }
        }
        assertNotNull(reopenedP);

        assertEquals("Иван ", paragraphText(reopenedP));
        R run = (R) reopenedP.getContent().get(1);
        assertNotNull(run.getRPr());
        Color color = run.getRPr().getColor();
        assertNotNull(color);
        assertEquals("FF0000", color.getVal());
    }
}