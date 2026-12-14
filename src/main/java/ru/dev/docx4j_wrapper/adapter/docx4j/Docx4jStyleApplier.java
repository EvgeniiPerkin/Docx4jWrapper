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
 *   <li>{@code w:u} — подчёркивание ({@code SINGLE}/{@code NONE});</li>
 *   <li>{@code w:color} — цвет текста.</li>
 * </ul>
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
    }
}