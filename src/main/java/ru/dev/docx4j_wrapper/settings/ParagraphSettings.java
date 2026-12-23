package ru.dev.docx4j_wrapper.settings;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;

/**
 * Настройки абзаца.
 *
 * <p>Выравнивание, отступы и интервалы (twips, 1/20 пункта), keepNext,
 * ссылка на нумерация, {@code styleId} именованного абзацного стиля,
 * межстрочный интервал и табуляторы.</p>
 */
public class ParagraphSettings {
    
    private final ParagraphAlignment alignment;
    private final BigInteger leftIndent;
    private final BigInteger rightIndent;
    private final BigInteger firstLineIndent;
    private final BigInteger spacingBefore;
    private final BigInteger spacingAfter;
    private final Boolean keepNext;
    private final NumberingReference numbering;
    private final String styleId;
    private final LineSpacing lineSpacing;
    private final List<TabStop> tabStops;

    public ParagraphSettings(
            ParagraphAlignment alignment,
            BigInteger leftIndent,
            BigInteger rightIndent,
            BigInteger firstLineIndent,
            BigInteger spacingBefore,
            BigInteger spacingAfter,
            Boolean keepNext) {
        this(alignment, leftIndent, rightIndent, firstLineIndent,
                spacingBefore, spacingAfter, keepNext, null, null);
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
        this(alignment, leftIndent, rightIndent, firstLineIndent,
                spacingBefore, spacingAfter, keepNext, numbering, null);
    }

    public ParagraphSettings(
            ParagraphAlignment alignment,
            BigInteger leftIndent,
            BigInteger rightIndent,
            BigInteger firstLineIndent,
            BigInteger spacingBefore,
            BigInteger spacingAfter,
            Boolean keepNext,
            NumberingReference numbering,
            String styleId) {
        this(alignment, leftIndent, rightIndent, firstLineIndent,
                spacingBefore, spacingAfter, keepNext, numbering, styleId, null);
    }

    public ParagraphSettings(
            ParagraphAlignment alignment,
            BigInteger leftIndent,
            BigInteger rightIndent,
            BigInteger firstLineIndent,
            BigInteger spacingBefore,
            BigInteger spacingAfter,
            Boolean keepNext,
            NumberingReference numbering,
            String styleId,
            LineSpacing lineSpacing) {
        this(alignment, leftIndent, rightIndent, firstLineIndent,
                spacingBefore, spacingAfter, keepNext, numbering, styleId,
                lineSpacing, null);
    }

    public ParagraphSettings(
            ParagraphAlignment alignment,
            BigInteger leftIndent,
            BigInteger rightIndent,
            BigInteger firstLineIndent,
            BigInteger spacingBefore,
            BigInteger spacingAfter,
            Boolean keepNext,
            NumberingReference numbering,
            String styleId,
            LineSpacing lineSpacing,
            List<TabStop> tabStops) {

        this.alignment = alignment;
        this.leftIndent = leftIndent;
        this.rightIndent = rightIndent;
        this.firstLineIndent = firstLineIndent;
        this.spacingBefore = spacingBefore;
        this.spacingAfter = spacingAfter;
        this.keepNext = keepNext;
        this.numbering = numbering;
        this.styleId = styleId;
        this.lineSpacing = lineSpacing;

        if (tabStops == null) {
            this.tabStops = null;
        } else {
            // Цикл вместо contains(null): неизменяемые List.of
            // бросают NPE на contains(null).
            for (TabStop tabStop : tabStops) {
                if (tabStop == null) {
                    throw new IllegalArgumentException(
                            "Tab stops must not contain null elements");
                }
            }
            this.tabStops = Collections.unmodifiableList(new ArrayList<>(tabStops));
        }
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

    /**
     * @return идентификатор именованного стиля абзаца;
     *         {@code null} — стиль не задан
     */
    public String getStyleId() {
        return styleId;
    }

    /**
     * @return межстрочный интервал;
     *         {@code null} — интервал не задан (наследуется по умолчанию)
     */
    public LineSpacing getLineSpacing() {
        return lineSpacing;
    }

    /**
     * @return табуляторы абзаца ({@code w:tabs});
     *         {@code null} — табуляторы не заданы
     */
    public List<TabStop> getTabStops() {
        return tabStops;
    }
}
