package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;

import org.docx4j.jaxb.Context;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.RFonts;
import org.docx4j.wml.RPr;
import org.docx4j.wml.U;
import org.docx4j.wml.UnderlineEnumeration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.TextStyle;

@DisplayName("Docx4jStyleApplier")
class Docx4jStyleApplierTest {

    private Docx4jStyleApplier applier;
    private RPr rPr;

    @BeforeEach
    void setUp() {
        applier = new Docx4jStyleApplier();
        rPr = Context.getWmlObjectFactory().createRPr();
    }

    @Nested
    @DisplayName("null-семантика")
    class NullSemantics {

        @Test
        @DisplayName("style = null — rPr остаётся пустым")
        void nullStyle_rPrUnchanged() {
            applier.applyTextStyle(null, rPr);

            assertNull(rPr.getSz());
            assertNull(rPr.getSzCs());
            assertNull(rPr.getRFonts());
            assertNull(rPr.getB());
            assertNull(rPr.getI());
            assertNull(rPr.getU());
            assertNull(rPr.getColor());
        }

        @Test
        @DisplayName("Все поля style = null — rPr остаётся пустым")
        void allFieldsNull_rPrUnchanged() {
            applier.applyTextStyle(new TextStyle(null, null, null, null, null, null), rPr);

            assertNull(rPr.getSz());
            assertNull(rPr.getSzCs());
            assertNull(rPr.getRFonts());
            assertNull(rPr.getB());
            assertNull(rPr.getI());
            assertNull(rPr.getU());
            assertNull(rPr.getColor());
        }

        @Test
        @DisplayName("Частичный style — заполняются только заданные поля")
        void partialStyle_onlyGivenFieldsApplied() {
            TextStyle style = new TextStyle(12.0, null, null, null, null, null);

            applier.applyTextStyle(style, rPr);

            assertNotNull(rPr.getSz());
            assertNull(rPr.getRFonts());
            assertNull(rPr.getB());
            assertNull(rPr.getI());
            assertNull(rPr.getU());
            assertNull(rPr.getColor());
        }
    }

    @Nested
    @DisplayName("Размер шрифта")
    class FontSize {

        @Test
        @DisplayName("12 pt → 24 half-points в w:sz и w:szCs")
        void twelvePoints_halfPoints24() {
            applier.applyTextStyle(new TextStyle(12.0, null, null, null, null, null), rPr);

            assertEquals(BigInteger.valueOf(24), rPr.getSz().getVal());
            assertEquals(BigInteger.valueOf(24), rPr.getSzCs().getVal());
        }

        @Test
        @DisplayName("0.5 pt → 1 half-point (минимальный дробный размер)")
        void halfPoint_roundsToOne() {
            applier.applyTextStyle(new TextStyle(0.5, null, null, null, null, null), rPr);

            assertEquals(BigInteger.valueOf(1), rPr.getSz().getVal());
            assertEquals(BigInteger.valueOf(1), rPr.getSzCs().getVal());
        }

        @Test
        @DisplayName("14.25 pt → 28.5 → round (half-up) → 29 half-points")
        void fractionalPoints_roundedHalfPoints() {
            applier.applyTextStyle(new TextStyle(14.25, null, null, null, null, null), rPr);

            assertEquals(BigInteger.valueOf(29), rPr.getSz().getVal());
            assertEquals(BigInteger.valueOf(29), rPr.getSzCs().getVal());
        }

        @Test
        @DisplayName("Один и тот же HpsMeasure для w:sz и w:szCs")
        void szAndSzCs_sameObject() {
            applier.applyTextStyle(new TextStyle(10.0, null, null, null, null, null), rPr);

            assertEquals(rPr.getSz(), rPr.getSzCs());
        }
    }

    @Nested
    @DisplayName("Шрифт")
    class FontName {

        @Test
        @DisplayName("fontName задаёт ascii, hAnsi и cs")
        void fontName_setsAllScriptVariants() {
            applier.applyTextStyle(new TextStyle(null, "Times New Roman", null, null, null, null), rPr);

            RFonts fonts = rPr.getRFonts();
            assertNotNull(fonts);
            assertEquals("Times New Roman", fonts.getAscii());
            assertEquals("Times New Roman", fonts.getHAnsi());
            assertEquals("Times New Roman", fonts.getCs());
        }
    }

    @Nested
    @DisplayName("Жирный и курсив (трёхзначная семантика)")
    class BoldItalic {

        @Test
        @DisplayName("bold = true → w:b с val=true")
        void boldTrue_set() {
            applier.applyTextStyle(new TextStyle(null, null, true, null, null, null), rPr);

            BooleanDefaultTrue b = rPr.getB();
            assertNotNull(b);
            assertTrue(b.isVal());
        }

        @Test
        @DisplayName("bold = false → w:b с val=false")
        void boldFalse_setWithFalse() {
            applier.applyTextStyle(new TextStyle(null, null, false, null, null, null), rPr);

            BooleanDefaultTrue b = rPr.getB();
            assertNotNull(b);
            assertTrue(!b.isVal());
        }

        @Test
        @DisplayName("italic = true → w:i с val=true")
        void italicTrue_set() {
            applier.applyTextStyle(new TextStyle(null, null, null, true, null, null), rPr);

            BooleanDefaultTrue i = rPr.getI();
            assertNotNull(i);
            assertTrue(i.isVal());
        }

        @Test
        @DisplayName("italic = false → w:i с val=false")
        void italicFalse_setWithFalse() {
            applier.applyTextStyle(new TextStyle(null, null, null, false, null, null), rPr);

            BooleanDefaultTrue i = rPr.getI();
            assertNotNull(i);
            assertTrue(!i.isVal());
        }
    }

    @Nested
    @DisplayName("Подчёркивание")
    class Underline {

        @Test
        @DisplayName("underline = true → w:u val=SINGLE")
        void underlineTrue_single() {
            applier.applyTextStyle(new TextStyle(null, null, null, null, true, null), rPr);

            U u = rPr.getU();
            assertNotNull(u);
            assertEquals(UnderlineEnumeration.SINGLE, u.getVal());
        }

        @Test
        @DisplayName("underline = false → w:u val=NONE")
        void underlineFalse_none() {
            applier.applyTextStyle(new TextStyle(null, null, null, null, false, null), rPr);

            U u = rPr.getU();
            assertNotNull(u);
            assertEquals(UnderlineEnumeration.NONE, u.getVal());
        }
    }

    @Nested
    @DisplayName("Цвет")
    class Color {

        @Test
        @DisplayName("color задаёт w:color")
        void color_set() {
            applier.applyTextStyle(new TextStyle(null, null, null, null, null, "FF0000"), rPr);

            assertNotNull(rPr.getColor());
            assertEquals("FF0000", rPr.getColor().getVal());
        }
    }

    @Nested
    @DisplayName("Полный набор")
    class FullStyle {

        @Test
        @DisplayName("Все поля заполнены — все элементы w:rPr присутствуют")
        void fullStyle_allElementsApplied() {
            TextStyle style = new TextStyle(
                    16.0, "Arial", true, false, true, "00FF00");

            applier.applyTextStyle(style, rPr);

            assertEquals(BigInteger.valueOf(32), rPr.getSz().getVal());
            assertEquals("Arial", rPr.getRFonts().getAscii());
            assertTrue(rPr.getB().isVal());
            assertTrue(!rPr.getI().isVal());
            assertEquals(UnderlineEnumeration.SINGLE, rPr.getU().getVal());
            assertEquals("00FF00", rPr.getColor().getVal());
        }
    }
}