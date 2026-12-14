package ru.dev.docx4j_wrapper.builder;

import java.math.BigInteger;

import org.docx4j.jaxb.Context;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.Body;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.STPageOrientation;
import org.docx4j.wml.SectPr;

/**
 * Альтернативный путь настройки страницы: пишет {@code w:pgSz}/{@code w:pgMar}
 * напрямую в пакет, обходя модель.
 *
 * @deprecated Используйте путь модели: {@link PageLayoutBuilder} →
 * {@link ru.dev.docx4j_wrapper.settings.PageSettings} →
 * {@code SectionSettings} (применяется {@code Docx4jPageLayoutApplier}):
 * формат и произвольный размер страницы, ориентация, поля, gutter,
 * отступы колонтитулов, флаги разных страниц, рамка, вертикальное
 * выравнивание. Удаление — отдельное решение о совместимости.
 */
@Deprecated
public class DocumentPageSettingsBuilder {

    public enum PageFormat {
        A4, A5
    }

    public enum Orientation {
        PORTRAIT, LANDSCAPE
    }

    private double top = 2.0;
    private double bottom = 2.0;
    private double left = 2.0;
    private double right = 2.0;

    private PageFormat format = PageFormat.A4;
    private Orientation orientation = Orientation.PORTRAIT;

    public DocumentPageSettingsBuilder top(double value) {
        this.top = value;
        return this;
    }

    public DocumentPageSettingsBuilder bottom(double value) {
        this.bottom = value;
        return this;
    }

    public DocumentPageSettingsBuilder left(double value) {
        this.left = value;
        return this;
    }

    public DocumentPageSettingsBuilder right(double value) {
        this.right = value;
        return this;
    }

    public DocumentPageSettingsBuilder margins(
            double top, double bottom,
            double left, double right) {

        this.top = top;
        this.bottom = bottom;
        this.left = left;
        this.right = right;

        return this;
    }

    public DocumentPageSettingsBuilder format(PageFormat format) {
        this.format = format;
        return this;
    }

    public DocumentPageSettingsBuilder orientation(
            Orientation orientation) {
        this.orientation = orientation;
        return this;
    }

    private BigInteger cmToDxa(double cm) {
        return BigInteger.valueOf(
            Math.round(cm * 1440.0 / 2.54)
        );
    }

    public void build(WordprocessingMLPackage wordMLPackage) throws Exception {

        ObjectFactory factory = Context.getWmlObjectFactory();

        Body body = wordMLPackage.getMainDocumentPart()
            .getJaxbElement()
            .getBody();

        SectPr sectPr = body.getSectPr();

        if (sectPr == null) {
            sectPr = factory.createSectPr();
            body.setSectPr(sectPr);
        }

        SectPr.PgMar margins = factory.createSectPrPgMar();

        margins.setTop(cmToDxa(top));
        margins.setBottom(cmToDxa(bottom));
        margins.setLeft(cmToDxa(left));
        margins.setRight(cmToDxa(right));

        sectPr.setPgMar(margins);

        SectPr.PgSz pageSize = factory.createSectPrPgSz();

        BigInteger width;
        BigInteger height;

        if (format == PageFormat.A5) {
            width = BigInteger.valueOf(8391);
            height = BigInteger.valueOf(11906);
        } else {
            width = BigInteger.valueOf(11906);
            height = BigInteger.valueOf(16838);
        }

        if (orientation == Orientation.LANDSCAPE) {
            BigInteger temp = width;
            width = height;
            height = temp;

            pageSize.setOrient(STPageOrientation.LANDSCAPE);
        } else {
            pageSize.setOrient(STPageOrientation.PORTRAIT);
        }

        pageSize.setW(width);
        pageSize.setH(height);

        sectPr.setPgSz(pageSize);
    }
}
