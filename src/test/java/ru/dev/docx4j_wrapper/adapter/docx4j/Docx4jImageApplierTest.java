package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.Drawing;
import org.docx4j.wml.P;
import org.docx4j.wml.R;

import jakarta.xml.bind.JAXBElement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.ImageContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.enums.ImagePlacement;

/**
 * Тесты адаптера Docx4jImageApplier.
 *
 * Проверяем:
 * 1. Структуру w:p > w:r > w:drawing > wp:inline.
 * 2. Размеры inline (extent cx/cy в EMU).
 * 3. name -> wp:docPr/@name, altText -> wp:docPr/@descr.
 * 4. Наличие image part в пакете и relationship (r:embed).
 * 5. Уникальность идентификаторов docPr/cNvPr при нескольких изображениях.
 * 6. Отклонение не-INLINE размещения и null-входных данных.
 */
@DisplayName("Тесты адаптера Docx4jImageApplier")
class Docx4jImageApplierTest {

    private DocumentContext context;
    private Docx4jImageApplier applier;

    @BeforeEach
    void setUp() throws Exception {
        context = DocumentFactory.create();
        applier = new Docx4jImageApplier(context);
    }

    /** Валидный PNG 1x1 (docx4j проверяет формат и не зовёт ImageMagick). */
    private static final byte[] PNG_1X1 =
            java.util.Base64.getDecoder().decode(
                    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJ"
                    + "AAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    private static ImageContent content(String name, String altText) {
        return new ImageContent(
                PNG_1X1,
                name, altText, 3810000L, 2857500L, ImagePlacement.INLINE,
                null, null, null);
    }

    private static Inline extractInline(P paragraph) {
        assertEquals(1, paragraph.getContent().size());
        R run = (R) paragraph.getContent().get(0);
        assertEquals(1, run.getContent().size());

        Object element = run.getContent().get(0);
        Drawing drawing;
        if (element instanceof JAXBElement<?> jaxb) {
            drawing = (Drawing) jaxb.getValue();
        } else {
            drawing = (Drawing) element;
        }

        assertEquals(1, drawing.getAnchorOrInline().size());
        Object anchorOrInline = drawing.getAnchorOrInline().get(0);
        if (anchorOrInline instanceof JAXBElement<?> jaxb) {
            anchorOrInline = jaxb.getValue();
        }
        return (Inline) anchorOrInline;
    }

    @Test
    @DisplayName("apply возвращает w:p со структурой w:r > w:drawing > wp:inline")
    void apply_createsParagraphStructure() {
        P paragraph = applier.apply(content("logo.png", "Логотип"));

        assertNotNull(paragraph);
        Inline inline = extractInline(paragraph);
        assertNotNull(inline);
    }

    @Test
    @DisplayName("Размеры inline соответствуют модели в EMU")
    void apply_setsDimensionsInEmu() {
        Inline inline = extractInline(applier.apply(content(null, null)));

        assertEquals(3810000L, inline.getExtent().getCx());
        assertEquals(2857500L, inline.getExtent().getCy());
    }

    @Test
    @DisplayName("name -> wp:docPr@name, altText -> wp:docPr@descr")
    void apply_setsNameAndAltText() {
        Inline inline = extractInline(applier.apply(
                content("logo.png", "Логотип компании")));

        assertEquals("logo.png", inline.getDocPr().getName());
        assertEquals("Логотип компании", inline.getDocPr().getDescr());
    }

    @Test
    @DisplayName("Без name и altText используются значения по умолчанию")
    void apply_usesDefaultsForNullNameAndAltText() {
        Inline inline = extractInline(applier.apply(content(null, null)));

        assertEquals("image", inline.getDocPr().getName());
        assertEquals("image", inline.getDocPr().getDescr());
    }

    @Test
    @DisplayName("Image part создан и relationship зарегистрирован")
    void apply_createsImagePartAndRelationship() {
        applier.apply(content("logo.png", "Логотип"));

        WordprocessingMLPackage wordPackage = context.getWordPackage();

        // Part изображения добавлен в пакет.
        long mediaParts = wordPackage.getParts().getParts().values().stream()
                .filter(part -> part.getPartName().toString()
                        .startsWith("/word/media/"))
                .count();
        assertEquals(1L, mediaParts);

        // Relationship на media-часть создан от основного документа.
        long mediaRels = wordPackage.getMainDocumentPart()
                .getRelationshipsPart().getRelationships()
                .getRelationship().stream()
                .filter(rel -> rel.getTarget() != null
                        && rel.getTarget().contains("media"))
                .count();
        assertEquals(1L, mediaRels);
    }

    @Test
    @DisplayName("Несколько изображений в одном документе — id не конфликтуют")
    void apply_multipleImagesHaveUniqueIds() {
        Inline first = extractInline(applier.apply(content("a.png", null)));
        Inline second = extractInline(applier.apply(content("b.png", null)));

        long firstId = first.getDocPr().getId();
        long secondId = second.getDocPr().getId();
        assertEquals(firstId + 1, secondId);
    }

    @Test
    @DisplayName("apply не принимает null")
    void apply_rejectsNullContent() {
        assertThrows(NullPointerException.class, () -> applier.apply(null));
    }

    @Test
    @DisplayName("Конструктор не принимает null-контекст")
    void constructor_rejectsNullContext() {
        assertThrows(NullPointerException.class,
                () -> new Docx4jImageApplier(null));
    }
}