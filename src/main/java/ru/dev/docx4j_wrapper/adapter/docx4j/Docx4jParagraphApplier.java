package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.math.BigInteger;

import org.docx4j.jaxb.Context;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.Jc;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.PPrBase;
import org.docx4j.wml.R;
import org.docx4j.wml.RPr;
import org.docx4j.wml.Text;

import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.NumberingReference;
import ru.dev.docx4j_wrapper.settings.ParagraphSettings;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;

public final class Docx4jParagraphApplier {

    private final ObjectFactory factory;
    private final Docx4jNumberingApplier numberingApplier;
    private final Docx4jStyleApplier styleApplier;
    private final java.util.Set<String> registeredStyleIds;

    public Docx4jParagraphApplier() {
        this(null, null);
    }

    public Docx4jParagraphApplier(Docx4jNumberingApplier numberingApplier) {
        this(numberingApplier, null);
    }

    /**
     * @param numberingApplier applier нумерации; может быть {@code null}
     * @param registeredStyleIds множество styleId стилей, зарегистрированных
     *        в документном реестре; {@code null} — проверка отключена
     *        (старое поведение)
     */
    public Docx4jParagraphApplier(
            Docx4jNumberingApplier numberingApplier,
            java.util.Set<String> registeredStyleIds) {
        this.factory = Context.getWmlObjectFactory();
        this.numberingApplier = numberingApplier;
        this.styleApplier = new Docx4jStyleApplier();
        this.registeredStyleIds = registeredStyleIds;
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

        applyStyleReference(pPr, settings.getStyleId());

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

    private void applyStyleReference(PPr pPr, String styleId) {
        if (styleId == null) {
            return;
        }

        if (registeredStyleIds == null || !registeredStyleIds.contains(styleId)) {
            throw new IllegalStateException(
                    "Paragraph references unregistered style id '" + styleId + "'");
        }

        PPrBase.PStyle pStyle = factory.createPPrBasePStyle();
        pStyle.setVal(styleId);
        pPr.setPStyle(pStyle);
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
            RPr rPr = factory.createRPr();
            styleApplier.applyTextStyle(textRun.getStyle(), rPr);
            run.setRPr(rPr);
        }

        Text text = factory.createText();
        text.setValue(textRun.getText());
        text.setSpace("preserve");

        run.getContent().add(text);

        return run;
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
