package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.math.BigInteger;

import org.docx4j.jaxb.Context;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.Br;
import org.docx4j.wml.CTTabStop;
import org.docx4j.wml.STBrType;
import org.docx4j.wml.STTabJc;
import org.docx4j.wml.Tabs;
import org.docx4j.wml.Jc;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.PPrBase;
import org.docx4j.wml.R;
import org.docx4j.wml.RPr;
import org.docx4j.wml.Text;

import ru.dev.docx4j_wrapper.content.HyperlinkContent;
import ru.dev.docx4j_wrapper.content.InlineImage;
import ru.dev.docx4j_wrapper.content.PageBreakRun;
import ru.dev.docx4j_wrapper.content.PageNumberRun;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.ParagraphContentElement;
import ru.dev.docx4j_wrapper.content.TabRun;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.NumberingReference;
import ru.dev.docx4j_wrapper.settings.ParagraphSettings;
import ru.dev.docx4j_wrapper.settings.TabStop;
import org.docx4j.wml.STLineSpacingRule;
import ru.dev.docx4j_wrapper.settings.enums.LineSpacingRule;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;
import ru.dev.docx4j_wrapper.settings.enums.TabAlignment;

/**
 * Применяет абзацы к docx4j.
 *
 * <p>Семантика проверки ссылок на стили ({@code w:pStyle}) зависит от
 * {@code registeredStyleIds} (реестр стилей документа): {@code != null} —
 * каждый {@code styleId} проверяется по реестру, незарегистрированный
 * стиль отклоняется; {@code null} — проверка отключена, ссылка на
 * несуществующий стиль пройдёт в DOCX как есть.</p>
 */
public final class Docx4jParagraphApplier {

    private final ObjectFactory factory;
    private final Docx4jNumberingApplier numberingApplier;
    private final Docx4jStyleApplier styleApplier;
    private final java.util.Set<String> registeredStyleIds;

    /**
     * Фабрика inline-изображений; {@code null}, если applier создан
     * без контекста документа.
     */
    private final Docx4jInlineImageFactory imageFactory;

    /**
     * Фабрика внешних гиперссылок; {@code null}, если applier создан
     * без контекста документа.
     */
    private final Docx4jHyperlinkFactory hyperlinkFactory;

    public Docx4jParagraphApplier() {
        this(null, null);
    }

    public Docx4jParagraphApplier(Docx4jNumberingApplier numberingApplier) {
        this(numberingApplier, null);
    }

    /**
     * Создаёт applier с фабрикой inline-изображений.
     *
     * <p>{@code registeredStyleIds} имеет ту же семантику, что описана
     * в Javadoc публичного конструктора: {@code null} — проверка ссылок
     * на стили отключена.</p>
     */
    Docx4jParagraphApplier(
            Docx4jNumberingApplier numberingApplier,
            java.util.Set<String> registeredStyleIds,
            Docx4jInlineImageFactory imageFactory) {
        this(numberingApplier, registeredStyleIds, imageFactory, null);
    }

    Docx4jParagraphApplier(
            Docx4jNumberingApplier numberingApplier,
            java.util.Set<String> registeredStyleIds,
            Docx4jInlineImageFactory imageFactory,
            Docx4jHyperlinkFactory hyperlinkFactory) {
        this.factory = Context.getWmlObjectFactory();
        this.numberingApplier = numberingApplier;
        this.styleApplier = new Docx4jStyleApplier();
        this.registeredStyleIds = registeredStyleIds;
        this.imageFactory = imageFactory;
        this.hyperlinkFactory = hyperlinkFactory;
    }

    /**
     * @param numberingApplier applier нумерации; может быть {@code null}
     * @param registeredStyleIds множество styleId стилей, зарегистрированных
     *        в документном реестре; семантика зависит от значения:
     *        <ul>
     *          <li>{@code != null} — каждый {@code styleId} абзаца
     *              проверяется по реестру; незарегистрированный стиль
     *              отклоняется с {@link IllegalStateException};</li>
     *          <li>{@code null} — проверка отключена: любой
     *              {@code styleId} записывается в {@code w:pStyle} как
     *              есть, и ссылка на несуществующий стиль может привести
     *              к некорректному DOCX (Word молча откатится к стилю
     *              по умолчанию).</li>
     *        </ul>
     */
    public Docx4jParagraphApplier(
            Docx4jNumberingApplier numberingApplier,
            java.util.Set<String> registeredStyleIds) {
        this.factory = Context.getWmlObjectFactory();
        this.numberingApplier = numberingApplier;
        this.styleApplier = new Docx4jStyleApplier();
        this.registeredStyleIds = registeredStyleIds;
        this.imageFactory = null;
        this.hyperlinkFactory = null;
    }

    public P apply(ParagraphContent content) {
        return apply(content, null);
    }

    /**
     * Применяет абзац; {@code targetPart} — владелец relationship
     * для inline-изображений (например {@code HeaderPart});
     * {@code null} — MainDocumentPart.
     */
    public P apply(ParagraphContent content, org.docx4j.openpackaging.parts.Part targetPart) {
        P paragraph = factory.createP();

        applyParagraphSettings(paragraph, content.getSettings());

        // Единый источник истины — элементы в исходном порядке.
        for (ParagraphContentElement element : content.getElements()) {
            if (element instanceof TextRun textRun) {
                paragraph.getContent().add(applyTextRun(textRun));
            } else if (element instanceof InlineImage image) {
                paragraph.getContent().add(applyInlineImage(image, targetPart));
            } else if (element instanceof PageNumberRun pageNumberRun) {
                paragraph.getContent().add(applyPageNumberRun(pageNumberRun));
            } else if (element instanceof HyperlinkContent hyperlink) {
                paragraph.getContent().add(
                        applyHyperlink(hyperlink, targetPart));
            } else if (element instanceof PageBreakRun) {
                paragraph.getContent().add(applyPageBreakRun());
            } else if (element instanceof TabRun tabRun) {
                paragraph.getContent().add(applyTabRun(tabRun));
            }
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

        if (settings.getSpacingBefore() != null || settings.getSpacingAfter() != null
                || settings.getLineSpacing() != null) {
            PPrBase.Spacing spacing = factory.createPPrBaseSpacing();

            spacing.setBefore(settings.getSpacingBefore());
            spacing.setAfter(settings.getSpacingAfter());

            if (settings.getLineSpacing() != null) {
                spacing.setLine(settings.getLineSpacing().getValue());
                spacing.setLineRule(mapLineSpacingRule(
                        settings.getLineSpacing().getRule()));
            }

            pPr.setSpacing(spacing);
        }

        if (settings.getKeepNext() != null) {
            BooleanDefaultTrue keepNext = factory.createBooleanDefaultTrue();
            keepNext.setVal(settings.getKeepNext());
            pPr.setKeepNext(keepNext);
        }

        applyTabStops(pPr, settings);

        applyNumbering(pPr, settings);

        paragraph.setPPr(pPr);
    }

    private void applyStyleReference(PPr pPr, String styleId) {
        if (styleId == null) {
            return;
        }

        // {@code null} — проверка отключена (см. Javadoc конструктора).
        if (registeredStyleIds != null && !registeredStyleIds.contains(styleId)) {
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

    /**
     * Применяет табуляторы абзаца: {@code w:tabs/w:tab} с позицией
     * ({@code w:pos}, twips) и выравниванием ({@code w:val}).
     * {@code null} или пустой список — {@code w:tabs} не создаётся.
     */
    private void applyTabStops(PPr pPr, ParagraphSettings settings) {
        if (settings.getTabStops() == null || settings.getTabStops().isEmpty()) {
            return;
        }

        Tabs tabs = factory.createTabs();

        for (TabStop tabStop : settings.getTabStops()) {
            CTTabStop tab = factory.createCTTabStop();
            tab.setVal(mapTabAlignment(tabStop.getAlignment()));
            tab.setPos(tabStop.getPosition());
            tabs.getTab().add(tab);
        }

        pPr.setTabs(tabs);
    }

    private STTabJc mapTabAlignment(TabAlignment alignment) {
        switch (alignment) {
            case LEFT:
                return STTabJc.LEFT;
            case CENTER:
                return STTabJc.CENTER;
            case RIGHT:
                return STTabJc.RIGHT;
            default:
                throw new IllegalArgumentException(
                        "Unsupported tab alignment: " + alignment);
        }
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

    /**
     * Создаёт {@code w:r > w:drawing > wp:inline} для изображения
     * внутри абзаца.
     *
     * @throws IllegalStateException если applier создан без контекста
     *         документа (фабрика отсутствует)
     */
    private R applyInlineImage(InlineImage image,
            org.docx4j.openpackaging.parts.Part targetPart) {
        if (imageFactory == null) {
            throw new IllegalStateException(
                    "InlineImage requires Docx4jParagraphApplier "
                    + "created with DocumentContext");
        }

        org.docx4j.wml.Drawing drawing = imageFactory.createInlineDrawing(
                image.getData(), image.getName(), image.getAltText(),
                image.getWidthEmu(), image.getHeightEmu(), targetPart);

        R run = factory.createR();
        run.getContent().add(factory.createRDrawing(drawing));
        return run;
    }

    /**
     * Создаёт run с полем номера страницы ({@code PAGE}) через общий
     * {@link Docx4jPageNumberFieldFactory}. Индивидуальное форматирование
     * модели применяется к {@code w:rPr} run'а.
     */
    /**
     * Создаёт {@code w:hyperlink} с внешним relationship через
     * {@link Docx4jHyperlinkFactory}. Relationship регистрируется в
     * части-владельце абзаца ({@code targetPart} или MainDocumentPart).
     *
     * @throws IllegalStateException если applier создан без контекста
     *         документа (фабрика отсутствует)
     */
    private P.Hyperlink applyHyperlink(HyperlinkContent hyperlink,
            org.docx4j.openpackaging.parts.Part targetPart) {
        if (hyperlinkFactory == null) {
            throw new IllegalStateException(
                    "HyperlinkContent requires Docx4jParagraphApplier "
                    + "created with DocumentContext");
        }
        return hyperlinkFactory.createHyperlink(hyperlink, targetPart);
    }

    private R applyPageNumberRun(PageNumberRun pageNumberRun) {
        RPr rPr = null;
        if (pageNumberRun.getStyle() != null) {
            rPr = factory.createRPr();
            styleApplier.applyTextStyle(pageNumberRun.getStyle(), rPr);
        }
        return Docx4jPageNumberFieldFactory.createPageNumberRun(rPr);
    }

    /**
     * Создаёт run с разрывом страницы: {@code w:r > w:br} с типом
     * {@code page}. Форматирование и параметры разрыву не требуются.
     */
    private R applyPageBreakRun() {
        R run = factory.createR();

        Br br = factory.createBr();
        br.setType(STBrType.PAGE);
        run.getContent().add(br);

        return run;
    }

    /**
     * Создаёт run с символом табуляции ({@code w:tab}).
     * Индивидуальное форматирование модели (например, подчёркивание)
     * применяется к {@code w:rPr} run'а.
     */
    private R applyTabRun(TabRun tabRun) {
        R run = factory.createR();

        if (tabRun.getStyle() != null) {
            RPr rPr = factory.createRPr();
            styleApplier.applyTextStyle(tabRun.getStyle(), rPr);
            run.setRPr(rPr);
        }

        run.getContent().add(factory.createRTab());

        return run;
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

    private STLineSpacingRule mapLineSpacingRule(LineSpacingRule rule) {
        switch (rule) {
            case AUTO:
                return STLineSpacingRule.AUTO;
            case EXACT:
                return STLineSpacingRule.EXACT;
            case AT_LEAST:
                return STLineSpacingRule.AT_LEAST;
            default:
                throw new IllegalArgumentException("Unsupported line spacing rule: " + rule);
        }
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
