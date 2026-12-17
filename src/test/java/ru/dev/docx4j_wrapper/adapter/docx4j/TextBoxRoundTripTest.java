package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

import org.docx4j.com.microsoft.schemas.office.word.x2010.wordprocessingShape.CTTextboxInfo;
import org.docx4j.com.microsoft.schemas.office.word.x2010.wordprocessingShape.CTWordprocessingShape;
import org.docx4j.dml.Graphic;
import org.docx4j.dml.GraphicData;
import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.vml.CTShape;
import org.docx4j.vml.CTTextbox;
import org.docx4j.wml.CTTxbxContent;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.Pict;
import org.docx4j.wml.R;
import org.docx4j.wml.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.template.TemplateReplacements;

/**
 * Round-trip тест текстовых блоков: DrawingML Inline и VML Pict
 * сохраняются в DOCX, после перезагрузки плейсхолдер внутри
 * {@code w:txbxContent} заменяется, структура контейнеров сохраняется.
 */
@DisplayName("Round-trip: w:txbxContent")
class TextBoxRoundTripTest {

    private static final String FILE = "target/test-docs/textbox-roundtrip.docx";

    private final ObjectFactory F = new ObjectFactory();
    private final org.docx4j.dml.ObjectFactory DmlF = new org.docx4j.dml.ObjectFactory();
    private final org.docx4j.com.microsoft.schemas.office.word.x2010.wordprocessingShape.ObjectFactory WpsF =
            new org.docx4j.com.microsoft.schemas.office.word.x2010.wordprocessingShape.ObjectFactory();
    private final org.docx4j.vml.ObjectFactory VmlF = new org.docx4j.vml.ObjectFactory();

    @Test
    @DisplayName("Inline и Pict переживают сохранение; замена в блоке выполняется")
    void textboxRoundTrip() throws Exception {
        WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage();

        // DrawingML Inline с текстовым блоком.
        CTTxbxContent dmlTxbx = F.createCTTxbxContent();
        P dmlP = F.createP();
        dmlP.getContent().add(run("Договор № {{num}}"));
        dmlTxbx.getContent().add(dmlP);

        CTTextboxInfo info = WpsF.createCTTextboxInfo();
        info.setTxbxContent(dmlTxbx);
        CTWordprocessingShape wsp = WpsF.createCTWordprocessingShape();
        wsp.setTxbx(info);
        GraphicData data = DmlF.createGraphicData();
        data.getAny().add(WpsF.createWsp(wsp));
        Graphic graphic = DmlF.createGraphic();
        graphic.setGraphicData(data);
        Inline inline = new Inline();
        inline.setGraphic(graphic);

        org.docx4j.wml.Drawing drawing = F.createDrawing();
        drawing.getAnchorOrInline().add(inline);
        R r1 = F.createR();
        r1.getContent().add(drawing);
        P p1 = F.createP();
        p1.getContent().add(r1);
        pkg.getMainDocumentPart().getContent().add(p1);

        // VML Pict с текстовым блоком.
        CTTxbxContent vmlTxbx = F.createCTTxbxContent();
        P vmlP = F.createP();
        vmlP.getContent().add(run("Дата: {{date}}"));
        vmlTxbx.getContent().add(vmlP);

        CTTextbox textbox = VmlF.createCTTextbox();
        textbox.setTxbxContent(vmlTxbx);
        CTShape shape = VmlF.createCTShape();
        shape.getPathOrFormulasOrHandles().add(VmlF.createTextbox(textbox));
        Pict pict = F.createPict();
        pict.getAnyAndAny().add(shape);

        R r2 = F.createR();
        r2.getContent().add(pict);
        P p2 = F.createP();
        p2.getContent().add(r2);
        pkg.getMainDocumentPart().getContent().add(p2);

        // Сохранение.
        Path file = Paths.get(FILE);
        Files.createDirectories(file.getParent());
        Files.deleteIfExists(file);
        try (OutputStream out = Files.newOutputStream(file)) {
            pkg.save(out);
        }

        // Перезагрузка и замена.
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file.toFile());
        int replaced = new Docx4jTextReplacer(reloaded,
                new TemplateReplacements(Map.of("num", "123-А", "date", "01.01.2026")))
                .replace();
        assertEquals(2, replaced, "Оба блока должны быть обработаны");

        // Структура сохранена: Inline и Pict присутствуют, блоки не пусты.
        List<Object> body = reloaded.getMainDocumentPart().getContent();
        boolean hasInline = containsInline(body);
        boolean hasPict = containsPict(body);
        assertEquals(true, hasInline, "Inline должен присутствовать");
        assertEquals(true, hasPict, "Pict должен присутствовать");

        // Замены записаны в блоки после перезагрузки.
        String allText = collectText(body);
        assertEquals(true, allText.contains("Договор № 123-А"));
        assertEquals(true, allText.contains("Дата: 01.01.2026"));
        assertNotNull(body);
    }

    /** Рекурсивно проверяет наличие Inline в содержимом. */
    private boolean containsInline(List<Object> content) {
        for (Object o : content) {
            Object u = unwrap(o);
            if (u instanceof Inline) {
                return true;
            } else if (u instanceof org.docx4j.wml.Drawing d) {
                if (containsInline(d.getAnchorOrInline())) {
                    return true;
                }
            } else if (u instanceof R r) {
                if (containsInline(r.getContent())) {
                    return true;
                }
            } else if (u instanceof P p) {
                if (containsInline(p.getContent())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Рекурсивно проверяет наличие Pict в содержимом. */
    private boolean containsPict(List<Object> content) {
        for (Object o : content) {
            Object u = unwrap(o);
            if (u instanceof Pict) {
                return true;
            } else if (u instanceof R r) {
                if (containsPict(r.getContent())) {
                    return true;
                }
            } else if (u instanceof P p) {
                if (containsPict(p.getContent())) {
                    return true;
                }
            }
        }
        return false;
    }

    private R run(String text) {
        R r = F.createR();
        Text t = F.createText();
        t.setValue(text);
        r.getContent().add(t);
        return r;
    }

    private String collectText(List<Object> content) {
        StringBuilder sb = new StringBuilder();
        appendText(content, sb);
        return sb.toString();
    }

    private void appendText(List<Object> content, StringBuilder sb) {
        for (Object o : content) {
            Object u = unwrap(o);
            if (u instanceof R r) {
                appendText(r.getContent(), sb);
            } else if (u instanceof P p) {
                appendText(p.getContent(), sb);
            } else if (u instanceof Text t && t.getValue() != null) {
                sb.append(t.getValue());
            } else if (u instanceof org.docx4j.wml.Drawing d) {
                appendText(d.getAnchorOrInline(), sb);
            } else if (u instanceof Inline in && in.getGraphic() != null
                    && in.getGraphic().getGraphicData() != null) {
                appendDml(in.getGraphic().getGraphicData(), sb);
            } else if (u instanceof Pict pic) {
                appendVml(pic, sb);
            }
        }
    }

    private void appendDml(GraphicData data, StringBuilder sb) {
        CTWordprocessingShape wsp = data.getWordprocessingShape();
        if (wsp != null && wsp.getTxbx() != null
                && wsp.getTxbx().getTxbxContent() != null) {
            appendText(wsp.getTxbx().getTxbxContent().getContent(), sb);
        }
    }

    private void appendVml(Pict pict, StringBuilder sb) {
        for (Object o : pict.getAnyAndAny()) {
            Object u = unwrap(o);
            if (u instanceof CTShape shape) {
                for (Object child : shape.getPathOrFormulasOrHandles()) {
                    Object c = unwrap(child);
                    if (c instanceof CTTextbox tb && tb.getTxbxContent() != null) {
                        appendText(tb.getTxbxContent().getContent(), sb);
                    }
                }
            }
        }
    }

    private static Object unwrap(Object o) {
        return o instanceof jakarta.xml.bind.JAXBElement<?> je
                ? je.getValue() : o;
    }
}