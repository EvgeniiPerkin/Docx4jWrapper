package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.util.List;

import org.docx4j.openpackaging.parts.WordprocessingML.StyleDefinitionsPart;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.PPr;
import org.docx4j.wml.RPr;
import org.docx4j.wml.Style;
import org.docx4j.wml.Styles;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.builder.ParagraphStyleBuilder;
import ru.dev.docx4j_wrapper.builder.StyleBuilder;
import ru.dev.docx4j_wrapper.settings.ParagraphStyle;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;

class Docx4jStyleRegistryApplierTest {

    private Docx4jStyleRegistryApplier applier;
    private DocumentContext context;

    @BeforeEach
    void setUp() throws Exception {
        applier = new Docx4jStyleRegistryApplier();
        context = DocumentFactory.create();
    }

    private Styles jaxbStyles() {
        StyleDefinitionsPart part = context.getMainDocumentPart().getStyleDefinitionsPart();
        return part.getJaxbElement();
    }

    @Test
    void registersSingleStyle() {
        ParagraphStyle style = ParagraphStyleBuilder.create().id("Quote").name("Цитата").build();

        applier.applyStyles(List.of(style), context);

        Style registered = jaxbStyles().getStyle().stream()
                .filter(s -> "Quote".equals(s.getStyleId()))
                .findFirst().orElseThrow();
        assertEquals("paragraph", registered.getType());
        assertEquals("Quote", registered.getStyleId());
        assertEquals("Цитата", registered.getName().getVal());
    }

    @Test
    void registersMultipleStylesInOrder() {
        ParagraphStyle first = ParagraphStyleBuilder.create().id("A").name("First").build();
        ParagraphStyle second = ParagraphStyleBuilder.create().id("B").name("Second").build();

        applier.applyStyles(List.of(first, second), context);

        List<String> ids = jaxbStyles().getStyle().stream()
                .map(Style::getStyleId).toList();
        assertTrue(ids.contains("A"));
        assertTrue(ids.contains("B"));
    }

    @Test
    void setsBasedOn() {
        ParagraphStyle base = ParagraphStyleBuilder.create().id("Base").name("Base").build();
        ParagraphStyle child = ParagraphStyleBuilder.create().id("Child").name("Child")
                .basedOn("Base").build();

        applier.applyStyles(List.of(base, child), context);

        Style registered = jaxbStyles().getStyle().stream()
                .filter(s -> "Child".equals(s.getStyleId())).findFirst().orElseThrow();
        assertEquals("Base", registered.getBasedOn().getVal());
    }

    @Test
    void setsAllParagraphProperties() {
        ParagraphStyle style = ParagraphStyleBuilder.create()
                .id("Full").name("Full style")
                .alignment(ParagraphAlignment.CENTER)
                .indentation(BigInteger.valueOf(720), BigInteger.valueOf(360), BigInteger.valueOf(1440))
                .spacing(BigInteger.valueOf(240), BigInteger.valueOf(120))
                .keepNext(true)
                .build();

        applier.applyStyles(List.of(style), context);

        PPr pPr = jaxbStyles().getStyle().stream()
                .filter(s -> "Full".equals(s.getStyleId())).findFirst().orElseThrow()
                .getPPr();
        assertNotNull(pPr);
        assertEquals(JcEnumeration.CENTER, pPr.getJc().getVal());
        assertEquals(BigInteger.valueOf(720), pPr.getInd().getLeft());
        assertEquals(BigInteger.valueOf(360), pPr.getInd().getRight());
        assertEquals(BigInteger.valueOf(1440), pPr.getInd().getFirstLine());
        assertEquals(BigInteger.valueOf(240), pPr.getSpacing().getBefore());
        assertEquals(BigInteger.valueOf(120), pPr.getSpacing().getAfter());
        assertTrue(pPr.getKeepNext().isVal());
    }

    @Test
    void setsTextFormattingViaRPr() {
        TextStyle text = new StyleBuilder().fontSize(14.0).bold().build();
        ParagraphStyle style = ParagraphStyleBuilder.create()
                .id("Styled").name("Styled").textStyle(text).build();

        applier.applyStyles(List.of(style), context);

        RPr rPr = jaxbStyles().getStyle().stream()
                .filter(s -> "Styled".equals(s.getStyleId())).findFirst().orElseThrow()
                .getRPr();
        assertNotNull(rPr);
        assertEquals(BigInteger.valueOf(28), rPr.getSz().getVal());
        assertTrue(rPr.getB().isVal());
    }

    @Test
    void noParagraphPropertiesWhenNothingSet() {
        ParagraphStyle style = ParagraphStyleBuilder.create().id("Plain").name("Plain").build();

        applier.applyStyles(List.of(style), context);

        Style registered = jaxbStyles().getStyle().stream()
                .filter(s -> "Plain".equals(s.getStyleId())).findFirst().orElseThrow();
        assertNull(registered.getPPr());
        assertNull(registered.getRPr());
        assertNull(registered.getBasedOn());
    }

    @Test
    void duplicateStyleIdThrows() {
        ParagraphStyle style = ParagraphStyleBuilder.create().id("Dup").name("First").build();
        applier.applyStyles(List.of(style), context);

        ParagraphStyle duplicate = ParagraphStyleBuilder.create().id("Dup").name("Second").build();
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> applier.applyStyles(List.of(duplicate), context));
        assertTrue(ex.getMessage().contains("Dup"));
    }

    @Test
    void preservesBuiltinStyles() {
        int before = jaxbStyles().getStyle().size();
        assertTrue(before > 0, "в дефолтном пакете должны быть встроенные стили");

        ParagraphStyle style = ParagraphStyleBuilder.create().id("MyStyle").name("My").build();
        applier.applyStyles(List.of(style), context);

        List<Style> styles = jaxbStyles().getStyle();
        assertEquals(before + 1, styles.size());
        assertTrue(styles.stream().anyMatch(s -> "Normal".equals(s.getStyleId())));
    }

    @Test
    void nullOrEmptyListIsNoop() {
        int before = jaxbStyles().getStyle().size();

        applier.applyStyles(null, context);
        applier.applyStyles(List.of(), context);

        assertEquals(before, jaxbStyles().getStyle().size());
    }
}