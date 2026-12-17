package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.WordprocessingML.EndnotesPart;
import org.docx4j.openpackaging.parts.WordprocessingML.FootnotesPart;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.wml.CTEndnotes;
import org.docx4j.wml.CTFootnotes;
import org.docx4j.wml.CTFtnEdn;
import org.docx4j.wml.CTSimpleField;
import org.docx4j.wml.Id;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.SdtBlock;
import org.docx4j.wml.SdtContentBlock;
import org.docx4j.wml.SdtPr;
import org.docx4j.wml.SdtRun;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Text;
import org.docx4j.wml.Tr;

import jakarta.xml.bind.JAXBElement;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTextReplacer;
import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.HeaderBuilder;
import ru.dev.docx4j_wrapper.builder.HeaderFooterBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.template.FormattedValue;
import ru.dev.docx4j_wrapper.template.TemplateReplacements;

/**
 * Комплексный round-trip тест: все поддерживаемые контейнеры
 * одновременно, save → load → проверка структуры и текста.
 *
 * <p>Сценарий: обычные абзацы, hyperlink, fldSimple, SdtRun/SdtBlock
 * (вложенность), таблица с вложенной таблицей, Header/Footer,
 * Footnotes/Endnotes; форматированные и обычные замены.</p>
 */
@DisplayName("Round-trip: комплексный документ")
class ComplexRoundTripTest {

    private final ObjectFactory F = new ObjectFactory();

    private R run(String text) {
        R r = F.createR();
        Text t = F.createText();
        t.setValue(text);
        r.getContent().add(t);
        return r;
    }

    private P paragraph(Object... elements) {
        P p = F.createP();
        for (Object e : elements) {
            p.getContent().add(e instanceof String s ? run(s) : e);
        }
        return p;
    }

    private SdtRun sdtRun(long id, Object... runs) {
        SdtRun s = F.createSdtRun();
        SdtPr pr = F.createSdtPr();
        Id idObj = new Id();
        idObj.setVal(BigInteger.valueOf(id));
        pr.setId(idObj);
        s.setSdtPr(pr);
        org.docx4j.wml.CTSdtContentRun content = new org.docx4j.wml.CTSdtContentRun();
        for (Object o : runs) {
            content.getContent().add(o);
        }
        s.setSdtContent(content);
        return s;
    }

    private SdtBlock sdtBlock(long id, Object... blockContent) {
        SdtBlock s = F.createSdtBlock();
        SdtPr pr = F.createSdtPr();
        Id idObj = new Id();
        idObj.setVal(BigInteger.valueOf(id));
        pr.setId(idObj);
        s.setSdtPr(pr);
        SdtContentBlock content = new SdtContentBlock();
        for (Object o : blockContent) {
            content.getContent().add(o);
        }
        s.setSdtContent(content);
        return s;
    }

    private Tbl simpleTable(String... cellTexts) {
        Tbl tbl = F.createTbl();
        // w:tblGrid обязателен по схеме WordprocessingML
        org.docx4j.wml.TblGrid grid = new org.docx4j.wml.TblGrid();
        org.docx4j.wml.TblGridCol col = new org.docx4j.wml.TblGridCol();
        col.setW(java.math.BigInteger.valueOf(4675));
        grid.getGridCol().add(col);
        tbl.setTblGrid(grid);
        for (String text : cellTexts) {
            P p = paragraph(text);
            Tc tc = F.createTc();
            tc.getContent().add(p);
            Tr row = F.createTr();
            row.getContent().add(tc);
            tbl.getContent().add(row);
        }
        return tbl;
    }

    private String text(Object root) {
        StringBuilder sb = new StringBuilder();
        append(root instanceof List<?> l ? new ArrayList<>(l) : new ArrayList<>(List.of(root)), sb);
        return sb.toString();
    }

    private void append(List<Object> content, StringBuilder sb) {
        for (Object o : content) {
            Object u = o instanceof JAXBElement<?> je ? je.getValue() : o;
            if (u instanceof R r) {
                append(r.getContent(), sb);
            } else if (u instanceof P p) {
                append(p.getContent(), sb);
            } else if (u instanceof P.Hyperlink h) {
                append(h.getContent(), sb);
            } else if (u instanceof CTSimpleField f) {
                append(f.getContent(), sb);
            } else if (u instanceof Tbl tbl) {
                append(tbl.getContent(), sb);
            } else if (u instanceof Tr row) {
                append(row.getContent(), sb);
            } else if (u instanceof Tc tc) {
                append(tc.getContent(), sb);
            } else if (u instanceof SdtRun s) {
                append(s.getSdtContent().getContent(), sb);
            } else if (u instanceof SdtBlock s) {
                append(((SdtContentBlock) s.getSdtContent()).getContent(), sb);
            } else if (u instanceof Text t) {
                sb.append(t.getValue());
            }
        }
    }

    @Test
    @DisplayName("комплексный документ: все контейнеры, замены, round-trip")
    void complexDocumentRoundTrip() throws Exception {
        DocumentContext context = DocumentFactory.create();
        WordprocessingMLPackage pkg = context.getWordPackage();
        MainDocumentPart main = pkg.getMainDocumentPart();
        List<Object> body = main.getContent();

        // 1. Обычный абзац + форматированная замена + hyperlink + fldSimple
        P.Hyperlink link = new P.Hyperlink();
        // Внешняя гиперссылка на Google: r:id → relationships part
        org.docx4j.relationships.Relationship rel = new org.docx4j.relationships.Relationship();
        rel.setId("rIdGoogle");
        rel.setType("http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink");
        rel.setTarget("https://www.google.com");
        rel.setTargetMode("External");
        main.getRelationshipsPart().addRelationship(rel);
        link.setId(rel.getId());
        link.getContent().add(run("ссылка {{link}}"));
        CTSimpleField field = new CTSimpleField();
        field.setInstr(" PAGE ");
        field.getContent().add(run("поле {{page}}"));
        body.add(paragraph("Итого: ", link, field, " конец {{plain}}"));

        // 2. SdtRun в абзаце
        body.add(paragraph("sdt: ", sdtRun(11, run("внутри {{sdt}}"))));

        // 3. SdtBlock, вложенный SdtRun
        P inner = paragraph("вложенный {{nested}}");
        body.add(sdtBlock(12, inner));

        // 4. Таблица с вложенной таблицей
        Tbl outer = simpleTable("внешняя");
        P outerCellP = paragraph("ячейка {{cell}}");
        Tc cell = F.createTc();
        cell.getContent().add(outerCellP);
        cell.getContent().add(simpleTable("внутренняя {{inner}}"));
        // После вложенной таблицы в ячейке обязателен закрывающий w:p
        cell.getContent().add(paragraph(""));
        Tr row = F.createTr();
        row.getContent().add(cell);
        Tbl tbl = F.createTbl();
        tbl.getContent().add(row);
        body.add(tbl);

        // 5. Header/Footer
        new DocumentBuilder(context)
                .section().id("s")
                .pageSettings(new ru.dev.docx4j_wrapper.settings.PageSettings(
                        ru.dev.docx4j_wrapper.settings.enums.PageFormat.A4,
                        ru.dev.docx4j_wrapper.settings.enums.Orientation.PORTRAIT,
                        new ru.dev.docx4j_wrapper.settings.PageSizeSettings(
                                ru.dev.docx4j_wrapper.settings.enums.PageFormat.A4, 21.0, 29.7),
                        new ru.dev.docx4j_wrapper.settings.MarginSettings(2.0, 2.0, 2.0, 2.0, false),
                        null, null, null, null))
                .headerFooter(new HeaderFooterBuilder()
                        .defaultHeader(new HeaderBuilder()
                                .add(new ParagraphBuilder().text("шапка {{hdr}}").build())
                                .build())
                        .build())
                .apply();

        // 6. Footnotes/Endnotes
        FootnotesPart fnPart = new FootnotesPart();
        fnPart.setJaxbElement(F.createCTFootnotes());
        main.addTargetPart(fnPart);
        CTFtnEdn fn = new CTFtnEdn();
        fn.setId(BigInteger.ONE);
        fn.getContent().add(paragraph("сноска {{fn}}"));
        fnPart.getJaxbElement().getFootnote().add(fn);

        EndnotesPart enPart = new EndnotesPart();
        enPart.setJaxbElement(F.createCTEndnotes());
        main.addTargetPart(enPart);
        CTFtnEdn en = new CTFtnEdn();
        en.setId(BigInteger.valueOf(2));
        en.getContent().add(paragraph("энднот {{en}}"));
        enPart.getJaxbElement().getEndnote().add(en);

        // 7. Замены
        Map<String, FormattedValue> formatted = new LinkedHashMap<>();
        formatted.put("plain", new FormattedValue("ЗАМЕНА", new TextStyleBuilder().bold().build()));
        Map<String, String> plain = new LinkedHashMap<>();
        plain.put("link", "L");
        plain.put("page", "1");
        plain.put("sdt", "S");
        plain.put("nested", "N");
        plain.put("cell", "C");
        plain.put("inner", "I");
        plain.put("hdr", "H");
        plain.put("fn", "F");
        plain.put("en", "E");

        TemplateReplacements all = new TemplateReplacements(plain);
        TemplateReplacements withFormatted = TemplateReplacements.ofFormatted(formatted);

        int count = 0;
        count += new Docx4jTextReplacer(pkg, all).replace();
        count += new Docx4jTextReplacer(pkg, withFormatted).replace();
        assertEquals(10, count);

        // 8. Save + copy для визуальной проверки
        File file = new File("target/test-docs/complex-roundtrip.docx");
        file.getParentFile().mkdirs();
        pkg.save(file);
        Files.copy(file.toPath(),
                Path.of("target/test-docs/complex-roundtrip.docx"),
                StandardCopyOption.REPLACE_EXISTING);

        // 9. Load + проверка
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        List<Object> reBody = reloaded.getMainDocumentPart().getContent();
        String allText = text(reBody);

        assertTrue(allText.contains("ссылка L"), "hyperlink: " + allText);
        assertTrue(allText.contains("поле 1"), "fldSimple: " + allText);
        assertTrue(allText.contains("Итого: ") && allText.contains("конец ЗАМЕНА"),
                "форматированная замена: " + allText);
        assertTrue(allText.contains("внутри S"), "SdtRun: " + allText);
        assertTrue(allText.contains("вложенный N"), "SdtBlock: " + allText);
        assertTrue(allText.contains("ячейка C"), "таблица: " + allText);
        assertTrue(allText.contains("внутренняя I"), "вложенная таблица: " + allText);

        // Структурная сохранность контейнеров
        int hyperlinks = 0;
        int fields = 0;
        int sdtBlocks = 0;
        for (Object o : reBody) {
            Object u = o instanceof JAXBElement<?> je ? je.getValue() : o;
            if (u instanceof P p) {
                for (Object c : p.getContent()) {
                    Object cu = c instanceof JAXBElement<?> je2 ? je2.getValue() : c;
                    if (cu instanceof P.Hyperlink) hyperlinks++;
                    if (cu instanceof CTSimpleField) fields++;
                }
            }
            if (u instanceof SdtBlock) sdtBlocks++;
        }
        assertTrue(hyperlinks >= 1, "hyperlink сохранён");
        // Внешняя ссылка на Google сохраняет Target/TargetMode
        boolean googleLink = false;
        for (org.docx4j.relationships.Relationship r :
                reloaded.getMainDocumentPart().getRelationshipsPart()
                        .getRelationships().getRelationship()) {
            if ("https://www.google.com".equals(r.getTarget())
                    && "External".equals(r.getTargetMode())) {
                googleLink = true;
            }
        }
        assertTrue(googleLink, "внешняя ссылка на Google сохранена");
        assertTrue(fields >= 1, "fldSimple сохранён");
        assertTrue(sdtBlocks >= 1, "SdtBlock сохранён");

        // Header
        boolean hdrOk = false;
        for (Object part : reloaded.getParts().getParts().values()) {
            if (part instanceof HeaderPart h && text(h.getJaxbElement().getContent()).contains("шапка H")) {
                hdrOk = true;
            }
        }
        assertTrue(hdrOk, "HeaderPart с заменой");

        // Footnotes/Endnotes
        FootnotesPart reFn = null;
        EndnotesPart reEn = null;
        for (Object part : reloaded.getParts().getParts().values()) {
            if (part instanceof FootnotesPart f) reFn = f;
            else if (part instanceof EndnotesPart e) reEn = e;
        }
        assertNotNull(reFn, "FootnotesPart");
        assertNotNull(reEn, "EndnotesPart");
        List<CTFtnEdn> fns = reFn.getJaxbElement().getFootnote();
        assertEquals(1, fns.size());
        assertEquals(BigInteger.ONE, fns.get(0).getId());
        assertEquals("сноска F", text(fns.get(0).getContent()));
        List<CTFtnEdn> ens = reEn.getJaxbElement().getEndnote();
        assertEquals(1, ens.size());
        assertEquals(BigInteger.valueOf(2), ens.get(0).getId());
        assertEquals("энднот E", text(ens.get(0).getContent()));
    }
}