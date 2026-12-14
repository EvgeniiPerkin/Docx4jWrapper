package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.List;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.P;
import org.docx4j.wml.Style;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphStyleBuilder;
import ru.dev.docx4j_wrapper.builder.StyleBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.ParagraphStyle;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;

class NamedStylesRoundTripTest {

    private ru.dev.docx4j_wrapper.settings.PageSettings defaultPageSettings() {
        return new ru.dev.docx4j_wrapper.settings.PageSettings(
                ru.dev.docx4j_wrapper.settings.enums.PageFormat.A4,
                ru.dev.docx4j_wrapper.settings.enums.Orientation.PORTRAIT,
                new ru.dev.docx4j_wrapper.settings.PageSizeSettings(
                        ru.dev.docx4j_wrapper.settings.enums.PageFormat.A4, 21.0, 29.7),
                new ru.dev.docx4j_wrapper.settings.MarginSettings(2, 2, 2, 2, false),
                new ru.dev.docx4j_wrapper.settings.GutterSettings(
                        0, ru.dev.docx4j_wrapper.settings.enums.GutterPosition.LEFT),
                new ru.dev.docx4j_wrapper.settings.HeaderFooterSettings(1.25, 1.25, false, false),
                new ru.dev.docx4j_wrapper.settings.BorderSettings(
                        false, 0, "000000",
                        ru.dev.docx4j_wrapper.settings.enums.BorderStyle.NONE,
                        0, ru.dev.docx4j_wrapper.settings.enums.BorderDisplay.ALL_PAGES,
                        true, true, true, true),
                ru.dev.docx4j_wrapper.settings.enums.VerticalAlignment.TOP);
    }

    private Style style(WordprocessingMLPackage pkg, String id) {
        return pkg.getMainDocumentPart().getStyleDefinitionsPart().getJaxbElement()
                .getStyle().stream()
                .filter(s -> id.equals(s.getStyleId())).findFirst().orElseThrow();
    }

    @Test
    void basedOnKeptWithOnlyOwnProperties(@TempDir File tmp) throws Exception {
        DocumentContext ctx = DocumentFactory.create();
        DocumentBuilder b = new DocumentBuilder(ctx);
        b.addStyle(ParagraphStyleBuilder.create().id("Base").name("Base")
                .alignment(ParagraphAlignment.CENTER)
                .textStyle(new StyleBuilder().fontSize(14.0).build()).build());
        b.addStyle(ParagraphStyleBuilder.create().id("Child").name("Child")
                .basedOn("Base").spacing(null, java.math.BigInteger.valueOf(240))
                .textStyle(new StyleBuilder().bold().build()).build());
        b.apply();

        File f = new File(tmp, "inherit.docx");
        ctx.getWordPackage().save(f);
        WordprocessingMLPackage pkg = WordprocessingMLPackage.load(f);

        Style child = style(pkg, "Child");
        assertEquals("Base", child.getBasedOn().getVal());
        // собственные свойства: только spacing и bold, без alignment и fontSize родителя
        assertEquals(java.math.BigInteger.valueOf(240), child.getPPr().getSpacing().getAfter());
        assertNull(child.getPPr().getJc());
        assertTrue(child.getRPr().getB().isVal());
        assertNull(child.getRPr().getSz());
    }

    @Test
    void paragraphOverrideCoexistsWithStyle(@TempDir File tmp) throws Exception {
        DocumentContext ctx = DocumentFactory.create();
        DocumentBuilder b = new DocumentBuilder(ctx);
        b.addStyle(ParagraphStyleBuilder.create().id("Child").name("Child")
                .alignment(ParagraphAlignment.CENTER).build());
        b.content().add(new ParagraphBuilder().text("x").style("Child")
                .alignment(ParagraphAlignment.RIGHT).build());
        b.apply();

        File f = new File(tmp, "override.docx");
        ctx.getWordPackage().save(f);
        WordprocessingMLPackage pkg = WordprocessingMLPackage.load(f);

        Style child = style(pkg, "Child");
        assertEquals(JcEnumeration.CENTER, child.getPPr().getJc().getVal());

        P p = (P) pkg.getMainDocumentPart().getJaxbElement().getBody()
                .getContent().get(0);
        assertEquals("Child", p.getPPr().getPStyle().getVal());
        assertEquals(JcEnumeration.RIGHT, p.getPPr().getJc().getVal());
    }

    @Test
    void multiLevelChainSurvivesReload(@TempDir File tmp) throws Exception {
        DocumentContext ctx = DocumentFactory.create();
        DocumentBuilder b = new DocumentBuilder(ctx);
        b.addStyle(ParagraphStyleBuilder.create().id("Base").name("Base").build());
        b.addStyle(ParagraphStyleBuilder.create().id("Heading").name("Heading")
                .basedOn("Base").build());
        b.addStyle(ParagraphStyleBuilder.create().id("Custom").name("Custom")
                .basedOn("Heading").build());
        b.apply();

        File f = new File(tmp, "chain.docx");
        ctx.getWordPackage().save(f);
        WordprocessingMLPackage pkg = WordprocessingMLPackage.load(f);

        assertEquals("Base", style(pkg, "Heading").getBasedOn().getVal());
        assertEquals("Heading", style(pkg, "Custom").getBasedOn().getVal());
    }

    @Test
    void styleSharedAcrossSections(@TempDir File tmp) throws Exception {
        DocumentContext ctx = DocumentFactory.create();
        DocumentBuilder b = new DocumentBuilder(ctx);
        b.addStyle(ParagraphStyleBuilder.create().id("Shared").name("Shared").build());

        b.section().id("s1").name("S1")
                .pageSettings(defaultPageSettings())
                .apply();
        b.content().add(new ParagraphBuilder().text("в первой секции").style("Shared").build());

        b.section().id("s2").name("S2")
                .pageSettings(defaultPageSettings())
                .apply();
        b.content().add(new ParagraphBuilder().text("во второй секции").style("Shared").build());
        b.apply();

        File f = new File(tmp, "sections.docx");
        ctx.getWordPackage().save(f);
        WordprocessingMLPackage pkg = WordprocessingMLPackage.load(f);

        long refs = pkg.getMainDocumentPart().getJaxbElement().getBody().getContent().stream()
                .filter(o -> o instanceof P p && p.getPPr() != null
                        && p.getPPr().getPStyle() != null
                        && "Shared".equals(p.getPPr().getPStyle().getVal()))
                .count();
        assertEquals(2, refs);
    }

    @Test
    void repeatedApplyDoesNotDuplicateStyles(@TempDir File tmp) throws Exception {
        DocumentContext ctx = DocumentFactory.create();
        DocumentBuilder b = new DocumentBuilder(ctx);
        ParagraphStyle st = ParagraphStyleBuilder.create().id("Once").name("Once").build();
        b.addStyle(st);
        b.content().add(new ParagraphBuilder().text("x").style("Once").build());

        b.apply();
        b.apply();

        File f = new File(tmp, "repeat.docx");
        ctx.getWordPackage().save(f);
        WordprocessingMLPackage pkg = WordprocessingMLPackage.load(f);

        long count = pkg.getMainDocumentPart().getStyleDefinitionsPart().getJaxbElement()
                .getStyle().stream().filter(s -> "Once".equals(s.getStyleId())).count();
        assertEquals(1, count);
    }
}