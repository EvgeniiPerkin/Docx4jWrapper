package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.docx4j.wml.Drawing;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.Text;

import jakarta.xml.bind.JAXBElement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.ImageContent;
import ru.dev.docx4j_wrapper.content.InlineImage;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.ParagraphSettings;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.ImagePlacement;

/**
 * Тесты абзаца с inline-изображениями.
 *
 * Проверяем: порядок text→image→text, уникальность id, сохранение
 * стилей текста и абзаца, работу через {@link Docx4jContentApplier}.
 */
@DisplayName("Тесты абзаца с inline-изображениями")
class Docx4jParagraphApplierInlineImageTest {

    private DocumentContext context;
    private Docx4jContentApplier contentApplier;

    /** Валидный PNG 1x1. */
    private static final byte[] PNG_1X1 =
            java.util.Base64.getDecoder().decode(
                    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJ"
                    + "AAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    private static ParagraphSettings emptySettings() {
        return new ParagraphSettings(
                null, null, null, null, null, null, null, null, null);
    }

    @BeforeEach
    void setUp() throws Exception {
        context = DocumentFactory.create();
        contentApplier = new Docx4jContentApplier(context);
    }

    private static Inline extractInline(Object runOrDrawing) {
        Object element = runOrDrawing;
        if (element instanceof JAXBElement<?> jaxb) {
            element = jaxb.getValue();
        }
        Drawing drawing;
        if (element instanceof R run) {
            Object inner = run.getContent().get(0);
            if (inner instanceof JAXBElement<?> jaxb) {
                inner = jaxb.getValue();
            }
            drawing = (Drawing) inner;
        } else {
            drawing = (Drawing) element;
        }
        Object anchorOrInline = drawing.getAnchorOrInline().get(0);
        if (anchorOrInline instanceof JAXBElement<?> jaxb) {
            anchorOrInline = jaxb.getValue();
        }
        return (Inline) anchorOrInline;
    }

    private static InlineImage image(String name) {
        return new InlineImage(PNG_1X1, name, name, 3810000L, 2857500L);
    }

    @Test
    @DisplayName("text → image → text: порядок элементов в JAXB-модели")
    void apply_preservesTextImageTextOrder() {
        ParagraphContent content = ParagraphContent.of(List.of(
                new TextRun("До", null),
                image("a.png"),
                new TextRun("После", null)
        ), emptySettings());

        P paragraph = (P) contentApplier.apply(content);

        List<Object> children = paragraph.getContent();
        assertEquals(3, children.size());
        assertTrue(children.get(0) instanceof R);
        assertTrue(children.get(1) instanceof R);
        assertTrue(children.get(2) instanceof R);

        R first = (R) children.get(0);
        assertEquals("До", ((Text) first.getContent().get(0)).getValue());

        assertNotNull(extractInline(children.get(1)));

        R last = (R) children.get(2);
        assertEquals("После", ((Text) last.getContent().get(0)).getValue());
    }

    @Test
    @DisplayName("Несколько изображений получают уникальные docPrId")
    void apply_multipleImagesHaveUniqueIds() {
        ParagraphContent content = ParagraphContent.of(List.of(
                image("a.png"),
                image("b.png"),
                image("c.png")
        ), emptySettings());

        P paragraph = (P) contentApplier.apply(content);

        long first = extractInline(paragraph.getContent().get(0))
                .getDocPr().getId();
        long second = extractInline(paragraph.getContent().get(1))
                .getDocPr().getId();
        long third = extractInline(paragraph.getContent().get(2))
                .getDocPr().getId();
        assertEquals(first + 1, second);
        assertEquals(second + 1, third);
    }

    @Test
    @DisplayName("Inline и floating изображения работают через старый ImageContent")
    void apply_oldImageContentStillWorks() {
        // Standalone INLINE.
        ImageContent inlineContent = new ImageContent(
                PNG_1X1, "a.png", "A", 3810000L, 2857500L,
                ImagePlacement.INLINE, null, null, null);
        P inlineParagraph = (P) contentApplier.apply(inlineContent);
        assertNotNull(extractInline(inlineParagraph.getContent().get(0)));

        // Standalone FLOATING.
        ImageContent floatingContent = new ImageContent(
                PNG_1X1, "b.png", "B", 3810000L, 2857500L,
                ImagePlacement.FLOATING, 914400L, 914400L,
                ru.dev.docx4j_wrapper.settings.enums.WrapType.SQUARE);
        P floatingParagraph = (P) contentApplier.apply(floatingContent);
        Object element = ((R) floatingParagraph.getContent().get(0))
                .getContent().get(0);
        if (element instanceof JAXBElement<?> jaxb) {
            element = jaxb.getValue();
        }
        Drawing drawing = (Drawing) element;
        assertNotNull(drawing.getAnchorOrInline().get(0));
    }

    @Test
    @DisplayName("Стили текста до и после изображения не теряются")
    void apply_textStylesPreservedAroundImage() {
        TextStyle bold = new TextStyle(
                null, null, true, null, null, null);
        TextStyle italic = new TextStyle(
                null, null, null, true, null, null);

        ParagraphContent content = ParagraphContent.of(List.of(
                new TextRun("До", bold),
                image("a.png"),
                new TextRun("После", italic)
        ), emptySettings());

        P paragraph = (P) contentApplier.apply(content);

        R before = (R) paragraph.getContent().get(0);
        assertNotNull(before.getRPr());
        assertNotNull(before.getRPr().getB());

        R after = (R) paragraph.getContent().get(2);
        assertNotNull(after.getRPr());
        assertNotNull(after.getRPr().getI());
    }

    @Test
    @DisplayName("Inline-изображение работает вместе с pStyle абзаца")
    void apply_worksWithParagraphStyle() {
        ParagraphSettings settings = new ParagraphSettings(
                null, null, null, null, null, null, null, null, "Heading1");
        ParagraphContent content = ParagraphContent.of(List.of(
                new TextRun("Заголовок с картинкой", null),
                image("a.png")
        ), settings);

        // Регистрируем стиль, как это делает DocumentApplier.
        Docx4jParagraphApplier applier = new Docx4jParagraphApplier(
                null, java.util.Set.of("Heading1"),
                new Docx4jInlineImageFactory(context));

        P paragraph = applier.apply(content);

        assertEquals("Heading1", paragraph.getPPr().getPStyle().getVal());
        assertEquals(2, paragraph.getContent().size());
        assertNotNull(extractInline(paragraph.getContent().get(1)));
    }

    @Test
    @DisplayName("Inline-изображение работает с прямым форматированием абзаца")
    void apply_worksWithDirectParagraphFormatting() {
        ParagraphSettings settings = new ParagraphSettings(
                ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment.CENTER,
                null, null, null, null, null, null);
        ParagraphContent content = ParagraphContent.of(List.of(
                image("a.png")
        ), settings);

        P paragraph = (P) contentApplier.apply(content);

        assertEquals(
                org.docx4j.wml.JcEnumeration.CENTER,
                paragraph.getPPr().getJc().getVal());
        assertEquals(1, paragraph.getContent().size());
    }

    @Test
    @DisplayName("InlineImage без фабрики — IllegalStateException")
    void apply_withoutFactory_throwsIllegalState() {
        ParagraphContent content = ParagraphContent.of(List.of(
                image("a.png")
        ), emptySettings());

        Docx4jParagraphApplier applier = new Docx4jParagraphApplier();

        assertThrows(IllegalStateException.class, () -> applier.apply(content));
    }
}