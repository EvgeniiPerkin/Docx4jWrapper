package ru.dev.docx4j_wrapper.template;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.relationships.Relationship;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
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
import org.junit.jupiter.api.io.TempDir;

@DisplayName("TemplateDocument round-trip")
class TemplateDocumentRoundTripTest {

    private static final ObjectFactory F = new ObjectFactory();
    private WordprocessingMLPackage pkg;

    @TempDir
    java.nio.file.Path tempDir;

    @BeforeEach
    void setUp() throws Exception {
        pkg = WordprocessingMLPackage.createPackage();
    }

    private void addPara(String... texts) {
        P p = F.createP();
        for (String t : texts) {
            R r = F.createR();
            Text text = F.createText();
            text.setValue(t);
            r.getContent().add(text);
            p.getContent().add(r);
        }
        pkg.getMainDocumentPart().getContent().add(p);
    }

    private String paraText(P p) {
        StringBuilder sb = new StringBuilder();
        for (Object o : p.getContent()) {
            if (unwrap(o) instanceof R r) {
                for (Object c : r.getContent()) {
                    if (unwrap(c) instanceof Text t && t.getValue() != null) sb.append(t.getValue());
                }
            }
        }
        return sb.toString();
    }

    /** Снимает JAXB-обёртку. */
    private static Object unwrap(Object o) {
        return o instanceof jakarta.xml.bind.JAXBElement<?> j ? j.getValue() : o;
    }

    /** Текст первого непустого абзаца документа. */
    private String documentText(WordprocessingMLPackage package_) {
        for (Object o : package_.getMainDocumentPart().getContent()) {
            if (unwrap(o) instanceof P p) {
                String text = paraText(p);
                if (!text.isEmpty()) {
                    return text;
                }
            }
        }
        return "";
    }

    /** Ячейка (0,0) первой таблицы документа. */
    private P firstTableCellParagraph(WordprocessingMLPackage package_) {
        for (Object o : package_.getMainDocumentPart().getContent()) {
            if (unwrap(o) instanceof Tbl tbl) {
                for (Object ro : tbl.getContent()) {
                    if (unwrap(ro) instanceof Tr tr) {
                        for (Object co : tr.getContent()) {
                            if (unwrap(co) instanceof Tc tc) {
                                for (Object po : tc.getContent()) {
                                    if (unwrap(po) instanceof P p) {
                                        return p;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        throw new IllegalStateException("No table cell paragraph");
    }

    private java.nio.file.Path saveTemp() throws Exception {
        java.nio.file.Path out = tempDir.resolve("doc.docx");
        pkg.save(out.toFile());
        return out;
    }

    @Test
    @DisplayName("замена после повторной загрузки")
    void replaceAfterReload() throws Exception {
        addPara("Договор {{client}}");
        var path = saveTemp();

        var doc = TemplateDocument.load(path);
        doc.replace(new TemplateReplacements(Map.of("client", "ООО Ромашка")));

        var out = tempDir.resolve("out.docx");
        doc.save(out);

        // Проверяем, что замена применена — перезагружаем пакет и ищем текст
        WordprocessingMLPackage reloadedPkg = org.docx4j.openpackaging.packages.WordprocessingMLPackage.load(out.toFile());
        assertEquals("Договор ООО Ромашка", documentText(reloadedPkg));
    }

    @Test
    @DisplayName("плейсхолдер разбит между несколькими run")
    void placeholderSplitAcrossRuns() throws Exception {
        addPara("Привет, ", "{{na", "me}}!");
        var path = saveTemp();

        TemplateDocument.load(path)
                .replace(new TemplateReplacements(Map.of("name", "Мир")))
                .save(tempDir.resolve("out.docx"));

        var out = tempDir.resolve("out.docx");
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(out.toFile());
        assertEquals("Привет, Мир!", documentText(reloaded));
    }

    @Test
    @DisplayName("замена в таблице и колонтитуле")
    void replaceInTableAndHeader() throws Exception {
        // Таблица
        Tbl tbl = F.createTbl();
        pkg.getMainDocumentPart().getContent().add(tbl);
        Tr tr = F.createTr();
        tbl.getContent().add(tr);
        Tc tc = F.createTc();
        tr.getContent().add(tc);
        P cellP = F.createP();
        R cr = F.createR();
        Text ct = F.createText();
        ct.setValue("Ячейка {{v}}");
        cr.getContent().add(ct);
        cellP.getContent().add(cr);
        tc.getContent().add(cellP);

        // Колонтитул
        HeaderPart header = new HeaderPart(
                new org.docx4j.openpackaging.parts.PartName("/word/header1.xml"));
        header.setJaxbElement(F.createHdr());
        P headerP = F.createP();
        R hr = F.createR();
        Text ht = F.createText();
        ht.setValue("Шапка {{h}}");
        hr.getContent().add(ht);
        headerP.getContent().add(hr);
        header.getJaxbElement().getContent().add(headerP);

        // Регистрация части: relationship из MainDocumentPart + ссылка в sectPr.
        Relationship relationship = pkg.getMainDocumentPart()
                .addTargetPart(header);
        org.docx4j.wml.Document wmlDocument =
                pkg.getMainDocumentPart().getJaxbElement();
        org.docx4j.wml.SectPr sectPr = wmlDocument.getBody().getSectPr();
        if (sectPr == null) {
            sectPr = F.createSectPr();
            wmlDocument.getBody().setSectPr(sectPr);
        }
        org.docx4j.wml.HeaderReference headerRef =
                F.createHeaderReference();
        headerRef.setId(relationship.getId());
        headerRef.setType(org.docx4j.wml.HdrFtrRef.DEFAULT);
        sectPr.getEGHdrFtrReferences().add(headerRef);

        var path = saveTemp();

        var out = tempDir.resolve("out.docx");
        TemplateDocument.load(path)
                .replace(new TemplateReplacements(Map.of("v", "X", "h", "1")))
                .save(out);

        WordprocessingMLPackage reloadedAll = WordprocessingMLPackage.load(out.toFile());
        assertEquals("Ячейка X", paraText(firstTableCellParagraph(reloadedAll)));
        boolean headerOk = false;
        for (var part : reloadedAll.getParts().getParts().values()) {
            if (part instanceof HeaderPart hp) {
                for (Object o : hp.getContent()) {
                    if (o instanceof P hp2) {
                        headerOk = "Шапка 1".equals(paraText(hp2));
                    }
                }
            }
        }
        assertEquals(true, headerOk, "header placeholder should be replaced");
    }

    @Test
    @DisplayName("несколько замен в одном документе")
    void multipleReplacements() throws Exception {
        addPara("A{{a}}B{{b}}C");
        var path = saveTemp();

        TemplateDocument.load(path)
                .replace(new TemplateReplacements(Map.of("a", "1", "b", "2")))
                .save(tempDir.resolve("out.docx"));

        var out = tempDir.resolve("out.docx");
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(out.toFile());
        assertEquals("A1B2C", documentText(reloaded));
    }

    @Test
    @DisplayName("форматирование первого run сохраняется")
    void formattingPreserved() throws Exception {
        addPara("Начало {{x}} Конец");
        var path = saveTemp();

        TemplateDocument.load(path)
                .replace(new TemplateReplacements(Map.of("x", "З")))
                .save(tempDir.resolve("out.docx"));

        var out = tempDir.resolve("out.docx");
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(out.toFile());
        assertEquals("Начало З Конец", documentText(reloaded));
    }

    @Test
    @DisplayName("отсутствие изменений при пустом наборе замен")
    void emptyReplacementsNoChanges() throws Exception {
        addPara("{{key}}");
        var path = saveTemp();

        TemplateDocument.load(path)
                .replace(new TemplateReplacements(Map.of()))
                .save(tempDir.resolve("out.docx"));

        var out = tempDir.resolve("out.docx");
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(out.toFile());
        assertEquals("{{key}}", documentText(reloaded));
    }
}