package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.OutputStream;
import java.math.BigInteger;
import java.net.URI;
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
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.EndnotesPart;
import org.docx4j.openpackaging.parts.WordprocessingML.FootnotesPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.vml.CTShape;
import org.docx4j.vml.CTTextbox;
import org.docx4j.wml.CTFtnEdn;
import org.docx4j.wml.CTSimpleField;
import org.docx4j.wml.CTSdtContentRun;
import org.docx4j.wml.CTTxbxContent;
import org.docx4j.wml.FldChar;
import org.docx4j.wml.Hdr;
import org.docx4j.wml.HdrFtrRef;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.Pict;
import org.docx4j.wml.R;
import org.docx4j.wml.SectPr;
import org.docx4j.wml.SdtContentBlock;
import org.docx4j.wml.SdtRun;
import org.docx4j.wml.STFldCharType;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Tr;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.HeaderBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;
import ru.dev.docx4j_wrapper.content.HeaderContent;
import ru.dev.docx4j_wrapper.template.FormattedValue;
import ru.dev.docx4j_wrapper.template.TemplateReplacements;

/**
 * Итоговый интеграционный round-trip: один DOCX со всеми поддержанными
 * контейнерами (абзацы, таблицы, гиперссылки, fldSimple, SDT, сложные
 * поля, Header/Footer, Footnotes/Endnotes, DrawingML/VML text boxes,
 * plain- и formatted-замены). Проверка: сохранение → перезагрузка →
 * замена → результаты во всех контейнерах, структура сохранена.
 */
@DisplayName("Round-trip: интеграция всех контейнеров Docx4jTextReplacer")
class FullIntegrationRoundTripTest {

    private static final String FILE =
            "target/test-docs/full-integration-roundtrip.docx";

    private final ObjectFactory F = new ObjectFactory();

    @Test
    void allContainersRoundTrip() throws Exception {
        WordprocessingMLPackage pkg = WordprocessingMLPackage.createPackage();
        MainDocumentPart main = pkg.getMainDocumentPart();

        // Footnotes/Endnotes части.
        FootnotesPart footnotes = new FootnotesPart();
        footnotes.setJaxbElement(F.createCTFootnotes());
        main.addTargetPart(footnotes);
        EndnotesPart endnotes = new EndnotesPart();
        endnotes.setJaxbElement(F.createCTEndnotes());
        main.addTargetPart(endnotes);

        // 1. Обычный абзац: plain + formatted.
        main.getContent().add(paragraph(
                "Обычный: {{plain}} и жирный ", sdtRun("formatted {{fmt}}")));

        // 2. Таблица с плейсхолдером в ячейке.
        main.getContent().add(table("в ячейке {{cell}}"));

        // 3. Гиперссылка с плейсхолдером.
        P.Hyperlink link = F.createPHyperlink();
        link.getContent().add(run("Ссылка: {{site}}"));
        main.getContent().add(paragraph(link));

        // 4. w:fldSimple.
        CTSimpleField simple = F.createCTSimpleField();
        simple.setInstr(" DOCPROPERTY \"title\" ");
        simple.getContent().add(run("Название: {{title}}"));
        main.getContent().add(paragraph(simple));

        // 5. Сложное поле (fldChar begin/instrText/separate/end).
        main.getContent().add(complexFieldParagraph("Страница {{page}} из {{total}}"));

        // 6. SdtBlock.
        SdtContentBlock blockContent = F.createSdtContentBlock();
        blockContent.getContent().add(paragraph("Блок: {{block}}"));
        org.docx4j.wml.SdtBlock sdtBlock = F.createSdtBlock();
        org.docx4j.wml.SdtPr pr = F.createSdtPr();
        org.docx4j.wml.Id id = new org.docx4j.wml.Id();
        id.setVal(BigInteger.ONE);
        pr.setId(id);
        sdtBlock.setSdtPr(pr);
        sdtBlock.setSdtContent(blockContent);
        main.getContent().add(sdtBlock);

        // 7. DrawingML text box (Inline в R в абзаце).
        CTTxbxContent dmlTxbx = F.createCTTxbxContent();
        dmlTxbx.getContent().add(paragraph("Договор № {{num}}"));
        CTTextboxInfo info = new org.docx4j.com.microsoft.schemas.office.word.x2010
                .wordprocessingShape.ObjectFactory().createCTTextboxInfo();
        info.setTxbxContent(dmlTxbx);
        CTWordprocessingShape wsp = new org.docx4j.com.microsoft.schemas.office.word
                .x2010.wordprocessingShape.ObjectFactory().createCTWordprocessingShape();
        wsp.setTxbx(info);
        org.docx4j.dml.ObjectFactory dmlF = new org.docx4j.dml.ObjectFactory();
        GraphicData data = dmlF.createGraphicData();
        data.getAny().add(new org.docx4j.com.microsoft.schemas.office.word.x2010
                .wordprocessingShape.ObjectFactory().createWsp(wsp));
        Graphic graphic = dmlF.createGraphic();
        graphic.setGraphicData(data);
        Inline inline = new Inline();
        inline.setGraphic(graphic);
        org.docx4j.wml.Drawing drawing = F.createDrawing();
        drawing.getAnchorOrInline().add(inline);
        R rDraw = F.createR();
        rDraw.getContent().add(drawing);
        main.getContent().add(paragraph(rDraw));

        // 8. VML text box.
        CTTxbxContent vmlTxbx = F.createCTTxbxContent();
        vmlTxbx.getContent().add(paragraph("Дата: {{date}}"));
        org.docx4j.vml.ObjectFactory vmlF = new org.docx4j.vml.ObjectFactory();
        CTTextbox textbox = vmlF.createCTTextbox();
        textbox.setTxbxContent(vmlTxbx);
        CTShape shape = vmlF.createCTShape();
        shape.getPathOrFormulasOrHandles().add(vmlF.createTextbox(textbox));
        Pict pict = F.createPict();
        pict.getAnyAndAny().add(shape);
        R rPict = F.createR();
        rPict.getContent().add(pict);
        main.getContent().add(paragraph(rPict));

        // 9. Footnote и Endnote.
        CTFtnEdn fn = new CTFtnEdn();
        fn.setId(BigInteger.valueOf(1));
        fn.getContent().add(paragraph("Сноска: {{note}}"));
        footnotes.getJaxbElement().getFootnote().add(fn);
        CTFtnEdn en = new CTFtnEdn();
        en.setId(BigInteger.valueOf(2));
        en.getContent().add(paragraph("Энднот: {{endnote}}"));
        endnotes.getJaxbElement().getEndnote().add(en);

        // 10. Header с плейсхолдером.
        HeaderContent header = new HeaderBuilder()
                .add(new ParagraphBuilder().text("Колонтитул: {{hdr}}").build())
                .build();
        ru.dev.docx4j_wrapper.core.DocumentContext context =
                ru.dev.docx4j_wrapper.core.DocumentFactory.create();
        Docx4jDocumentWiring wiring = new Docx4jDocumentWiring(context, java.util.Set.of());
        PartName headerPartName = new PartName("/word/header1.xml");
        HeaderPart headerPart = new Docx4jHeaderFooterApplier(wiring.contentApplier())
                .createHeaderPart(header, headerPartName);
        SectPr sectPr = main.getJaxbElement().getBody().getSectPr();
        if (sectPr == null) {
            sectPr = F.createSectPr();
            main.getJaxbElement().getBody().setSectPr(sectPr);
        }
        new Docx4jHeaderFooterPartFactory()
                .addHeaderPart(main, headerPart, sectPr, HdrFtrRef.DEFAULT);

        // Сохранение.
        Path file = Paths.get(FILE);
        Files.createDirectories(file.getParent());
        Files.deleteIfExists(file);
        try (OutputStream out = Files.newOutputStream(file)) {
            pkg.save(out);
        }
        assertNotNull(file);

        // Перезагрузка и замена (plain + formatted).
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file.toFile());
        TemplateReplacements replacements = TemplateReplacements.ofFormatted(Map.ofEntries(
                Map.entry("plain", new FormattedValue("ТЕКСТ")),
                Map.entry("fmt", new FormattedValue("ЖИРНОЕ",
                        new TextStyleBuilder().bold().build())),
                Map.entry("cell", new FormattedValue("ЯЧЕЙКА")),
                Map.entry("site", new FormattedValue("example.com")),
                Map.entry("title", new FormattedValue("ОТЧЁТ")),
                Map.entry("page", new FormattedValue("1")),
                Map.entry("total", new FormattedValue("10")),
                Map.entry("block", new FormattedValue("БЛОК")),
                Map.entry("num", new FormattedValue("123-А")),
                Map.entry("date", new FormattedValue("01.01.2026")),
                Map.entry("note", new FormattedValue("ЗАМЕТКА")),
                Map.entry("endnote", new FormattedValue("ХВОСТ")),
                Map.entry("hdr", new FormattedValue("ШАПКА"))));

        int replaced = new Docx4jTextReplacer(reloaded, replacements).replace();
        assertEquals(13, replaced,
                "Ожидаются замены во всех контейнерах: plain, sdt-run, таблица, "
                        + "hyperlink, fldSimple, сложное поле (2), sdt-block, "
                        + "DrawingML, VML, footnote, endnote, header");

        String all = collectText(reloaded);
        assertTrue(all.contains("Обычный: ТЕКСТ и жирный "), all);
        assertTrue(all.contains("ЖИРНОЕ"), "formatted-замена в SDT-run");
        assertTrue(all.contains("в ячейке ЯЧЕЙКА"), "таблица");
        assertTrue(all.contains("Ссылка: example.com"), "гиперссылка");
        assertTrue(all.contains("Название: ОТЧЁТ"), "fldSimple");
        assertTrue(all.contains("Страница 1 из 10"), "сложное поле");
        assertTrue(all.contains("Блок: БЛОК"), "sdt-block");
        assertTrue(all.contains("Договор № 123-А"), "DrawingML text box");
        assertTrue(all.contains("Дата: 01.01.2026"), "VML text box");
        assertTrue(all.contains("Сноска: ЗАМЕТКА"), "footnote");
        assertTrue(all.contains("Энднот: ХВОСТ"), "endnote");
        assertTrue(all.contains("Колонтитул: ШАПКА"), "header");

        // Структура сохранена: hyperlinks/pict/sdt присутствуют в XML.
        String xml = org.docx4j.XmlUtils.marshaltoString(
                reloaded.getMainDocumentPart().getJaxbElement(), true, true);
        assertTrue(xml.contains("<w:hyperlink"), "w:hyperlink сохранён");
        assertTrue(xml.contains("<w:pict"), "w:pict сохранён");
        assertTrue(xml.contains("<w:sdt>"), "w:sdt сохранён");
        assertTrue(xml.contains("txbxContent"), "txbxContent сохранён");
    }

    private P paragraph(Object... elements) {
        P p = F.createP();
        for (Object e : elements) {
            p.getContent().add(e instanceof String s ? run(s) : e);
        }
        return p;
    }

    private R run(String text) {
        R r = F.createR();
        org.docx4j.wml.Text t = F.createText();
        t.setValue(text);
        r.getContent().add(t);
        return r;
    }

    private SdtRun sdtRun(String text) {
        SdtRun s = F.createSdtRun();
        org.docx4j.wml.SdtPr pr = F.createSdtPr();
        org.docx4j.wml.Id id = new org.docx4j.wml.Id();
        id.setVal(BigInteger.TWO);
        pr.setId(id);
        s.setSdtPr(pr);
        CTSdtContentRun content = F.createCTSdtContentRun();
        content.getContent().add(run(text));
        s.setSdtContent(content);
        return s;
    }

    private Tbl table(String cellText) {
        Tbl tbl = F.createTbl();
        org.docx4j.wml.TblPr tblPr = F.createTblPr();
        tbl.setTblPr(tblPr);
        org.docx4j.wml.TblGrid grid = F.createTblGrid();
        org.docx4j.wml.TblGridCol col = F.createTblGridCol();
        col.setW(BigInteger.valueOf(4000));
        grid.getGridCol().add(col);
        tbl.setTblGrid(grid);
        Tr tr = F.createTr();
        Tc tc = F.createTc();
        tc.getContent().add(paragraph(cellText));
        tr.getContent().add(tc);
        tbl.getContent().add(tr);
        return tbl;
    }

    private P complexFieldParagraph(String text) {
        P p = F.createP();
        R rBegin = F.createR();
        FldChar begin = F.createFldChar();
        begin.setFldCharType(STFldCharType.BEGIN);
        rBegin.getContent().add(begin);
        p.getContent().add(rBegin);

        R rInstr = F.createR();
        org.docx4j.wml.Text tInstr = F.createText();
        tInstr.setValue(" PAGE ");
        rInstr.getContent().add(tInstr);
        p.getContent().add(rInstr);

        R rSep = F.createR();
        FldChar sep = F.createFldChar();
        sep.setFldCharType(STFldCharType.SEPARATE);
        rSep.getContent().add(sep);
        p.getContent().add(rSep);

        p.getContent().add(run(text));

        R rEnd = F.createR();
        FldChar end = F.createFldChar();
        end.setFldCharType(STFldCharType.END);
        rEnd.getContent().add(end);
        p.getContent().add(rEnd);
        return p;
    }

    /** Весь текст документа, включая части. */
    private String collectText(WordprocessingMLPackage pkg) {
        StringBuilder sb = new StringBuilder();
        appendText(pkg.getMainDocumentPart().getJaxbElement().getBody().getContent(), sb);
        for (org.docx4j.openpackaging.parts.Part part
                : pkg.getParts().getParts().values()) {
            if (part instanceof FootnotesPart fp) {
                for (CTFtnEdn n : fp.getJaxbElement().getFootnote()) {
                    appendText(n.getContent(), sb);
                }
            } else if (part instanceof EndnotesPart ep) {
                for (CTFtnEdn n : ep.getJaxbElement().getEndnote()) {
                    appendText(n.getContent(), sb);
                }
            } else if (part instanceof HeaderPart hp) {
                appendText(hp.getJaxbElement().getContent(), sb);
            }
        }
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
            } else if (u instanceof org.docx4j.wml.Text t && t.getValue() != null) {
                sb.append(t.getValue());
            } else if (u instanceof P.Hyperlink h) {
                appendText(h.getContent(), sb);
            } else if (u instanceof CTSimpleField f) {
                appendText(f.getContent(), sb);
            } else if (u instanceof SdtRun s) {
                appendText(((CTSdtContentRun) s.getSdtContent()).getContent(), sb);
            } else if (u instanceof org.docx4j.wml.SdtBlock b) {
                appendText(((SdtContentBlock) b.getSdtContent()).getContent(), sb);
            } else if (u instanceof Tbl tbl) {
                for (Object tr : tbl.getContent()) {
                    if (unwrap(tr) instanceof Tr row) {
                        for (Object tc : row.getContent()) {
                            if (unwrap(tc) instanceof Tc cell) {
                                appendText(cell.getContent(), sb);
                            }
                        }
                    }
                }
            } else if (u instanceof org.docx4j.wml.Drawing d) {
                appendText(d.getAnchorOrInline(), sb);
            } else if (u instanceof Inline in && in.getGraphic() != null
                    && in.getGraphic().getGraphicData() != null) {
                CTWordprocessingShape wsp =
                        in.getGraphic().getGraphicData().getWordprocessingShape();
                if (wsp != null && wsp.getTxbx() != null
                        && wsp.getTxbx().getTxbxContent() != null) {
                    appendText(wsp.getTxbx().getTxbxContent().getContent(), sb);
                }
            } else if (u instanceof Pict pic) {
                for (Object c : pic.getAnyAndAny()) {
                    if (unwrap(c) instanceof CTShape shape) {
                        for (Object child : shape.getPathOrFormulasOrHandles()) {
                            if (unwrap(child) instanceof CTTextbox tb
                                    && tb.getTxbxContent() != null) {
                                appendText(tb.getTxbxContent().getContent(), sb);
                            }
                        }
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