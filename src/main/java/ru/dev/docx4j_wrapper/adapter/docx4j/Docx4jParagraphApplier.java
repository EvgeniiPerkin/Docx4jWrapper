package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.math.BigInteger;

import org.docx4j.jaxb.Context;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.Color;
import org.docx4j.wml.HpsMeasure;
import org.docx4j.wml.Jc;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.PPrBase;
import org.docx4j.wml.R;
import org.docx4j.wml.RFonts;
import org.docx4j.wml.RPr;
import org.docx4j.wml.Text;
import org.docx4j.wml.U;
import org.docx4j.wml.UnderlineEnumeration;

import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.NumberingReference;
import ru.dev.docx4j_wrapper.settings.ParagraphSettings;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;

public final class Docx4jParagraphApplier {

    private final ObjectFactory factory;
    private final Docx4jNumberingApplier numberingApplier;

    public Docx4jParagraphApplier() {
        this(null);
    }

    public Docx4jParagraphApplier(Docx4jNumberingApplier numberingApplier) {
        this.factory = Context.getWmlObjectFactory();
        this.numberingApplier = numberingApplier;
    }

    public P apply(ParagraphContent content) {
        P paragraph = factory.createP();

        applyParagraphSettings(paragraph, content.getSettings());

        for (TextRun textRun : content.getRuns()) {
            paragraph.getContent().add(applyTextRun(textRun));
        }

        return paragraph;
    }

    private void applyParagraphSettings(
            P paragraph,
            ParagraphSettings settings) {

        if (settings == null) {
            return;
        }

        PPr pPr = factory.createPPr();

        if (settings.getAlignment() != null) {
            Jc jc = factory.createJc();
            jc.setVal(mapAlignment(settings.getAlignment()));
            pPr.setJc(jc);
        }

        if (hasIndentation(settings)) {
            PPrBase.Ind ind = factory.createPPrBaseInd();
            ind.setLeft(settings.getLeftIndent());
            ind.setRight(settings.getRightIndent());
            ind.setFirstLine(settings.getFirstLineIndent());
            pPr.setInd(ind);
        }

        if (settings.getSpacingBefore() != null || settings.getSpacingAfter() != null) {
            PPrBase.Spacing spacing = factory.createPPrBaseSpacing();

            spacing.setBefore(settings.getSpacingBefore());
            spacing.setAfter(settings.getSpacingAfter());

            pPr.setSpacing(spacing);
        }

        if (settings.getKeepNext() != null) {
            BooleanDefaultTrue keepNext = factory.createBooleanDefaultTrue();
            keepNext.setVal(settings.getKeepNext());
            pPr.setKeepNext(keepNext);
        }

        applyNumbering(pPr, settings);

        paragraph.setPPr(pPr);
    }

    private boolean hasIndentation(ParagraphSettings settings) {
        return settings.getLeftIndent() != null
            || settings.getRightIndent() != null
            || settings.getFirstLineIndent() != null;
    }

    private void applyNumbering(PPr pPr, ParagraphSettings settings) {
        NumberingReference numbering = settings.getNumbering();
        if (numbering == null || numberingApplier == null) {
            return;
        }

        BigInteger numId = numberingApplier.register(
                numbering.getDefinition());

        PPrBase.NumPr numPr = factory.createPPrBaseNumPr();

        PPrBase.NumPr.Ilvl ilvl = factory.createPPrBaseNumPrIlvl();
        ilvl.setVal(BigInteger.valueOf(numbering.getLevel()));
        numPr.setIlvl(ilvl);

        PPrBase.NumPr.NumId numIdElement = factory.createPPrBaseNumPrNumId();
        numIdElement.setVal(numId);
        numPr.setNumId(numIdElement);

        pPr.setNumPr(numPr);
    }

    private R applyTextRun(TextRun textRun) {
        R run = factory.createR();

        if (textRun.getStyle() != null) {
            run.setRPr(applyTextStyle(textRun.getStyle()));
        }

        Text text = factory.createText();
        text.setValue(textRun.getText());
        text.setSpace("preserve");

        run.getContent().add(text);

        return run;
    }

    private RPr applyTextStyle(TextStyle style) {
        RPr rPr = factory.createRPr();

        if (style.getFontSize() != null) {
            BigInteger halfPoints = BigInteger.valueOf(
                Math.round(style.getFontSize() * 2));

            HpsMeasure size = factory.createHpsMeasure();
            size.setVal(halfPoints);

            rPr.setSz(size);
            rPr.setSzCs(size);
        }

        if (style.getFontName() != null) {
            RFonts fonts = factory.createRFonts();

            fonts.setAscii(style.getFontName());
            fonts.setHAnsi(style.getFontName());
            fonts.setCs(style.getFontName());

            rPr.setRFonts(fonts);
        }

        if (style.getBold() != null) {
            BooleanDefaultTrue bold = factory.createBooleanDefaultTrue();
            bold.setVal(style.getBold());
            rPr.setB(bold);
        }

        if (style.getItalic() != null) {
            BooleanDefaultTrue italic = factory.createBooleanDefaultTrue();
            italic.setVal(style.getItalic());
            rPr.setI(italic);
        }

        if (style.getUnderline() != null) {
            U underline = factory.createU();

            underline.setVal(
                style.getUnderline()
                    ? UnderlineEnumeration.SINGLE
                    : UnderlineEnumeration.NONE);

            rPr.setU(underline);
        }

        if (style.getColor() != null) {
            Color color = factory.createColor();
            color.setVal(style.getColor());
            rPr.setColor(color);
        }

        return rPr;
    }

    private JcEnumeration mapAlignment(ParagraphAlignment alignment) {
        switch (alignment) {
            case LEFT:
                return JcEnumeration.LEFT;
            case CENTER:
                return JcEnumeration.CENTER;
            case RIGHT:
                return JcEnumeration.RIGHT;
            case JUSTIFY:
                return JcEnumeration.BOTH;
            default:
                throw new IllegalArgumentException("Unsupported paragraph alignment: " + alignment);
        }
    }
}
