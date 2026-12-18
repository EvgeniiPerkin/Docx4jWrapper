package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.List;

import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.Jc;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.PPrBase;
import org.docx4j.wml.STLineSpacingRule;
import org.docx4j.wml.R;
import org.docx4j.wml.RPr;
import org.docx4j.wml.Text;
import org.docx4j.wml.UnderlineEnumeration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.StyleBuilder;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.settings.LineSpacing;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;

@DisplayName("Docx4jParagraphApplier")
class Docx4jParagraphApplierTest {

    private Docx4jParagraphApplier applier;

    @BeforeEach
    void setUp() {
        applier = new Docx4jParagraphApplier();
    }

    // =====================================================================
    // 1. Параграф создаётся и содержит текст
    // =====================================================================

    @Nested
    @DisplayName("Создание параграфа")
    class ParagraphCreation {

        @Test
        @DisplayName("Параграф создаётся и содержит текст")
        void paragraph_containsText() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("Привет, мир!")
                    .build();

            P paragraph = applier.apply(content);

            assertNotNull(paragraph, "Paragraph should not be null");
            List<Object> elements = paragraph.getContent();
            assertTrue(!elements.isEmpty(), "Paragraph should contain elements");

            // Первый элемент — R (run)
            assertTrue(elements.get(0) instanceof R,
                    "First element should be a Run");

            R run = (R) elements.get(0);
            Text text = (Text) run.getContent().get(0);
            assertEquals("Привет, мир!", text.getValue());
        }

        @Test
        @DisplayName("Несколько TextRun → несколько R")
        void multipleRuns_createMultipleR() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("Первый")
                    .text("Второй")
                    .text("Третий")
                    .build();

            P paragraph = applier.apply(content);

            List<Object> elements = paragraph.getContent();
            assertEquals(3, elements.size(),
                    "Should have exactly 3 runs");

            for (int i = 0; i < elements.size(); i++) {
                assertTrue(elements.get(i) instanceof R,
                        "Element " + i + " should be a Run");
            }

            assertEquals("Первый",
                    ((Text) ((R) elements.get(0)).getContent().get(0)).getValue());
            assertEquals("Второй",
                    ((Text) ((R) elements.get(1)).getContent().get(0)).getValue());
            assertEquals("Третий",
                    ((Text) ((R) elements.get(2)).getContent().get(0)).getValue());
        }

        @Test
        @DisplayName("Пустой параграф (без runs)")
        void emptyParagraph_noRuns() {
            ParagraphContent content = new ParagraphBuilder().build();

            P paragraph = applier.apply(content);

            assertNotNull(paragraph);
            assertTrue(paragraph.getContent().isEmpty(),
                    "Empty paragraph should have no content elements");
        }
    }

    // =====================================================================
    // 2. Выравнивание
    // =====================================================================

    @Nested
    @DisplayName("Выравнивание")
    class Alignment {

        @Test
        @DisplayName("LEFT → JcEnumeration.LEFT")
        void leftAlignment() {
            P paragraph = applier.apply(
                    new ParagraphBuilder()
                            .alignment(ParagraphAlignment.LEFT)
                            .text("test")
                            .build());

            Jc jc = paragraph.getPPr().getJc();
            assertNotNull(jc, "Jc should be set");
            assertEquals(JcEnumeration.LEFT, jc.getVal());
        }

        @Test
        @DisplayName("CENTER → JcEnumeration.CENTER")
        void centerAlignment() {
            P paragraph = applier.apply(
                    new ParagraphBuilder()
                            .alignment(ParagraphAlignment.CENTER)
                            .text("test")
                            .build());

            Jc jc = paragraph.getPPr().getJc();
            assertNotNull(jc, "Jc should be set");
            assertEquals(JcEnumeration.CENTER, jc.getVal());
        }

        @Test
        @DisplayName("RIGHT → JcEnumeration.RIGHT")
        void rightAlignment() {
            P paragraph = applier.apply(
                    new ParagraphBuilder()
                            .alignment(ParagraphAlignment.RIGHT)
                            .text("test")
                            .build());

            Jc jc = paragraph.getPPr().getJc();
            assertNotNull(jc, "Jc should be set");
            assertEquals(JcEnumeration.RIGHT, jc.getVal());
        }

        @Test
        @DisplayName("JUSTIFY → JcEnumeration.BOTH")
        void justifyAlignment() {
            P paragraph = applier.apply(
                    new ParagraphBuilder()
                            .alignment(ParagraphAlignment.JUSTIFY)
                            .text("test")
                            .build());

            Jc jc = paragraph.getPPr().getJc();
            assertNotNull(jc, "Jc should be set");
            assertEquals(JcEnumeration.BOTH, jc.getVal());
        }

        @Test
        @DisplayName("Без alignment → Jc не задан")
        void noAlignment_jcIsNull() {
            P paragraph = applier.apply(
                    new ParagraphBuilder()
                            .text("test")
                            .build());

            assertNull(paragraph.getPPr().getJc(),
                    "Jc should be null when alignment is not set");
        }
    }

    // =====================================================================
    // 3. Отступы и интервалы
    // =====================================================================

    @Nested
    @DisplayName("Отступы и интервалы")
    class IndentationAndSpacing {

        @Test
        @DisplayName("Отступы попадают в PPr.Ind")
        void indentation_inPPr() {
            BigInteger left = BigInteger.valueOf(720);
            BigInteger right = BigInteger.valueOf(360);
            BigInteger firstLine = BigInteger.valueOf(1440);

            P paragraph = applier.apply(
                    new ParagraphBuilder()
                            .indentation(left, right, firstLine)
                            .text("test")
                            .build());

            PPr pPr = paragraph.getPPr();
            assertNotNull(pPr, "PPr should be set");
            assertNotNull(pPr.getInd(), "Ind should be set");

            assertEquals(left, pPr.getInd().getLeft());
            assertEquals(right, pPr.getInd().getRight());
            assertEquals(firstLine, pPr.getInd().getFirstLine());
        }

        @Test
        @DisplayName("Интервалы попадают в PPr.Spacing")
        void spacing_inPPr() {
            BigInteger before = BigInteger.valueOf(200);
            BigInteger after = BigInteger.valueOf(400);

            P paragraph = applier.apply(
                    new ParagraphBuilder()
                            .spacing(before, after)
                            .text("test")
                            .build());

            PPr pPr = paragraph.getPPr();
            assertNotNull(pPr, "PPr should be set");
            assertNotNull(pPr.getSpacing(), "Spacing should be set");

            assertEquals(before, pPr.getSpacing().getBefore());
            assertEquals(after, pPr.getSpacing().getAfter());
        }

        @Test
        @DisplayName("Без отступов → Ind не задан")
        void noIndentation_indIsNull() {
            P paragraph = applier.apply(
                    new ParagraphBuilder()
                            .text("test")
                            .build());

            assertNull(paragraph.getPPr().getInd(),
                    "Ind should be null when indentation is not set");
        }

        @Test
        @DisplayName("Без интервалов → Spacing не задан")
        void noSpacing_spacingIsNull() {
            P paragraph = applier.apply(
                    new ParagraphBuilder()
                            .text("test")
                            .build());

            assertNull(paragraph.getPPr().getSpacing(),
                    "Spacing should be null when spacing is not set");
        }
    }

    // =====================================================================
    // 4. keepNext
    // =====================================================================

    @Nested
    @DisplayName("keepNext")
    class KeepNext {

        @Test
        @DisplayName("keepNext(true) → PPr.keepNext = true")
        void keepNextTrue() {
            P paragraph = applier.apply(
                    new ParagraphBuilder()
                            .keepNext(true)
                            .text("test")
                            .build());

            BooleanDefaultTrue keepNext = paragraph.getPPr().getKeepNext();
            assertNotNull(keepNext, "KeepNext should be set");
            assertTrue(keepNext.isVal());
        }

        @Test
        @DisplayName("keepNext(false) → PPr.keepNext = false")
        void keepNextFalse() {
            P paragraph = applier.apply(
                    new ParagraphBuilder()
                            .keepNext(false)
                            .text("test")
                            .build());

            BooleanDefaultTrue keepNext = paragraph.getPPr().getKeepNext();
            assertNotNull(keepNext, "KeepNext should be set");
            assertTrue(!keepNext.isVal());
        }

        @Test
        @DisplayName("Без keepNext → не задан")
        void noKeepNext_notSet() {
            P paragraph = applier.apply(
                    new ParagraphBuilder()
                            .text("test")
                            .build());

            assertNull(paragraph.getPPr().getKeepNext(),
                    "KeepNext should be null when not set");
        }
    }

    // =====================================================================
    // 5. Стили текста
    // =====================================================================

    @Nested
    @DisplayName("Стили текста")
    class TextStyleTests {

        @Test
        @DisplayName("Размер шрифта")
        void fontSize() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("test", new StyleBuilder().fontSize(14).build())
                    .build();

            P paragraph = applier.apply(content);
            R run = (R) paragraph.getContent().get(0);
            RPr rPr = run.getRPr();

            assertNotNull(rPr, "RPr should be set");
            assertNotNull(rPr.getSz(), "Sz should be set");
            // 14pt = 28 half-points
            assertEquals(BigInteger.valueOf(28), rPr.getSz().getVal());
            assertNotNull(rPr.getSzCs(), "SzCs should be set");
            assertEquals(BigInteger.valueOf(28), rPr.getSzCs().getVal());
        }

        @Test
        @DisplayName("Название шрифта")
        void fontName() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("test", new StyleBuilder().fontName("Arial").build())
                    .build();

            P paragraph = applier.apply(content);
            R run = (R) paragraph.getContent().get(0);
            RPr rPr = run.getRPr();

            assertNotNull(rPr, "RPr should be set");
            assertNotNull(rPr.getRFonts(), "RFonts should be set");
            assertEquals("Arial", rPr.getRFonts().getAscii());
            assertEquals("Arial", rPr.getRFonts().getHAnsi());
            assertEquals("Arial", rPr.getRFonts().getCs());
        }

        @Test
        @DisplayName("Жирный")
        void bold() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("test", new StyleBuilder().bold().build())
                    .build();

            P paragraph = applier.apply(content);
            R run = (R) paragraph.getContent().get(0);
            RPr rPr = run.getRPr();

            assertNotNull(rPr.getB(), "Bold should be set");
            assertTrue(rPr.getB().isVal());
        }

        @Test
        @DisplayName("Курсив")
        void italic() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("test", new StyleBuilder().italic().build())
                    .build();

            P paragraph = applier.apply(content);
            R run = (R) paragraph.getContent().get(0);
            RPr rPr = run.getRPr();

            assertNotNull(rPr.getI(), "Italic should be set");
            assertTrue(rPr.getI().isVal());
        }

        @Test
        @DisplayName("Подчёркивание")
        void underline() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("test", new StyleBuilder().underline().build())
                    .build();

            P paragraph = applier.apply(content);
            R run = (R) paragraph.getContent().get(0);
            RPr rPr = run.getRPr();

            assertNotNull(rPr.getU(), "Underline should be set");
            assertEquals(UnderlineEnumeration.SINGLE, rPr.getU().getVal());
        }

        @Test
        @DisplayName("Цвет")
        void color() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("test", new StyleBuilder().color("FF0000").build())
                    .build();

            P paragraph = applier.apply(content);
            R run = (R) paragraph.getContent().get(0);
            RPr rPr = run.getRPr();

            assertNotNull(rPr.getColor(), "Color should be set");
            assertEquals("FF0000", rPr.getColor().getVal());
        }

        @Test
        @DisplayName("Все стили одновременно")
        void allStyles_combined() {
            TextStyle style = new StyleBuilder()
                    .fontSize(12)
                    .fontName("Times New Roman")
                    .bold()
                    .italic()
                    .underline()
                    .color("00FF00")
                    .build();

            ParagraphContent content = new ParagraphBuilder()
                    .text("test", style)
                    .build();

            P paragraph = applier.apply(content);
            R run = (R) paragraph.getContent().get(0);
            RPr rPr = run.getRPr();

            assertNotNull(rPr.getSz(), "Sz should be set");
            assertEquals(BigInteger.valueOf(24), rPr.getSz().getVal());
            assertNotNull(rPr.getRFonts(), "RFonts should be set");
            assertEquals("Times New Roman", rPr.getRFonts().getAscii());
            assertNotNull(rPr.getB(), "Bold should be set");
            assertTrue(rPr.getB().isVal());
            assertNotNull(rPr.getI(), "Italic should be set");
            assertTrue(rPr.getI().isVal());
            assertNotNull(rPr.getU(), "Underline should be set");
            assertEquals(UnderlineEnumeration.SINGLE, rPr.getU().getVal());
            assertNotNull(rPr.getColor(), "Color should be set");
            assertEquals("00FF00", rPr.getColor().getVal());
        }
    }

    // =====================================================================
    // 6. Явное false для bold/italic/underline
    // =====================================================================

    @Nested
    @DisplayName("Явное false для bold/italic/underline")
    class ExplicitFalse {

        @Test
        @DisplayName("bold(false) → B с val=false")
        void boldFalse() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("test", new StyleBuilder().bold(false).build())
                    .build();

            P paragraph = applier.apply(content);
            R run = (R) paragraph.getContent().get(0);
            RPr rPr = run.getRPr();

            assertNotNull(rPr.getB(), "Bold should be set even for false");
            assertTrue(!rPr.getB().isVal());
        }

        @Test
        @DisplayName("italic(false) → I с val=false")
        void italicFalse() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("test", new StyleBuilder().italic(false).build())
                    .build();

            P paragraph = applier.apply(content);
            R run = (R) paragraph.getContent().get(0);
            RPr rPr = run.getRPr();

            assertNotNull(rPr.getI(), "Italic should be set even for false");
            assertTrue(!rPr.getI().isVal());
        }

        @Test
        @DisplayName("underline(false) → U с val=NONE")
        void underlineFalse() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("test", new StyleBuilder().underline(false).build())
                    .build();

            P paragraph = applier.apply(content);
            R run = (R) paragraph.getContent().get(0);
            RPr rPr = run.getRPr();

            assertNotNull(rPr.getU(), "Underline should be set even for false");
            assertEquals(UnderlineEnumeration.NONE, rPr.getU().getVal());
        }
    }

    // =====================================================================
    // 7. Без стиля → RPr не создаётся
    // =====================================================================

    @Nested
    @DisplayName("Без стиля")
    class NoStyle {

        @Test
        @DisplayName("Обычный текст → RPr не задан")
        void plainText_noRPr() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("plain")
                    .build();

            P paragraph = applier.apply(content);
            R run = (R) paragraph.getContent().get(0);

            assertNull(run.getRPr(),
                    "RPr should be null for plain text without style");
        }
    }

    // =====================================================================
    // Межстрочный интервал (w:spacing@w:line, w:lineRule)
    // =====================================================================

    @Nested
    @DisplayName("Межстрочный интервал")
    class LineSpacingApplier {

        @Test
        @DisplayName("multiple(1.5) → w:line=360, w:lineRule=auto")
        void multiple_setsLineAndAutoRule() {
            ParagraphContent content = new ParagraphBuilder()
                    .lineSpacingMultiple(1.5)
                    .text("текст")
                    .build();

            P paragraph = applier.apply(content);
            PPrBase.Spacing sp = paragraph.getPPr().getSpacing();

            assertNotNull(sp);
            assertEquals(BigInteger.valueOf(360), sp.getLine());
            assertEquals(STLineSpacingRule.AUTO, sp.getLineRule());
        }

        @Test
        @DisplayName("exact(300) → w:line=300, w:lineRule=exact")
        void exact_setsExactRule() {
            ParagraphContent content = new ParagraphBuilder()
                    .lineSpacing(LineSpacing.exact(BigInteger.valueOf(300)))
                    .text("текст")
                    .build();

            P paragraph = applier.apply(content);
            PPrBase.Spacing sp = paragraph.getPPr().getSpacing();

            assertNotNull(sp);
            assertEquals(BigInteger.valueOf(300), sp.getLine());
            assertEquals(STLineSpacingRule.EXACT, sp.getLineRule());
        }

        @Test
        @DisplayName("atLeast(240) → w:line=240, w:lineRule=atLeast")
        void atLeast_setsAtLeastRule() {
            ParagraphContent content = new ParagraphBuilder()
                    .lineSpacing(LineSpacing.atLeast(BigInteger.valueOf(240)))
                    .text("текст")
                    .build();

            P paragraph = applier.apply(content);
            PPrBase.Spacing sp = paragraph.getPPr().getSpacing();

            assertNotNull(sp);
            assertEquals(BigInteger.valueOf(240), sp.getLine());
            assertEquals(STLineSpacingRule.AT_LEAST, sp.getLineRule());
        }

        @Test
        @DisplayName("только lineSpacing → Spacing создан без before/after")
        void onlyLineSpacing_noBeforeAfter() {
            ParagraphContent content = new ParagraphBuilder()
                    .lineSpacingMultiple(2.0)
                    .text("текст")
                    .build();

            P paragraph = applier.apply(content);
            PPrBase.Spacing sp = paragraph.getPPr().getSpacing();

            assertNotNull(sp);
            assertNull(sp.getBefore());
            assertNull(sp.getAfter());
            assertEquals(BigInteger.valueOf(480), sp.getLine());
        }

        @Test
        @DisplayName("только before/after → line и lineRule не заданы")
        void onlyBeforeAfter_noLine() {
            ParagraphContent content = new ParagraphBuilder()
                    .spacing(BigInteger.valueOf(100), BigInteger.valueOf(200))
                    .text("текст")
                    .build();

            P paragraph = applier.apply(content);
            PPrBase.Spacing sp = paragraph.getPPr().getSpacing();

            assertNotNull(sp);
            assertEquals(BigInteger.valueOf(100), sp.getBefore());
            assertEquals(BigInteger.valueOf(200), sp.getAfter());
            assertNull(sp.getLine());
            assertNull(sp.getLineRule());
        }

        @Test
        @DisplayName("lineSpacing и before/after вместе → все заданы")
        void combined_setsAll() {
            ParagraphContent content = new ParagraphBuilder()
                    .spacing(BigInteger.valueOf(100), BigInteger.valueOf(200))
                    .lineSpacingMultiple(1.15)
                    .text("текст")
                    .build();

            P paragraph = applier.apply(content);
            PPrBase.Spacing sp = paragraph.getPPr().getSpacing();

            assertNotNull(sp);
            assertEquals(BigInteger.valueOf(100), sp.getBefore());
            assertEquals(BigInteger.valueOf(200), sp.getAfter());
            assertEquals(BigInteger.valueOf(276), sp.getLine());
            assertEquals(STLineSpacingRule.AUTO, sp.getLineRule());
        }

        @Test
        @DisplayName("интервал не задан → Spacing не создаётся")
        void notSet_noSpacing() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("текст")
                    .build();

            P paragraph = applier.apply(content);

            assertNull(paragraph.getPPr().getSpacing());
        }
    }
}
