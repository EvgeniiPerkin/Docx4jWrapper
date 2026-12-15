package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.docx4j.dml.wordprocessingDrawing.Anchor;
import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.docx4j.dml.wordprocessingDrawing.STRelFromH;
import org.docx4j.dml.wordprocessingDrawing.STRelFromV;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import jakarta.xml.bind.JAXBElement;
import ru.dev.docx4j_wrapper.builder.ContentBuilder;
import ru.dev.docx4j_wrapper.builder.ImageContentBuilder;
import ru.dev.docx4j_wrapper.content.ImageContent;
import ru.dev.docx4j_wrapper.content.InlineImage;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.enums.ImagePlacement;
import ru.dev.docx4j_wrapper.settings.enums.WrapType;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;

/**
 * Интеграционные тесты изображений через публичный API:
 * ContentBuilder.add(ImageContent) -> save -> load.
 */
@DisplayName("Интеграционные тесты изображений")
class ImageContentIntegrationTest {

    /** Валидный PNG 1x1. */
    private static final byte[] PNG_1X1 =
            java.util.Base64.getDecoder().decode(
                    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJ"
                    + "AAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    private DocumentContext context;
    private ContentBuilder contentBuilder;

    @BeforeEach
    void setUp() throws Exception {
        context = DocumentFactory.create();
        contentBuilder = new ContentBuilder(context);
    }

    private static ImageContent image(String name, String altText,
            long widthEmu, long heightEmu) {
        return ImageContentBuilder.create()
                .data(PNG_1X1)
                .name(name)
                .altText(altText)
                .widthEmu(widthEmu)
                .heightEmu(heightEmu)
                .build();
    }

    @Test
    @DisplayName("Несколько изображений сохраняются и перезагружаются с корректными размерами")
    void multipleImagesSurviveSaveReload(@TempDir Path tempDir) throws Exception {
        contentBuilder.add(image("a.png", "Первое", 3810000L, 2857500L));
        contentBuilder.add(image("b.png", "Второе", 914400L, 914400L));

        Path file = tempDir.resolve("images.docx");
        context.getWordPackage().save(file.toFile());

        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file.toFile());

        // Две media-части.
        long mediaParts = reloaded.getParts().getParts().values().stream()
                .filter(part -> part.getPartName().toString()
                        .startsWith("/word/media/"))
                .count();
        assertEquals(2L, mediaParts);

        // Два inline-изображения в body с корректными размерами.
        List<Inline> inlines = extractInlines(reloaded);
        assertEquals(2, inlines.size());

        assertEquals(3810000L, inlines.get(0).getExtent().getCx());
        assertEquals(2857500L, inlines.get(0).getExtent().getCy());
        assertEquals("a.png", inlines.get(0).getDocPr().getName());
        assertEquals("Первое", inlines.get(0).getDocPr().getDescr());

        assertEquals(914400L, inlines.get(1).getExtent().getCx());
        assertEquals(914400L, inlines.get(1).getExtent().getCy());
        assertEquals("b.png", inlines.get(1).getDocPr().getName());

        // Нет конфликтов id.
        Set<Long> ids = new HashSet<>();
        for (Inline inline : inlines) {
            assertTrue(ids.add(inline.getDocPr().getId()),
                    "Duplicate docPr id: " + inline.getDocPr().getId());
        }
    }

    private static ImageContent floatingImage(String name, String altText,
            long x, long y, WrapType wrapType) {
        return ImageContentBuilder.create()
                .data(PNG_1X1)
                .name(name)
                .altText(altText)
                .widthEmu(3810000L)
                .heightEmu(2857500L)
                .placement(ImagePlacement.FLOATING)
                .horizontalPositionEmu(x)
                .verticalPositionEmu(y)
                .wrapType(wrapType)
                .build();
    }

    @Test
    @DisplayName("Несколько FLOATING-изображений переживают save/load: anchor, координаты, обтекание")
    void floatingImagesSurviveSaveReload(@TempDir Path tempDir) throws Exception {
        contentBuilder.add(floatingImage("sq.png", "Квадрат", 914400L, 1828800L, WrapType.SQUARE));
        contentBuilder.add(floatingImage("tight.png", "Плотное", 0L, 0L, WrapType.TIGHT));
        contentBuilder.add(floatingImage("tb.png", "Сверху и снизу", 2743200L, 914400L, WrapType.TOP_AND_BOTTOM));
        contentBuilder.add(floatingImage("behind.png", "Позади", 1828800L, 2743200L, WrapType.BEHIND_TEXT));
        contentBuilder.add(floatingImage("front.png", "Впереди", 3657600L, 0L, WrapType.IN_FRONT_OF_TEXT));

        Path file = tempDir.resolve("floating.docx");
        context.getWordPackage().save(file.toFile());
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file.toFile());

        long mediaParts = reloaded.getParts().getParts().values().stream()
                .filter(part -> part.getPartName().toString()
                        .startsWith("/word/media/"))
                .count();
        assertEquals(5L, mediaParts);

        List<Anchor> anchors = extractAnchors(reloaded);
        assertEquals(5, anchors.size());
        assertEquals(0, extractInlines(reloaded).size());

        long[] xs = {914400L, 0L, 2743200L, 1828800L, 3657600L};
        long[] ys = {1828800L, 0L, 914400L, 2743200L, 0L};
        for (int i = 0; i < anchors.size(); i++) {
            Anchor anchor = anchors.get(i);
            assertEquals(STRelFromH.PAGE, anchor.getPositionH().getRelativeFrom());
            assertEquals(STRelFromV.PAGE, anchor.getPositionV().getRelativeFrom());
            assertEquals(xs[i], anchor.getPositionH().getPosOffset().longValue());
            assertEquals(ys[i], anchor.getPositionV().getPosOffset().longValue());
            assertEquals(3810000L, anchor.getExtent().getCx());
            assertEquals(2857500L, anchor.getExtent().getCy());
            assertNotNull(anchor.getGraphic());
            assertNotNull(anchor.getGraphic().getGraphicData().getPic());
            assertNotNull(anchor.getGraphic().getGraphicData().getPic()
                    .getBlipFill().getBlip().getEmbed());
        }

        // Обтекание: у каждого варианта свой wrap-элемент.
        assertNotNull(anchors.get(0).getWrapSquare());
        assertNotNull(anchors.get(1).getWrapTight());
        assertNotNull(anchors.get(2).getWrapTopAndBottom());
        assertNotNull(anchors.get(3).getWrapThrough());
        assertNotNull(anchors.get(4).getWrapThrough());

        // behindDoc только у BEHIND_TEXT.
        assertTrue(anchors.get(3).isBehindDoc());
        assertFalse(anchors.get(0).isBehindDoc());
        assertFalse(anchors.get(1).isBehindDoc());
        assertFalse(anchors.get(2).isBehindDoc());
        assertFalse(anchors.get(4).isBehindDoc());

        // name, altText, уникальность id.
        assertEquals("sq.png", anchors.get(0).getDocPr().getName());
        assertEquals("Квадрат", anchors.get(0).getDocPr().getDescr());
        Set<Long> ids = new HashSet<>();
        for (Anchor anchor : anchors) {
            assertTrue(ids.add(anchor.getDocPr().getId()),
                    "Duplicate docPr id: " + anchor.getDocPr().getId());
        }
    }

    @Test
    @DisplayName("Смешанный документ INLINE + FLOATING: inline и anchor сохраняются раздельно")
    void mixedInlineAndFloatingSurviveSaveReload(@TempDir Path tempDir) throws Exception {
        contentBuilder.add(image("inline.png", "Inline", 914400L, 914400L));
        contentBuilder.add(floatingImage("float.png", "Float", 914400L, 914400L, WrapType.SQUARE));

        Path file = tempDir.resolve("mixed.docx");
        context.getWordPackage().save(file.toFile());
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file.toFile());

        List<Inline> inlines = extractInlines(reloaded);
        List<Anchor> anchors = extractAnchors(reloaded);
        assertEquals(1, inlines.size());
        assertEquals(1, anchors.size());

        assertEquals("inline.png", inlines.get(0).getDocPr().getName());
        assertEquals(914400L, inlines.get(0).getExtent().getCx());

        Anchor anchor = anchors.get(0);
        assertEquals("float.png", anchor.getDocPr().getName());
        assertEquals(STRelFromH.PAGE, anchor.getPositionH().getRelativeFrom());
        assertEquals(914400L, anchor.getPositionH().getPosOffset().longValue());
        assertNotNull(anchor.getWrapSquare());
        assertNotNull(anchor.getGraphic().getGraphicData().getPic()
                .getBlipFill().getBlip().getEmbed());

        assertNotEquals(inlines.get(0).getDocPr().getId(),
                anchor.getDocPr().getId());
    }

    private List<Anchor> extractAnchors(WordprocessingMLPackage wordPackage) {
        return wordPackage.getMainDocumentPart()
                .getJaxbElement().getBody().getContent().stream()
                .filter(element -> element instanceof org.docx4j.wml.P)
                .map(element -> (org.docx4j.wml.P) element)
                .flatMap(p -> p.getContent().stream())
                .filter(element -> element instanceof org.docx4j.wml.R)
                .flatMap(r -> ((org.docx4j.wml.R) r).getContent().stream())
                .map(element -> element instanceof JAXBElement<?> jaxb
                        ? jaxb.getValue() : element)
                .filter(value -> value instanceof org.docx4j.wml.Drawing)
                .map(value -> (org.docx4j.wml.Drawing) value)
                .flatMap(drawing -> drawing.getAnchorOrInline().stream())
                .map(element -> element instanceof JAXBElement<?> jaxb
                        ? jaxb.getValue() : element)
                .filter(Anchor.class::isInstance)
                .map(Anchor.class::cast)
                .toList();
    }

    @Test
    @DisplayName("Изображение вставляется до sectPr, а не после")
    void imageIsInsertedBeforeSectPr() {
        contentBuilder.add(image("a.png", null, 914400L, 914400L));

        List<Object> bodyContent = context.getMainDocumentPart()
                .getJaxbElement().getBody().getContent();

        // Секция остаётся последней: либо sectPr — прямой элемент Body
        // (не входит в content), либо секционный абзац — самый последний.
        org.docx4j.wml.Body body = context.getMainDocumentPart()
                .getJaxbElement().getBody();

        int drawingIndex = bodyContent.indexOf(findDrawingParagraph(bodyContent));
        assertTrue(drawingIndex >= 0, "Drawing paragraph should be present");

        for (int i = bodyContent.size() - 1; i > drawingIndex; i--) {
            if (bodyContent.get(i) instanceof org.docx4j.wml.P p
                    && p.getPPr() != null && p.getPPr().getSectPr() != null) {
                throw new AssertionError(
                        "SectPr paragraph found after the drawing");
            }
        }

        if (body.getSectPr() != null) {
            // Прямой sectPr Body: изображение добавлено корректно,
            // т.к. sectPr не участвует в индексации content.
            assertNotNull(body.getSectPr());
        }
    }

    private Object findDrawingParagraph(List<Object> bodyContent) {
        for (Object element : bodyContent) {
            if (element instanceof org.docx4j.wml.P p) {
                for (Object inner : p.getContent()) {
                    if (inner instanceof org.docx4j.wml.R r) {
                        for (Object runElement : r.getContent()) {
                            Object value = runElement instanceof JAXBElement<?> jaxb
                                    ? jaxb.getValue() : runElement;
                            if (value instanceof org.docx4j.wml.Drawing drawing
                                    && !drawing.getAnchorOrInline().isEmpty()) {
                                return p;
                            }
                        }
                    }
                }
            }
        }
        throw new AssertionError("No drawing paragraph found");
    }

    @Test
    @DisplayName("Абзац text → inline-image → text переживает save/load: порядок и содержимое")
    void inlineImageInParagraphSurviveSaveReload(@TempDir Path tempDir) throws Exception {
        ParagraphContent paragraph = ParagraphContent.of(List.of(
                new TextRun("До ", null),
                new InlineImage(PNG_1X1, "mid.png", "Середина", 914400L, 914400L),
                new TextRun(" После", null)
        ), null);
        contentBuilder.add(paragraph);

        Path file = tempDir.resolve("para-inline.docx");
        context.getWordPackage().save(file.toFile());

        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file.toFile());

        // Media-часть изображения сохранена.
        long mediaParts = reloaded.getParts().getParts().values().stream()
                .filter(part -> part.getPartName().toString()
                        .startsWith("/word/media/"))
                .count();
        assertEquals(1L, mediaParts);

        // Порядок элементов абзаца сохранён: R(text), R(drawing), R(text).
        org.docx4j.wml.P para = reloaded.getMainDocumentPart()
                .getJaxbElement().getBody().getContent().stream()
                .filter(element -> element instanceof org.docx4j.wml.P)
                .map(element -> (org.docx4j.wml.P) element)
                .findFirst()
                .orElseThrow();

        List<org.docx4j.wml.R> runs = para.getContent().stream()
                .filter(element -> element instanceof org.docx4j.wml.R)
                .map(element -> (org.docx4j.wml.R) element)
                .toList();
        assertEquals(3, runs.size());

        assertEquals("До ", textOf(runs.get(0)));
        assertEquals(" После", textOf(runs.get(2)));

        // В середине — drawing с inline и корректными размерами.
        List<Inline> inlines = extractInlines(reloaded);
        assertEquals(1, inlines.size());
        assertEquals(914400L, inlines.get(0).getExtent().getCx());
        assertEquals("mid.png", inlines.get(0).getDocPr().getName());
    }

    private static String textOf(org.docx4j.wml.R run) {
        return run.getContent().stream()
                .map(element -> element instanceof JAXBElement<?> jaxb
                        ? jaxb.getValue() : element)
                .filter(org.docx4j.wml.Text.class::isInstance)
                .map(value -> ((org.docx4j.wml.Text) value).getValue())
                .findFirst()
                .orElse("");
    }

    private List<Inline> extractInlines(WordprocessingMLPackage wordPackage) {
        return wordPackage.getMainDocumentPart()
                .getJaxbElement().getBody().getContent().stream()
                .filter(element -> element instanceof org.docx4j.wml.P)
                .map(element -> (org.docx4j.wml.P) element)
                .flatMap(p -> p.getContent().stream())
                .filter(element -> element instanceof org.docx4j.wml.R)
                .flatMap(r -> ((org.docx4j.wml.R) r).getContent().stream())
                .map(element -> element instanceof JAXBElement<?> jaxb
                        ? jaxb.getValue() : element)
                .filter(value -> value instanceof org.docx4j.wml.Drawing)
                .map(value -> (org.docx4j.wml.Drawing) value)
                .flatMap(drawing -> drawing.getAnchorOrInline().stream())
                .map(element -> element instanceof JAXBElement<?> jaxb
                        ? jaxb.getValue() : element)
                .filter(Inline.class::isInstance)
                .map(Inline.class::cast)
                .toList();
    }
}