package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.OutputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.openpackaging.parts.relationships.RelationshipsPart;
import org.docx4j.relationships.Relationship;
import org.docx4j.wml.Hdr;
import org.docx4j.wml.HdrFtrRef;
import org.docx4j.wml.P;
import org.docx4j.wml.SectPr;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.HeaderBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.content.HeaderContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.template.TemplateReplacements;

/**
 * Round-trip тест гиперссылок: ссылка в теле документа, ссылка
 * в колонтитуле (relationship в своём part), плейсхолдер внутри
 * ссылки, перезагрузка DOCX и проверка relationship.
 */
@DisplayName("Round-trip: гиперссылки")
class HyperlinkRoundTripTest {

    private static final String HYPERLINK_TYPE =
            "http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink";

    @Test
    @DisplayName("Ссылка в теле и в header переживают сохранение и загрузку DOCX")
    void hyperlink_roundTrip() throws Exception {
        DocumentContext context = DocumentFactory.create();
        Docx4jDocumentWiring wiring =
                new Docx4jDocumentWiring(context, Set.of());

        // Ссылка в теле документа (с плейсхолдером в тексте).
        Object bodyParagraph = wiring.contentApplier().apply(
                new ParagraphBuilder()
                        .text("Перейти на ")
                        .hyperlink("{{site}}", URI.create("https://example.com"))
                        .build());
        context.getMainDocumentPart().getJaxbElement()
                .getBody().getContent().add(bodyParagraph);

        // Ссылка в header: relationship должен остаться в header.xml.rels.
        HeaderContent header = new HeaderBuilder()
                .add(new ParagraphBuilder()
                        .hyperlink("Документация",
                                URI.create("https://docs.example.com"))
                        .build())
                .build();
        PartName headerPartName = new PartName("/word/header1.xml");
        HeaderPart headerPart = new Docx4jHeaderFooterApplier(
                        wiring.contentApplier())
                .createHeaderPart(header, headerPartName);

        MainDocumentPart mainPart = context.getMainDocumentPart();
        SectPr sectPr = getOrCreateBodySectPr(mainPart);
        new Docx4jHeaderFooterPartFactory()
                .addHeaderPart(mainPart, headerPart, sectPr, HdrFtrRef.DEFAULT);

        Path file = Paths.get("target", "test-docs",
                "hyperlink-roundtrip.docx");
        Files.createDirectories(file.getParent());
        Files.deleteIfExists(file);
        try (OutputStream out = Files.newOutputStream(file)) {
            context.getWordPackage().save(out);
        }

        // 1. Перезагрузка и замена плейсхолдера внутри ссылки.
        WordprocessingMLPackage reloaded =
                WordprocessingMLPackage.load(file.toFile());

        int replaced = new Docx4jTextReplacer(reloaded,
                new TemplateReplacements(Map.of("site", "example.com")))
                .replace();
        assertEquals(1, replaced,
                "Плейсхолдер внутри гиперссылки должен быть заменён");

        // 2. Тело: hyperlink с r:id → relationship в document.xml.rels.
        MainDocumentPart reloadedMain = reloaded.getMainDocumentPart();
        P bodyParagraphEl = firstHyperlinkParagraph(
                reloadedMain.getJaxbElement().getBody().getContent());
        assertNotNull(bodyParagraphEl,
                "В теле документа должен быть абзац с w:hyperlink");

        String bodyRelId = bodyParagraphEl.getContent().stream()
                .map(HyperlinkRoundTripTest::unwrap)
                .filter(P.Hyperlink.class::isInstance)
                .map(P.Hyperlink.class::cast)
                .findFirst().orElseThrow().getId();
        assertNotNull(bodyRelId, "w:hyperlink должен содержать r:id");

        Relationship bodyRel = reloadedMain.getRelationshipsPart()
                .getRelationshipByID(bodyRelId);
        assertNotNull(bodyRel,
                "В document.xml.rels должна быть relationship для ссылки");
        assertEquals(HYPERLINK_TYPE, bodyRel.getType());
        assertEquals("https://example.com", bodyRel.getTarget());
        assertEquals("External", bodyRel.getTargetMode());

        // 3. Header: relationship в своём relationships part.
        HeaderPart reloadedHeader = (HeaderPart) reloaded.getParts()
                .get(headerPartName);
        assertNotNull(reloadedHeader,
                "HeaderPart должен присутствовать в перезагруженном пакете");

        Hdr hdr = reloadedHeader.getJaxbElement();
        P.Hyperlink headerLink = hdr.getContent().stream()
                .map(HyperlinkRoundTripTest::unwrap)
                .filter(P.class::isInstance)
                .map(P.class::cast)
                .flatMap(p -> p.getContent().stream())
                .map(HyperlinkRoundTripTest::unwrap)
                .filter(P.Hyperlink.class::isInstance)
                .map(P.Hyperlink.class::cast)
                .findFirst().orElse(null);
        assertNotNull(headerLink,
                "В header должен быть w:hyperlink");

        RelationshipsPart headerRels =
                reloadedHeader.getRelationshipsPart(false);
        assertNotNull(headerRels,
                "У HeaderPart должна быть часть relationships");
        Relationship headerRel = headerRels
                .getRelationshipByID(headerLink.getId());
        assertNotNull(headerRel,
                "В header.xml.rels должна быть relationship для ссылки");
        assertEquals("https://docs.example.com", headerRel.getTarget());
        assertEquals("External", headerRel.getTargetMode());

        // 4. Проверка ZIP: rels-файлы содержат ссылки.
        try (java.util.zip.ZipFile zip =
                     new java.util.zip.ZipFile(file.toFile())) {
            assertNotNull(zip.getEntry("word/_rels/document.xml.rels"));
            assertNotNull(zip.getEntry("word/_rels/header1.xml.rels"));
        }
    }

    /** Первый абзац с {@code w:hyperlink} из списка содержимого. */
    private static P firstHyperlinkParagraph(List<Object> content) {
        return content.stream()
                .map(HyperlinkRoundTripTest::unwrap)
                .filter(P.class::isInstance)
                .map(P.class::cast)
                .filter(p -> p.getContent().stream()
                        .anyMatch(o -> unwrap(o) instanceof P.Hyperlink))
                .findFirst().orElse(null);
    }

    /** Снимает обёртку {@code JAXBElement}, если элемент в ней. */
    private static Object unwrap(Object element) {
        if (element instanceof jakarta.xml.bind.JAXBElement<?> je) {
            return je.getValue();
        }
        return element;
    }

    /** {@code w:sectPr} тела документа; создаётся, если отсутствует. */
    private static SectPr getOrCreateBodySectPr(MainDocumentPart mainPart) {
        SectPr sectPr = mainPart.getJaxbElement().getBody().getSectPr();
        if (sectPr == null) {
            sectPr = org.docx4j.jaxb.Context.getWmlObjectFactory()
                    .createSectPr();
            mainPart.getJaxbElement().getBody().setSectPr(sectPr);
        }
        return sectPr;
    }
}