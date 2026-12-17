package ru.dev.docx4j_wrapper.adapter.docx4j;

import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.settings.GutterSettings;
import ru.dev.docx4j_wrapper.settings.HeaderFooterSettings;
import ru.dev.docx4j_wrapper.settings.MarginSettings;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.VerticalAlignment;

import java.math.BigInteger;
import java.util.Objects;

import org.docx4j.openpackaging.exceptions.InvalidFormatException;
import org.docx4j.openpackaging.parts.WordprocessingML.DocumentSettingsPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.jaxb.Context;
import org.docx4j.wml.Body;
import org.docx4j.wml.CTSettings;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.CTVerticalJc;
import org.docx4j.wml.STVerticalJc;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.STPageOrientation;
import org.docx4j.wml.SectPr;
import org.docx4j.wml.SectPr.PgMar;
import org.docx4j.wml.SectPr.PgSz;

/**
 * Применяет {@link PageSettings} к {@code SectPr}: размер и ориентация
 * страницы, поля, буквица, отступы колонтитулов, флаги разных страниц,
 * рамка и вертикальное выравнивание.
 */
public class Docx4jPageLayoutApplier implements PageLayoutApplier {
    
    public Docx4jPageLayoutApplier() { }

    @Override
    public void apply(PageSettings settings, DocumentContext context) {
    
        Objects.requireNonNull(settings, "PageSettings must not be null");
        Objects.requireNonNull(context, "DocumentContext must not be null");
        Objects.requireNonNull(settings.getPageSize(), "PageSizeSettings must not be null");
        Objects.requireNonNull(settings.getMargins(), "MarginSettings must not be null");
        Objects.requireNonNull(settings.getOrientation(), "Orientation must not be null");
    
        ObjectFactory factory = Context.getWmlObjectFactory();

        SectPr sectPr = getOrCreateSectPr(context, factory);

        PageSizeSettings size = settings.getPageSize();
        PgSz pgSz = factory.createSectPrPgSz();
        pgSz.setW(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(size.getWidth())));
        pgSz.setH(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(size.getHeight())));
        pgSz.setOrient(settings.getOrientation() == Orientation.LANDSCAPE
            ? STPageOrientation.LANDSCAPE
            : STPageOrientation.PORTRAIT
        );
        sectPr.setPgSz(pgSz);

        MarginSettings margins = settings.getMargins();

        PgMar pgMar = getOrCreatePgMar(sectPr, factory);
        pgMar.setTop(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(margins.getTop())));
        pgMar.setBottom(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(margins.getBottom())));
        pgMar.setLeft(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(margins.getLeft())));
        pgMar.setRight(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(margins.getRight())));

        if (margins.isMirrorMargins()) {
            applyMirrorMargins(context.getMainDocumentPart());
        }

        GutterSettings gutter = settings.getGutter();
        if (gutter != null) {
            pgMar.setGutter(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(gutter.getSize())));
        }

        HeaderFooterSettings headerFooter = settings.getHeaderFooter();
        if (headerFooter != null) {
            pgMar.setHeader(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(headerFooter.getHeaderMargin())));
            pgMar.setFooter(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(headerFooter.getFooterMargin())));

            if (headerFooter.isDifferentFirstPage()) {
                sectPr.setTitlePg(new BooleanDefaultTrue());
            }

            if (headerFooter.isDifferentOddAndEvenPages()) {
                applyEvenAndOddHeaders(context.getMainDocumentPart());
            }
        }

        VerticalAlignment verticalAlignment = settings.getVerticalAlignment();
        if (verticalAlignment != null) {
            CTVerticalJc vAlign = factory.createCTVerticalJc();
            vAlign.setVal(toSTVerticalJc(verticalAlignment));
            sectPr.setVAlign(vAlign);
        }
    }

    private STVerticalJc toSTVerticalJc(VerticalAlignment alignment) {
        return switch (alignment) {
            case TOP -> STVerticalJc.TOP;
            case CENTER -> STVerticalJc.CENTER;
            case BOTH -> STVerticalJc.BOTH;
            case BOTTOM -> STVerticalJc.BOTTOM;
        };
    }

    private void applyEvenAndOddHeaders(MainDocumentPart mainDocumentPart) {
        DocumentSettingsPart settingsPart;
        try {
            settingsPart = mainDocumentPart.getDocumentSettingsPart(true);
        } catch (InvalidFormatException e) {
            throw new IllegalStateException(
                "Failed to get or create SettingsPart", e);
        }
        CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
        settings.setEvenAndOddHeaders(new BooleanDefaultTrue());
    }

    private void applyMirrorMargins(MainDocumentPart mainDocumentPart) {
        DocumentSettingsPart settingsPart;
        try {
            settingsPart = mainDocumentPart.getDocumentSettingsPart(true);
        } catch (InvalidFormatException e) {
            throw new IllegalStateException(
                "Failed to get or create SettingsPart", e);
        }
        CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
        settings.setMirrorMargins(new BooleanDefaultTrue());
    }

    private PgMar getOrCreatePgMar(SectPr sectPr, ObjectFactory factory) {
        PgMar pgMar = sectPr.getPgMar();
        if (pgMar == null) {
            pgMar = factory.createSectPrPgMar();
            sectPr.setPgMar(pgMar);
        }
        return pgMar;
    }

    private SectPr getOrCreateSectPr(
            DocumentContext context,
            ObjectFactory factory) {

        Body body = context.getMainDocumentPart()
                .getJaxbElement()
                .getBody();

        if (body.getSectPr() == null) {
            body.setSectPr(factory.createSectPr());
        }

        return body.getSectPr();
    }
}
