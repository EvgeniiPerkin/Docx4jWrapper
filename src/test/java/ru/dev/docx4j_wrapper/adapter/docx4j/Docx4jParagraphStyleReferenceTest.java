package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.Set;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphStyleBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.ParagraphStyle;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;

class Docx4jParagraphStyleReferenceTest {

    private DocumentContext createContext() throws Exception {
        return DocumentFactory.create();
    }

    @Test
    void paragraphWithStyleGetsPStyle() throws Exception {
        DocumentContext context = createContext();
        DocumentBuilder builder = new DocumentBuilder(context);
        builder.addStyle(ParagraphStyleBuilder.create().id("Quote").name("Цитата").build());

        builder.content().add(new ParagraphBuilder().text("текст").style("Quote").build());

        P p = findParagraph(context, "текст");
        PPr pPr = p.getPPr();
        assertNotNull(pPr);
        assertNotNull(pPr.getPStyle());
        assertEquals("Quote", pPr.getPStyle().getVal());
    }

    @Test
    void paragraphWithoutStyleHasNoPStyle() throws Exception {
        DocumentContext context = createContext();
        DocumentBuilder builder = new DocumentBuilder(context);
        builder.addStyle(ParagraphStyleBuilder.create().id("Quote").name("Цитата").build());

        builder.content().add(new ParagraphBuilder().text("обычный").build());

        P p = findParagraph(context, "обычный");
        assertTrue(p.getPPr() == null || p.getPPr().getPStyle() == null);
    }

    @Test
    void unknownStyleIdThrows() throws Exception {
        DocumentContext context = createContext();
        DocumentBuilder builder = new DocumentBuilder(context);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> builder.content().add(
                        new ParagraphBuilder().text("текст").style("Missing").build()));
        assertTrue(ex.getMessage().contains("Missing"));
    }

    @Test
    void styleAndDirectFormattingCoexist() throws Exception {
        DocumentContext context = createContext();
        DocumentBuilder builder = new DocumentBuilder(context);
        builder.addStyle(ParagraphStyleBuilder.create().id("Centered")
                .name("По центру").alignment(ParagraphAlignment.CENTER).build());

        builder.content().add(new ParagraphBuilder()
                .text("текст")
                .style("Centered")
                .alignment(ParagraphAlignment.RIGHT)
                .build());

        PPr pPr = findParagraph(context, "текст").getPPr();
        assertEquals("Centered", pPr.getPStyle().getVal());
        assertNotNull(pPr.getJc());
    }

    @Test
    void multipleParagraphsReferenceSameStyle() throws Exception {
        DocumentContext context = createContext();
        DocumentBuilder builder = new DocumentBuilder(context);
        builder.addStyle(ParagraphStyleBuilder.create().id("Quote").name("Цитата").build());

        builder.content().add(new ParagraphBuilder().text("первый").style("Quote").build());
        builder.content().add(new ParagraphBuilder().text("второй").style("Quote").build());

        assertEquals("Quote", findParagraph(context, "первый").getPPr().getPStyle().getVal());
        assertEquals("Quote", findParagraph(context, "второй").getPPr().getPStyle().getVal());
    }

    @Test
    void roundTripPreservesPStyleAndStyleDefinitions(@TempDir File tmp) throws Exception {
        DocumentContext context = createContext();
        DocumentBuilder builder = new DocumentBuilder(context);
        builder.addStyle(ParagraphStyleBuilder.create().id("Quote")
                .name("Цитата").alignment(ParagraphAlignment.CENTER).build());
        builder.content().add(new ParagraphBuilder().text("цитата").style("Quote").build());
        builder.apply();

        File file = new File(tmp, "styled.docx");
        context.getWordPackage().save(file);

        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        var styles = reloaded.getMainDocumentPart().getStyleDefinitionsPart().getJaxbElement();

        var style = styles.getStyle().stream()
                .filter(s -> "Quote".equals(s.getStyleId())).findFirst().orElseThrow();
        assertEquals("Цитата", style.getName().getVal());
        assertEquals("paragraph", style.getType());
        assertNotNull(style.getPPr());
        assertEquals(org.docx4j.wml.JcEnumeration.CENTER, style.getPPr().getJc().getVal());

        boolean foundPStyle = false;
        for (Object obj : reloaded.getMainDocumentPart().getJaxbElement().getBody().getContent()) {
            if (obj instanceof P p && p.getPPr() != null && p.getPPr().getPStyle() != null
                    && "Quote".equals(p.getPPr().getPStyle().getVal())) {
                foundPStyle = true;
            }
        }
        assertTrue(foundPStyle, "w:pStyle должен сохраниться после round-trip");
    }

    private P findParagraph(DocumentContext context, String text) {
        for (Object obj : context.getMainDocumentPart().getJaxbElement().getBody().getContent()) {
            if (obj instanceof P p && p.getContent().stream()
                    .anyMatch(c -> c instanceof org.docx4j.wml.R r
                            && r.getContent().stream().anyMatch(t ->
                                    t instanceof org.docx4j.wml.Text tx
                                            && text.equals(tx.getValue())))) {
                return p;
            }
        }
        throw new AssertionError("Параграф не найден: " + text);
    }
}