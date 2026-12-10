package ru.dev.docx4j_wrapper.settings;

import java.math.BigInteger;

import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;

public class ParagraphSettings {
    
    private final ParagraphAlignment alignment;
    private final BigInteger leftIndent;
    private final BigInteger rightIndent;
    private final BigInteger firstLineIndent;
    private final BigInteger spacingBefore;
    private final BigInteger spacingAfter;
    private final Boolean keepNext;
    private final NumberingReference numbering;

    public ParagraphSettings(
            ParagraphAlignment alignment,
            BigInteger leftIndent,
            BigInteger rightIndent,
            BigInteger firstLineIndent,
            BigInteger spacingBefore,
            BigInteger spacingAfter,
            Boolean keepNext) {
        this(alignment, leftIndent, rightIndent, firstLineIndent,
                spacingBefore, spacingAfter, keepNext, null);
    }

    public ParagraphSettings(
            ParagraphAlignment alignment,
            BigInteger leftIndent,
            BigInteger rightIndent,
            BigInteger firstLineIndent,
            BigInteger spacingBefore,
            BigInteger spacingAfter,
            Boolean keepNext,
            NumberingReference numbering) {

        this.alignment = alignment;
        this.leftIndent = leftIndent;
        this.rightIndent = rightIndent;
        this.firstLineIndent = firstLineIndent;
        this.spacingBefore = spacingBefore;
        this.spacingAfter = spacingAfter;
        this.keepNext = keepNext;
        this.numbering = numbering;
    }

    public ParagraphAlignment getAlignment() {
        return alignment;
    }

    public BigInteger getLeftIndent() {
        return leftIndent;
    }

    public BigInteger getRightIndent() {
        return rightIndent;
    }

    public BigInteger getFirstLineIndent() {
        return firstLineIndent;
    }

    public BigInteger getSpacingBefore() {
        return spacingBefore;
    }

    public BigInteger getSpacingAfter() {
        return spacingAfter;
    }

    public Boolean getKeepNext() {
        return keepNext;
    }

    public NumberingReference getNumbering() {
        return numbering;
    }
}
