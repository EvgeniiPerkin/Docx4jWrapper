package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.math.BigInteger;

import org.docx4j.jaxb.Context;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.Color;
import org.docx4j.wml.HpsMeasure;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.RFonts;
import org.docx4j.wml.RPr;
import org.docx4j.wml.U;
import org.docx4j.wml.UnderlineEnumeration;

import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.TextVerticalAlignment;
import ru.dev.docx4j_wrapper.settings.enums.UnderlineType;

/**
 * Применяет символьное форматирование {@link TextStyle} к свойствам run'а
 * ({@code w:rPr}).
 *
 * <p>Отвечает за поэлементное заполнение {@code RPr} по трёхзначной
 * семантике {@code Boolean} ({@code true} — включить, {@code false} —
 * отключить, {@code null} — не задавать):
 * <ul>
 *   <li>{@code w:sz}/{@code w:szCs} — размер шрифта в half-points
 *       (пункты × 2);</li>
 *   <li>{@code w:rFonts} — ascii/hAnsi/cs;</li>
 *   <li>{@code w:b}, {@code w:i} — жирный/курсив
 *       ({@code BooleanDefaultTrue});</li>
 *   <li>{@code w:u} — подчёркивание: {@code underlineType} имеет
 *       приоритет над {@code underline} ({@code true} — {@code SINGLE},
 *       {@code false} — {@code NONE});</li>
 *   <li>{@code w:color} — цвет текста;</li>
 *   <li>{@code w:strike}, {@code w:dstrike} — зачёркивание одинарное
 *       и двойное ({@code BooleanDefaultTrue});</li>
 *   <li>{@code w:highlight} — цвет подсветки (ST_Highlight);</li>
 *   <li>{@code w:vertAlign} — вертикальное выравнивание текста
 *       ({@code baseline}/{@code superscript}/{@code subscript}).</li>
 * </ul>
 *
 * <p>Каждый тег пишется только если свойство модели не {@code null} —
 * {@code null} не сбрасывает ранее заданные свойства run'а.</p>
 */
public final class Docx4jStyleApplier {

    private final ObjectFactory factory;

    public Docx4jStyleApplier() {
        this.factory = Context.getWmlObjectFactory();
    }

    /**
     * Заполняет {@code rPr} значениями из {@code style}.
     * Поля со значением {@code null} не изменяют {@code rPr}.
     *
     * @param style символьное форматирование; {@code null} — ничего не применять
     * @param rPr   свойства run'а для заполнения
     */
    public void applyTextStyle(TextStyle style, RPr rPr) {
        if (style == null) {
            return;
        }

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

        UnderlineType underlineType = style.getUnderlineType();
        if (underlineType != null) {
            U underline = factory.createU();
            underline.setVal(mapUnderlineType(underlineType));
            rPr.setU(underline);
        } else if (style.getUnderline() != null) {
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

        if (style.getStrikethrough() != null) {
            BooleanDefaultTrue strike = factory.createBooleanDefaultTrue();
            strike.setVal(style.getStrikethrough());
            rPr.setStrike(strike);
        }

        if (style.getDoubleStrikethrough() != null) {
            BooleanDefaultTrue dstrike = factory.createBooleanDefaultTrue();
            dstrike.setVal(style.getDoubleStrikethrough());
            rPr.setDstrike(dstrike);
        }

        if (style.getHighlight() != null) {
            org.docx4j.wml.Highlight highlight = factory.createHighlight();
            highlight.setVal(style.getHighlight());
            rPr.setHighlight(highlight);
        }

        if (style.getVerticalAlignment() != null) {
            org.docx4j.wml.CTVerticalAlignRun vertAlign =
                    factory.createCTVerticalAlignRun();
            vertAlign.setVal(
                    mapVerticalAlignment(style.getVerticalAlignment()));
            rPr.setVertAlign(vertAlign);
        }
    }

    /**
     * Преобразует {@link UnderlineType} в значение OOXML {@code w:u}.
     */
    private static UnderlineEnumeration mapUnderlineType(
            UnderlineType underlineType) {

        return switch (underlineType) {
            case NONE -> UnderlineEnumeration.NONE;
            case SINGLE -> UnderlineEnumeration.SINGLE;
            case DOUBLE -> UnderlineEnumeration.DOUBLE;
            case DOTTED -> UnderlineEnumeration.DOTTED;
            case DASH -> UnderlineEnumeration.DASH;
            case WAVE -> UnderlineEnumeration.WAVE;
            case WORDS -> UnderlineEnumeration.WORDS;
        };
    }

    /**
     * Преобразует {@link TextVerticalAlignment} в значение OOXML
     * {@code w:vertAlign}.
     */
    private static org.docx4j.wml.STVerticalAlignRun mapVerticalAlignment(
            TextVerticalAlignment verticalAlignment) {

        return switch (verticalAlignment) {
            case BASELINE -> org.docx4j.wml.STVerticalAlignRun.BASELINE;
            case SUPERSCRIPT -> org.docx4j.wml.STVerticalAlignRun.SUPERSCRIPT;
            case SUBSCRIPT -> org.docx4j.wml.STVerticalAlignRun.SUBSCRIPT;
        };
    }
}