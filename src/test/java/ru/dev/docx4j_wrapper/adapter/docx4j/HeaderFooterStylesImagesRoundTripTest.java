package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.docx4j.jaxb.Context;
import org.docx4j.openpackaging.contenttype.ContentTypeManager;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.BinaryPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.openpackaging.parts.relationships.RelationshipsPart;
import org.docx4j.relationships.Relationship;
import org.docx4j.wml.Drawing;
import org.docx4j.wml.Hdr;
import org.docx4j.wml.HdrFtrRef;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.SectPr;

import jakarta.xml.bind.JAXBElement;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.HeaderBuilder;
import ru.dev.docx4j_wrapper.builder.ImageContentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.content.HeaderContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;

/**
 * Round-trip тест: стили и изображения в колонтитулах → DOCX →
 * перезагрузка → проверка на повторно импортированном документе.
 *
 * <p>Проверяется именно повторный импорт: файл сохраняется в
 * {@code target/test-docs/} и загружается заново через docx4j.
 * Директория {@code target/} игнорируется Git — бинарный DOCX
 * в репозиторий не попадает.</p>
 *
 * <p>Второй тест проверяет всю цепочку ресурсов изображения
 * {@code wp:inline → a:blip@r:embed → header1.xml.rels →
 * word/media/image*.png}: наличие {@code wp:inline} само по себе
 * не гарантирует, что Word сможет отобразить рисунок.</p>
 */
@DisplayName("Round-trip: стили и изображения в колонтитулах")
class HeaderFooterStylesImagesRoundTripTest {

    /** PNG 1x1. */
    private static final byte[] PNG_1X1 = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJ"
                    + "AAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    /** Тип relationship изображения в OPC. */
    private static final String IMAGE_RELATIONSHIP_TYPE =
            "http://schemas.openxmlformats.org/officeDocument/2006/relationships/image";

    @Test
    @DisplayName("Header со стилем и изображением переживает сохранение и загрузку DOCX")
    void headerWithStyleAndImage_roundTrip() throws Exception {
        RoundTrip rt = buildSaveReload();

        assertTrue(Files.exists(rt.file()), "DOCX-файл должен быть создан");
        assertTrue(Files.size(rt.file()) > 0, "DOCX-файл не должен быть пустым");

        Hdr hdr = rt.reloadedHeaderPart().getJaxbElement();
        assertNotNull(hdr, "w:hdr не должен быть пустым");

        boolean hasQuoteStyle = paragraphs(hdr)
                .map(P::getPPr)
                .filter(ppr -> ppr != null && ppr.getPStyle() != null)
                .anyMatch(pStyle -> "Quote".equals(
                        pStyle.getPStyle().getVal()));
        assertTrue(hasQuoteStyle,
                "В перезагруженном header должен быть w:pStyle со значением Quote");

        assertNotNull(rt.inline(),
                "В перезагруженном header должен быть w:drawing с wp:inline");
    }

    @Test
    @DisplayName("Цепочка ресурсов изображения после перезагрузки: blip → rels HeaderPart → media")
    void header_imageResourceChain_isCompleteAfterReload() throws Exception {
        RoundTrip rt = buildSaveReload();

        Inline inline = rt.inline();
        assertNotNull(inline, "wp:inline должен присутствовать в перезагруженном header");

        // 1. wp:inline → a:blip@r:embed.
        String embed = inline.getGraphic().getGraphicData().getPic()
                .getBlipFill().getBlip().getEmbed();
        assertNotNull(embed, "wp:inline → a:blip должен содержать r:embed");

        // 2. Relationship с этим ID — именно в HeaderPart.
        RelationshipsPart headerRels =
                rt.reloadedHeaderPart().getRelationshipsPart(false);
        assertNotNull(headerRels,
                "У HeaderPart должна быть часть relationships "
                        + "(ожидался word/_rels/header1.xml.rels)");

        Relationship rel = headerRels.getRelationshipByID(embed);
        assertNotNull(rel,
                "В rels HeaderPart должна быть relationship с id " + embed);

        // 3. Тип relationship — image.
        assertEquals(IMAGE_RELATIONSHIP_TYPE, rel.getType(),
                "Тип relationship должен быть image");

        // 4. Целевая часть существует и является BinaryPart.
        Part targetPart = headerRels.getPart(rel);
        assertNotNull(targetPart,
                "Целевая часть relationship должна существовать в пакете");
        assertInstanceOf(BinaryPart.class, targetPart,
                "Целевая часть relationship должна быть BinaryPart");

        // 5. Бинарные данные ненулевые.
        byte[] data = ((BinaryPart) targetPart).getBytes();
        assertNotNull(data, "Бинарные данные изображения не должны быть null");
        assertTrue(data.length > 0,
                "Бинарные данные изображения не должны быть пустыми");

        // 6. Content type — PNG.
        ContentTypeManager ctm = rt.reloadedPackage().getContentTypeManager();
        String contentType = ctm.getContentType(targetPart.getPartName());
        assertEquals("image/png", contentType,
                "Content type медиа-части должен быть image/png");

        // 7. Проверка DOCX как ZIP-архива.
        try (ZipFile zip = new ZipFile(rt.file().toFile())) {
            ZipEntry relsEntry = zip.getEntry("word/_rels/header1.xml.rels");
            assertNotNull(relsEntry,
                    "DOCX должен содержать word/_rels/header1.xml.rels");

            String relsXml = new String(
                    readAllBytes(zip, relsEntry), StandardCharsets.UTF_8);
            assertTrue(relsXml.contains("Id=\"" + embed + "\""),
                    "word/_rels/header1.xml.rels должен содержать relationship "
                            + "с id " + embed);

            boolean hasMediaPng = zip.stream().anyMatch(entry ->
                    entry.getName().startsWith("word/media/")
                            && entry.getName().endsWith(".png"));
            assertTrue(hasMediaPng,
                    "DOCX должен содержать файл изображения в word/media/");
        }
    }

    @Test
    @DisplayName("Изображение в теле документа: relationship в document.xml.rels")
    void body_imageRelationship_isInMainDocumentPartRels() throws Exception {
        RoundTrip rt = buildSaveReload();

        // Изображение в теле документа (добавлено в buildSaveReload).
        MainDocumentPart reloadedMain =
                rt.reloadedPackage().getMainDocumentPart();

        Inline bodyInline = findFirstInlineInBody(reloadedMain);
        assertNotNull(bodyInline,
                "В теле документа должен быть wp:inline");

        String embed = bodyInline.getGraphic().getGraphicData().getPic()
                .getBlipFill().getBlip().getEmbed();
        assertNotNull(embed, "wp:inline → a:blip должен содержать r:embed");

        RelationshipsPart mainRels =
                reloadedMain.getRelationshipsPart(false);
        assertNotNull(mainRels,
                "У MainDocumentPart должна быть часть relationships");

        Relationship rel = mainRels.getRelationshipByID(embed);
        assertNotNull(rel,
                "В document.xml.rels должна быть relationship с id " + embed);
        assertEquals(IMAGE_RELATIONSHIP_TYPE, rel.getType());

        Part targetPart = mainRels.getPart(rel);
        assertNotNull(targetPart, "Целевая часть relationship должна существовать");
        assertInstanceOf(BinaryPart.class, targetPart);
        assertTrue(((BinaryPart) targetPart).getBytes().length > 0);
    }

    /** Первый {@code wp:inline} из содержимого {@code w:body}. */
    private static Inline findFirstInlineInBody(MainDocumentPart mainPart) {
        return paragraphs(mainPart.getJaxbElement().getBody().getContent())
                .flatMap(p -> p.getContent().stream())
                .filter(R.class::isInstance)
                .map(R.class::cast)
                .flatMap(r -> r.getContent().stream())
                .map(HeaderFooterStylesImagesRoundTripTest::unwrap)
                .filter(Drawing.class::isInstance)
                .map(Drawing.class::cast)
                .flatMap(drawing -> drawing.getAnchorOrInline().stream())
                .map(HeaderFooterStylesImagesRoundTripTest::unwrap)
                .filter(Inline.class::isInstance)
                .map(Inline.class::cast)
                .findFirst()
                .orElse(null);
    }

    /** {@code w:p} из произвольного списка содержимого. */
    private static Stream<P> paragraphs(java.util.List<Object> content) {
        return content.stream()
                .filter(P.class::isInstance)
                .map(P.class::cast);
    }

    // ---------------------------------------------------------------------
    // Сборка, сохранение и перезагрузка
    // ---------------------------------------------------------------------

    /**
     * Результат round-trip: файл, перезагруженный пакет,
     * перезагруженная HeaderPart и первый {@code wp:inline} из неё.
     */
    private record RoundTrip(
            Path file,
            WordprocessingMLPackage reloadedPackage,
            HeaderPart reloadedHeaderPart,
            Inline inline) {
    }

    /**
     * Собирает header (абзац со стилем Quote + inline-изображение),
     * сохраняет DOCX в {@code target/test-docs/} и загружает заново.
     */
    private RoundTrip buildSaveReload() throws Exception {
        DocumentContext context = DocumentFactory.create();
        Docx4jDocumentWiring wiring =
                new Docx4jDocumentWiring(context, Set.of("Quote"));

        HeaderContent header = new HeaderBuilder()
                .add(new ParagraphBuilder()
                        .text("цитата")
                        .style("Quote")
                        .build())
                .add(ImageContentBuilder.create()
                        .data(PNG_1X1)
                        .name("image.png")
                        .altText("изображение")
                        .widthEmu(3810000L)
                        .heightEmu(2857500L)
                        .build())
                .build();

        PartName headerPartName = new PartName("/word/header1.xml");
        HeaderPart headerPart =
                new Docx4jHeaderFooterApplier(wiring.contentApplier())
                        .createHeaderPart(header, headerPartName);

        // Изображение в теле документа: relationship должен
        // остаться в document.xml.rels. Тот же wiring — общий
        // счётчик id для тела и колонтитулов.
        Object bodyParagraph = wiring.contentApplier()
                .apply(new ParagraphBuilder()
                        .text("тело")
                        .addImage(ImageContentBuilder.create()
                                .data(PNG_1X1)
                                .name("body-image.png")
                                .altText("в теле")
                                .widthEmu(3810000L)
                                .heightEmu(2857500L)
                                .build())
                        .build());

        MainDocumentPart bodyPart = context.getMainDocumentPart();
        bodyPart.getJaxbElement().getBody().getContent().add(bodyParagraph);

        // Регистрация части в пакете и ссылка в SectPr —
        // иначе часть не попадёт в сохранённый DOCX.
        MainDocumentPart mainPart = context.getMainDocumentPart();
        SectPr sectPr = getOrCreateBodySectPr(mainPart);
        new Docx4jHeaderFooterPartFactory()
                .addHeaderPart(mainPart, headerPart, sectPr, HdrFtrRef.DEFAULT);

        Path directory = Paths.get("target", "test-docs");
        Files.createDirectories(directory);
        Path file = directory.resolve("header-footer-styles-images.docx");
        Files.deleteIfExists(file);

        try (OutputStream out = Files.newOutputStream(file)) {
            context.getWordPackage().save(out);
        }

        WordprocessingMLPackage reloaded =
                WordprocessingMLPackage.load(file.toFile());
        HeaderPart reloadedPart = (HeaderPart) reloaded.getParts()
                .get(headerPartName);
        assertNotNull(reloadedPart,
                "HeaderPart должен присутствовать в перезагруженном пакете");

        return new RoundTrip(file, reloaded, reloadedPart,
                extractFirstInline(reloadedPart.getJaxbElement()));
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /** Первый {@code wp:inline} из содержимого {@code w:hdr}. */
    private static Inline extractFirstInline(Hdr hdr) {
        return paragraphs(hdr)
                .flatMap(p -> p.getContent().stream())
                .filter(R.class::isInstance)
                .map(R.class::cast)
                .flatMap(r -> r.getContent().stream())
                .map(HeaderFooterStylesImagesRoundTripTest::unwrap)
                .filter(Drawing.class::isInstance)
                .map(Drawing.class::cast)
                .flatMap(drawing -> drawing.getAnchorOrInline().stream())
                .map(HeaderFooterStylesImagesRoundTripTest::unwrap)
                .filter(Inline.class::isInstance)
                .map(Inline.class::cast)
                .findFirst()
                .orElse(null);
    }

    /** Абзацы {@code w:p} из содержимого {@code w:hdr}. */
    private static Stream<P> paragraphs(Hdr hdr) {
        return hdr.getContent().stream()
                .filter(P.class::isInstance)
                .map(P.class::cast);
    }

    /** Снимает обёртку {@code JAXBElement}, если элемент в ней. */
    private static Object unwrap(Object element) {
        if (element instanceof JAXBElement<?> jaxb) {
            return jaxb.getValue();
        }
        return element;
    }

    /** Читает содержимое ZIP-записи целиком. */
    private static byte[] readAllBytes(ZipFile zip, ZipEntry entry)
            throws IOException {
        try (InputStream in = zip.getInputStream(entry)) {
            return in.readAllBytes();
        }
    }

    /** {@code w:sectPr} тела документа; создаётся, если отсутствует. */
    private static SectPr getOrCreateBodySectPr(MainDocumentPart mainPart) {
        ObjectFactory factory = Context.getWmlObjectFactory();
        SectPr sectPr = mainPart.getJaxbElement()
                .getBody().getSectPr();
        if (sectPr == null) {
            sectPr = factory.createSectPr();
            mainPart.getJaxbElement().getBody().setSectPr(sectPr);
        }
        return sectPr;
    }
}