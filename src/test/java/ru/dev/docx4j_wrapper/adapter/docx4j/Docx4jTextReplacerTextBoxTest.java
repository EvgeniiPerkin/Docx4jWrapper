package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.docx4j.dml.Graphic;
import org.docx4j.dml.GraphicData;
import org.docx4j.dml.wordprocessingDrawing.Anchor;
import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.docx4j.com.microsoft.schemas.office.word.x2010.wordprocessingShape.CTTextboxInfo;
import org.docx4j.com.microsoft.schemas.office.word.x2010.wordprocessingShape.CTWordprocessingShape;
import org.docx4j.mce.AlternateContent;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.vml.CTShape;
import org.docx4j.vml.CTTextbox;
import org.docx4j.wml.CTTxbxContent;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.Pict;
import org.docx4j.wml.R;
import org.docx4j.wml.Text;

import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;
import ru.dev.docx4j_wrapper.template.FormattedValue;
import ru.dev.docx4j_wrapper.template.TemplateReplacements;

/**
 * Тесты замены плейсхолдеров внутри текстовых блоков ({@code w:txbxContent}).
 *
 * <p>Контракт: содержимое блоков обходится через существующий
 * {@code replaceParagraphs}; контейнеры не пересоздаются; каждый
 * {@code w:txbxContent} обрабатывается не более одного раза;
 * плейсхолдер не пересекает границу блока.</p>
 */
@DisplayName("Docx4jTextReplacer: w:txbxContent")
class Docx4jTextReplacerTextBoxTest {

    private final ObjectFactory F = new ObjectFactory();
    private final org.docx4j.dml.ObjectFactory DmlF = new org.docx4j.dml.ObjectFactory();
    private final org.docx4j.com.microsoft.schemas.office.word.x2010.wordprocessingShape.ObjectFactory WpsF =
            new org.docx4j.com.microsoft.schemas.office.word.x2010.wordprocessingShape.ObjectFactory();
    private final org.docx4j.mce.ObjectFactory MceF = new org.docx4j.mce.ObjectFactory();
    private final org.docx4j.vml.ObjectFactory VmlF = new org.docx4j.vml.ObjectFactory();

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

    /**
     * Создаёт текстовый блок с одним абзацем и возвращает
     * {@code CTTxbxContent}.
     */
    private CTTxbxContent txbxContent(String text) {
        CTTxbxContent txbx = F.createCTTxbxContent();
        P p = F.createP();
        p.getContent().add(run(text));
        txbx.getContent().add(p);
        return txbx;
    }

    /**
     * Цепочка DrawingML: Inline/Anchor → Graphic → GraphicData →
     * CTWordprocessingShape → CTTextboxInfo → CTTxbxContent.
     */
    private CTTxbxContent buildDmlTextBox(Object container, String text) {
        CTTxbxContent txbx = txbxContent(text);
        CTTextboxInfo info = WpsF.createCTTextboxInfo();
        info.setTxbxContent(txbx);
        CTWordprocessingShape shape = WpsF.createCTWordprocessingShape();
        shape.setTxbx(info);
        GraphicData data = DmlF.createGraphicData();
        data.getAny().add(shape);
        Graphic graphic = DmlF.createGraphic();
        graphic.setGraphicData(data);
        if (container instanceof Inline) {
            ((Inline) container).setGraphic(graphic);
        } else if (container instanceof Anchor) {
            ((Anchor) container).setGraphic(graphic);
        }
        return txbx;
    }

    /**
     * Цепочка VML: Pict → CTShape → CTTextbox → CTTxbxContent.
     */
    private CTTxbxContent buildVmlTextBox(Pict pict, String text) {
        CTTxbxContent txbx = txbxContent(text);
        CTTextbox textbox = VmlF.createCTTextbox();
        textbox.setTxbxContent(txbx);
        CTShape shape = VmlF.createCTShape();
        shape.getPathOrFormulasOrHandles().add(VmlF.createTextbox(textbox));
        pict.getAnyAndAny().add(shape);
        return txbx;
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

    private void assertTextEquals(String expected, CTTxbxContent txbx) {
        StringBuilder sb = new StringBuilder();
        appendText(txbx.getContent(), sb);
        assertEquals(expected, sb.toString());
    }

    private void appendText(List<Object> content, StringBuilder sb) {
        for (Object o : content) {
            Object u = o instanceof jakarta.xml.bind.JAXBElement<?> je
                    ? je.getValue() : o;
            if (u instanceof R r) {
                appendText(r.getContent(), sb);
            } else if (u instanceof P p) {
                appendText(p.getContent(), sb);
            } else if (u instanceof Text t) {
                sb.append(t.getValue());
            }
        }
    }

    @Nested
    @DisplayName("DrawingML Inline")
    class DrawingMLInline {

        @Test
        @DisplayName("обычная замена в Inline")
        void plainReplacementInInline() {
            Inline inline = new Inline();
            CTTxbxContent txbx = buildDmlTextBox(inline, "значение {{x}}");
            paragraph(run("текст "), inline, run(" после"));

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "ЗАМЕНА"))).replace();

            assertEquals(1, count);
            assertTextEquals("значение ЗАМЕНА", txbx);
        }

        @Test
        @DisplayName("Inline доступен через абзац после помещения")
        void inlineAccessibleFromParagraph() {
            Inline inline = new Inline();
            buildDmlTextBox(inline, "{{k}}");
            P p = paragraph(inline);

            Object unwrapped = p.getContent().get(0);
            assertTrue(unwrapped instanceof Inline);
        }
    }

    @Nested
    @DisplayName("DrawingML Anchor")
    class DrawingMLAnchor {

        @Test
        @DisplayName("обычная замена в Anchor")
        void plainReplacementInAnchor() {
            Anchor anchor = new Anchor();
            CTTxbxContent txbx = buildDmlTextBox(anchor, "итог: {{n}}");
            paragraph(anchor, run(" остальное"));

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("n", "42"))).replace();

            assertEquals(1, count);
            assertTextEquals("итог: 42", txbx);
        }
    }

    @Nested
    @DisplayName("VML Pict")
    class VmlPict {

        @Test
        @DisplayName("обычная замена в VML Pict")
        void plainReplacementInVml() {
            Pict pict = F.createPict();
            CTTxbxContent txbx = buildVmlTextBox(pict, "в блоке {{v}}");
            paragraph(pict);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("v", "OK"))).replace();

            assertEquals(1, count);
            assertTextEquals("в блоке OK", txbx);
        }

        @Test
        @DisplayName("CTTextbox доступен через Pict.getAnyAndAny()")
        void ctTextboxAccessibleFromPict() {
            Pict pict = F.createPict();
            CTShape shape = VmlF.createCTShape();
            CTTextbox textbox = VmlF.createCTTextbox();
            shape.getPathOrFormulasOrHandles().add(VmlF.createTextbox(textbox));
            pict.getAnyAndAny().add(shape);
            paragraph(pict);

            List<Object> any = pict.getAnyAndAny();
            assertEquals(1, any.size());
            assertTrue(any.get(0) instanceof CTShape);
            CTShape shape2 = (CTShape) any.get(0);
            Object child = shape2.getPathOrFormulasOrHandles().get(0);
            assertTrue(child instanceof jakarta.xml.bind.JAXBElement);
            assertTrue(((jakarta.xml.bind.JAXBElement<?>) child).getValue()
                    instanceof CTTextbox);
        }
    }

    @Nested
    @DisplayName("AlternateContent")
    class AlternateContentTest {

        @Test
        @DisplayName("Choice и Fallback с одинаковым плейсхолдером — оба обрабатываются")
        void choiceAndFallbackBothProcessed() {
            Inline choiceInline = new Inline();
            CTTxbxContent choiceTxbx = buildDmlTextBox(choiceInline, "{{same}}");

            Pict fallbackPict = F.createPict();
            CTTxbxContent fallbackTxbx = buildVmlTextBox(fallbackPict, "{{same}}");

            AlternateContent ac = MceF.createAlternateContent();
            AlternateContent.Choice choice = MceF.createAlternateContentChoice();
            choice.getAny().add(choiceInline);
            ac.getChoice().add(choice);

            AlternateContent.Fallback fallback = MceF.createAlternateContentFallback();
            fallback.getAny().add(fallbackPict);
            ac.setFallback(fallback);

            paragraph(ac);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("same", "VALUE"))).replace();

            assertEquals(2, count, "Обе ветви должны быть обработаны");
            assertTextEquals("VALUE", choiceTxbx);
            assertTextEquals("VALUE", fallbackTxbx);
        }

        @Test
        @DisplayName("один объект, доступный по нескольким путям — обрабатывается один раз")
        void sameObjectDeduplicated() {
            CTTxbxContent shared = txbxContent("общий {{x}}");

            Inline inline = new Inline();
            CTTextboxInfo info = WpsF.createCTTextboxInfo();
            info.setTxbxContent(shared);
            CTWordprocessingShape shape = WpsF.createCTWordprocessingShape();
            shape.setTxbx(info);
            GraphicData data = DmlF.createGraphicData();
            data.getAny().add(shape);
            Graphic graphic = DmlF.createGraphic();
            graphic.setGraphicData(data);
            inline.setGraphic(graphic);

            AlternateContent ac = MceF.createAlternateContent();
            AlternateContent.Choice choice1 = MceF.createAlternateContentChoice();
            choice1.getAny().add(inline);
            AlternateContent.Choice choice2 = MceF.createAlternateContentChoice();
            choice2.getAny().add(inline); // тот же объект повторно
            ac.getChoice().add(choice1);
            ac.getChoice().add(choice2);

            paragraph(ac);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "1"))).replace();

            assertEquals(1, count, "Дедупликация по identity");
            assertTextEquals("общий 1", shared);
        }
    }

    @Nested
    @DisplayName("поведение замен")
    class ReplacementBehavior {

        @Test
        @DisplayName("плейсхолдер разбит на несколько R внутри блока")
        void splitPlaceholderInTextBox() {
            CTTxbxContent txbx = F.createCTTxbxContent();
            P p = F.createP();
            p.getContent().add(run("до "));
            p.getContent().add(run("{{spl"));
            p.getContent().add(run("it}}"));
            p.getContent().add(run(" после"));
            txbx.getContent().add(p);

            Inline inline = new Inline();
            CTTextboxInfo info = WpsF.createCTTextboxInfo();
            info.setTxbxContent(txbx);
            CTWordprocessingShape shape = WpsF.createCTWordprocessingShape();
            shape.setTxbx(info);
            GraphicData data = DmlF.createGraphicData();
            data.getAny().add(shape);
            Graphic graphic = DmlF.createGraphic();
            graphic.setGraphicData(data);
            inline.setGraphic(graphic);
            paragraph(inline);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("split", "SPLIT"))).replace();

            assertEquals(1, count);
            assertTextEquals("до SPLIT после", txbx);
        }

        @Test
        @DisplayName("форматированная замена сохраняет стиль")
        void formattedReplacementInTextBox() {
            CTTxbxContent txbx = txbxContent("итог: {{num}}");
            Inline inline = new Inline();
            CTTextboxInfo info = WpsF.createCTTextboxInfo();
            info.setTxbxContent(txbx);
            CTWordprocessingShape shape = WpsF.createCTWordprocessingShape();
            shape.setTxbx(info);
            GraphicData data = DmlF.createGraphicData();
            data.getAny().add(shape);
            Graphic graphic = DmlF.createGraphic();
            graphic.setGraphicData(data);
            inline.setGraphic(graphic);
            paragraph(inline);

            var style = new TextStyleBuilder().bold().build();
            Map<String, FormattedValue> values = new LinkedHashMap<>();
            values.put("num", new FormattedValue("42", style));

            int count = new Docx4jTextReplacer(pkg,
                    TemplateReplacements.ofFormatted(values)).replace();

            assertEquals(1, count);
            assertTextEquals("итог: 42", txbx);

            boolean styledFound = false;
            for (Object child : txbx.getContent()) {
                Object u = child instanceof jakarta.xml.bind.JAXBElement<?> je
                        ? je.getValue() : child;
                if (u instanceof P p2) {
                    for (Object r2 : p2.getContent()) {
                        Object rU = r2 instanceof jakarta.xml.bind.JAXBElement<?> je2
                                ? je2.getValue() : r2;
                        if (rU instanceof R r3 && r3.getRPr() != null
                                && r3.getRPr().getB() != null) {
                            styledFound = true;
                        }
                    }
                }
            }
            assertTrue(styledFound, "Styled-run должен иметь RPr с bold");
        }

        @Test
        @DisplayName("граница блока: плейсхолдер не пересекает границу")
        void placeholderDoesNotCrossBoundary() {
            // Плейсхолдер начинается вне блока, заканчивается внутри
            CTTxbxContent txbx = txbxContent("}}");
            Inline inline = new Inline();
            CTTextboxInfo info = WpsF.createCTTextboxInfo();
            info.setTxbxContent(txbx);
            CTWordprocessingShape shape = WpsF.createCTWordprocessingShape();
            shape.setTxbx(info);
            GraphicData data = DmlF.createGraphicData();
            data.getAny().add(shape);
            Graphic graphic = DmlF.createGraphic();
            graphic.setGraphicData(data);
            inline.setGraphic(graphic);

            P p = paragraph(run("текст {{"), inline, run(" остальное"));

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("x", "VALUE"))).replace();

            assertEquals(0, count);
            assertTextEquals("}}", txbx);
        }
    }

    @Nested
    @DisplayName("сохранность документа")
    class DocumentIntegrity {

        @Test
        @DisplayName("DrawingML и VML сохраняются после замены")
        void containersPreservedAfterReplacement() {
            Inline inline = new Inline();
            CTTxbxContent inlineTxbx = buildDmlTextBox(inline, "{{a}}");
            paragraph(inline);

            Pict pict = F.createPict();
            CTTxbxContent pictTxbx = buildVmlTextBox(pict, "{{b}}");
            paragraph(pict);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("a", "A", "b", "B"))).replace();

            assertEquals(2, count);
            assertTextEquals("A", inlineTxbx);
            assertTextEquals("B", pictTxbx);

            // Контейнеры не пересозданы
            assertNotNull(inline.getGraphic());
            assertNotNull(pict.getAnyAndAny());
            assertEquals(1, pict.getAnyAndAny().size());
        }

        @Test
        @DisplayName("несколько блоков — независимая обработка")
        void multipleBlocksIndependent() {
            CTTxbxContent txbx1 = txbxContent("{{k1}}");
            CTTxbxContent txbx2 = txbxContent("{{k2}}");

            Inline inline1 = new Inline();
            CTTextboxInfo info1 = WpsF.createCTTextboxInfo();
            info1.setTxbxContent(txbx1);
            CTWordprocessingShape shape1 = WpsF.createCTWordprocessingShape();
            shape1.setTxbx(info1);
            GraphicData data1 = DmlF.createGraphicData();
            data1.getAny().add(shape1);
            Graphic graphic1 = DmlF.createGraphic();
            graphic1.setGraphicData(data1);
            inline1.setGraphic(graphic1);

            Inline inline2 = new Inline();
            CTTextboxInfo info2 = WpsF.createCTTextboxInfo();
            info2.setTxbxContent(txbx2);
            CTWordprocessingShape shape2 = WpsF.createCTWordprocessingShape();
            shape2.setTxbx(info2);
            GraphicData data2 = DmlF.createGraphicData();
            data2.getAny().add(shape2);
            Graphic graphic2 = DmlF.createGraphic();
            graphic2.setGraphicData(data2);
            inline2.setGraphic(graphic2);

            paragraph(inline1, run(" разделитель "), inline2);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("k1", "one", "k2", "two"))).replace();

            assertEquals(2, count);
            assertTextEquals("one", txbx1);
            assertTextEquals("two", txbx2);
        }
    }
}