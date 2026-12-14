package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import jakarta.xml.bind.JAXBElement;
import ru.dev.docx4j_wrapper.builder.ContentBuilder;
import ru.dev.docx4j_wrapper.builder.ImageContentBuilder;
import ru.dev.docx4j_wrapper.content.ImageContent;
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