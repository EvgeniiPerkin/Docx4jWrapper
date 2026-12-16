package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Base64;
import java.util.Set;

import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.wml.Drawing;
import org.docx4j.wml.Ftr;
import org.docx4j.wml.Hdr;
import org.docx4j.wml.P;
import org.docx4j.wml.R;

import jakarta.xml.bind.JAXBElement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.HeaderBuilder;
import ru.dev.docx4j_wrapper.builder.FooterBuilder;
import ru.dev.docx4j_wrapper.builder.ImageContentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.content.FooterContent;
import ru.dev.docx4j_wrapper.content.HeaderContent;
import ru.dev.docx4j_wrapper.content.ImageContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;

/**
 * Тесты стилей и изображений в колонтитулах.
 *
 * <p>Applier собирается через {@link Docx4jDocumentWiring} с реестром
 * стилей — так же, как это делает {@code DocumentBuilder}. Проверяем,
 * что стили абзацев проходят проверку по реестру, а {@code ImageContent}
 * создаёт {@code wp:inline} в частях колонтитула.</p>
 */
@DisplayName("Стили и изображения в колонтитулах")
class Docx4jHeaderFooterStyleImageTest {

    /** Валидный PNG 1x1. */
    private static final byte[] PNG_1X1 =
            Base64.getDecoder().decode(
                    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJ"
                    + "AAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    private DocumentContext context;
    private Docx4jDocumentWiring wiring;
    private Docx4jHeaderFooterApplier applier;

    @BeforeEach
    void setUp() throws Exception {
        context = DocumentFactory.create();

        // Сборка как в DocumentBuilder: wiring с реестром стилей,
        // общий content-applier для тела и колонтитулов.
        wiring = new Docx4jDocumentWiring(context, Set.of("Quote"));
        applier = new Docx4jHeaderFooterApplier(wiring.contentApplier());
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private PartName headerPartName() {
        try {
            return new PartName("/word/header1.xml");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create PartName", e);
        }
    }

    private PartName footerPartName() {
        try {
            return new PartName("/word/footer1.xml");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create PartName", e);
        }
    }

    private ImageContent image(String name) {
        return ImageContentBuilder.create()
                .data(PNG_1X1)
                .name(name)
                .altText("изображение")
                .widthEmu(3810000L)
                .heightEmu(2857500L)
                .build();
    }

    /** Извлекает {@code wp:inline} из абзаца с изображением. */
    private static Inline extractInline(P paragraph) {
        Object element = paragraph.getContent().get(0);
        if (element instanceof JAXBElement<?> jaxb) {
            element = jaxb.getValue();
        }
        assertTrue(element instanceof R,
                "Первый элемент абзаца должен быть run'ом");
        R run = (R) element;

        Object inner = run.getContent().get(0);
        if (inner instanceof JAXBElement<?> jaxb) {
            inner = jaxb.getValue();
        }
        assertTrue(inner instanceof Drawing,
                "Run должен содержать Drawing");
        Drawing drawing = (Drawing) inner;

        Object anchorOrInline = drawing.getAnchorOrInline().get(0);
        if (anchorOrInline instanceof JAXBElement<?> jaxb) {
            anchorOrInline = jaxb.getValue();
        }
        assertTrue(anchorOrInline instanceof Inline,
                "Drawing должен содержать wp:inline");
        return (Inline) anchorOrInline;
    }

    // ---------------------------------------------------------------------
    // 1. Стили
    // ---------------------------------------------------------------------

    @Test
    @DisplayName("Абзац в header с зарегистрированным стилем → w:pStyle установлен")
    void header_paragraphWithRegisteredStyle_setsPStyle() {
        HeaderContent content = new HeaderBuilder()
                .add(new ParagraphBuilder().text("цитата").style("Quote").build())
                .build();

        HeaderPart part = applier.createHeaderPart(content, headerPartName());

        Hdr hdr = part.getJaxbElement();
        assertEquals(1, hdr.getContent().size(),
                "Hdr должен содержать один абзац");
        assertTrue(hdr.getContent().get(0) instanceof P);

        P p = (P) hdr.getContent().get(0);
        assertNotNull(p.getPPr(), "У абзаца должен быть PPr");
        assertNotNull(p.getPPr().getPStyle(),
                "У абзаца с зарегистрированным стилем должен быть w:pStyle");
        assertEquals("Quote", p.getPPr().getPStyle().getVal(),
                "w:pStyle должен ссылаться на зарегистрированный стиль");
    }

    @Test
    @DisplayName("Абзац в header с незарегистрированным стилем → IllegalStateException")
    void header_paragraphWithUnregisteredStyle_throwsIllegalState() {
        HeaderContent content = new HeaderBuilder()
                .add(new ParagraphBuilder().text("текст").style("Missing").build())
                .build();

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> applier.createHeaderPart(content, headerPartName()),
                "Незарегистрированный стиль должен отклоняться");
        assertTrue(ex.getMessage().contains("Missing"),
                "Сообщение должно содержать id незарегистрированного стиля");
    }

    // ---------------------------------------------------------------------
    // 2. Изображения
    // ---------------------------------------------------------------------

    @Test
    @DisplayName("ImageContent в header → wp:inline в header-part")
    void header_imageContent_createsInlineInHeaderPart() {
        HeaderContent content = new HeaderBuilder()
                .add(image("image.png"))
                .build();

        HeaderPart part = applier.createHeaderPart(content, headerPartName());

        Hdr hdr = part.getJaxbElement();
        assertEquals(1, hdr.getContent().size(),
                "Hdr должен содержать один блок");
        assertTrue(hdr.getContent().get(0) instanceof P,
                "Блок изображения должен быть абзацем");

        Inline inline = extractInline((P) hdr.getContent().get(0));
        assertNotNull(inline.getDocPr(),
                "wp:inline должен иметь docPr с идентификатором");
    }

    @Test
    @DisplayName("ImageContent в footer → wp:inline в footer-part")
    void footer_imageContent_createsInlineInFooterPart() {
        FooterContent content = new FooterBuilder()
                .add(image("image.png"))
                .build();

        FooterPart part = applier.createFooterPart(content, footerPartName());

        Ftr ftr = part.getJaxbElement();
        assertEquals(1, ftr.getContent().size(),
                "Ftr должен содержать один блок");
        assertTrue(ftr.getContent().get(0) instanceof P,
                "Блок изображения должен быть абзацем");

        Inline inline = extractInline((P) ftr.getContent().get(0));
        assertNotNull(inline.getDocPr(),
                "wp:inline должен иметь docPr с идентификатором");
    }

    // ---------------------------------------------------------------------
    // 3. Общий счётчик id изображений
    // ---------------------------------------------------------------------

    @Test
    @DisplayName("Общий счётчик: wp:docPr@id в теле и в колонтитуле не пересекаются")
    void sharedIdCounter_bodyAndHeaderImagesHaveDistinctDocPrIds() {
        // Один экземпляр wiring на тело и колонтитул.
        Docx4jContentApplier contentApplier = wiring.contentApplier();

        // Изображение в основном содержимом.
        P bodyParagraph = (P) contentApplier.apply(image("body.png"));
        Inline bodyInline = extractInline(bodyParagraph);

        // Другое изображение в колонтитуле через тот же content-applier.
        HeaderContent headerContent = new HeaderBuilder()
                .add(image("header.png"))
                .build();
        HeaderPart part = new Docx4jHeaderFooterApplier(contentApplier)
                .createHeaderPart(headerContent, headerPartName());
        Inline headerInline = extractInline(
                (P) part.getJaxbElement().getContent().get(0));

        // Итоговые WML-элементы: id из wp:docPr обоих изображений.
        assertNotNull(bodyInline.getDocPr(),
                "wp:inline тела должен иметь docPr");
        assertNotNull(headerInline.getDocPr(),
                "wp:inline колонтитула должен иметь docPr");

        long bodyId = bodyInline.getDocPr().getId();
        long headerId = headerInline.getDocPr().getId();

        // "Существует" = id присвоены фабрикой (> 0), а не оставлены нулевыми.
        assertTrue(bodyId > 0, "wp:docPr@id в теле должен быть присвоен");
        assertTrue(headerId > 0, "wp:docPr@id в колонтитуле должен быть присвоен");
        assertNotEquals(bodyId, headerId,
                "id изображений тела и колонтитула не должны совпадать");
    }
}