package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.math.BigInteger;
import java.util.Objects;

import org.docx4j.jaxb.Context;
import org.docx4j.wml.Body;
import org.docx4j.wml.CTBorder;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.SectPr;
import org.docx4j.wml.SectPr.PgBorders;
import org.docx4j.wml.STBorder;
import org.docx4j.wml.STPageBorderDisplay;

import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.settings.BorderSettings;
import ru.dev.docx4j_wrapper.settings.enums.BorderDisplay;
import ru.dev.docx4j_wrapper.settings.enums.BorderStyle;

/**
 * Применяет {@link BorderSettings} к рамке страницы ({@code w:pgBorders}).
 */
public class Docx4jBorderApplier {
    public Docx4jBorderApplier() {
    }

    public void apply(BorderSettings settings, DocumentContext context) {

        Objects.requireNonNull(settings, "BorderSettings must not be null");
        Objects.requireNonNull(context, "WordprocessingMLPackage must not be null");

        ObjectFactory factory = Context.getWmlObjectFactory();

        SectPr sectPr = getOrCreateSectPr(context, factory);

        // Удаляем рамку, если она отключена
        if (!settings.isEnabled()) {
            sectPr.setPgBorders(null);
            return;
        }

        PgBorders pgBorders = factory.createSectPrPgBorders();

        // Настраиваем отображение рамки
        pgBorders.setDisplay(mapDisplay(settings.getDisplay()));

        // Настраиваем каждую сторону
        if (settings.isTop()) {
            pgBorders.setTop(createBorder(settings, factory));
        }

        if (settings.isBottom()) {
            pgBorders.setBottom(createBorder(settings, factory));
        }

        if (settings.isLeft()) {
            pgBorders.setLeft(createBorder(settings, factory));
        }

        if (settings.isRight()) {
            pgBorders.setRight(createBorder(settings, factory));
        }

        // Если ни одна сторона не включена, рамку не добавляем
        if (!settings.isTop()
                && !settings.isBottom()
                && !settings.isLeft()
                && !settings.isRight()) {
            sectPr.setPgBorders(null);
            return;
        }

        sectPr.setPgBorders(pgBorders);
    }

    private CTBorder createBorder(
            BorderSettings settings,
            ObjectFactory factory) {

        CTBorder border = factory.createCTBorder();

        border.setVal(mapStyle(settings.getStyle()));
        border.setSz(BigInteger.valueOf(settings.getSize()));
        border.setColor(normalizeColor(settings.getColor()));
        border.setSpace(BigInteger.valueOf(settings.getSpace()));

        return border;
    }

    private STBorder mapStyle(BorderStyle style) {

        Objects.requireNonNull(style, "BorderStyle must not be null");

        switch (style) {
            case SINGLE:
                return STBorder.SINGLE;

            case DOUBLE:
                return STBorder.DOUBLE;

            case DASHED:
                return STBorder.DASHED;

            case DOTTED:
                return STBorder.DOTTED;

            case NONE:
                return STBorder.NONE;

            default:
                throw new IllegalArgumentException(
                        "Unsupported border style: " + style);
        }
    }

    private STPageBorderDisplay mapDisplay(BorderDisplay display) {

        Objects.requireNonNull(display, "BorderDisplay must not be null");

        switch (display) {
            case ALL_PAGES:
                return STPageBorderDisplay.ALL_PAGES;

            case FIRST_PAGE:
                return STPageBorderDisplay.FIRST_PAGE;

            case NOT_FIRST_PAGE:
                return STPageBorderDisplay.NOT_FIRST_PAGE;

            default:
                throw new IllegalArgumentException(
                        "Unsupported border display: " + display);
        }
    }

    private String normalizeColor(String color) {

        Objects.requireNonNull(color, "Border color must not be null");

        String normalized = color.trim();

        if (normalized.startsWith("#")) {
            normalized = normalized.substring(1);
        }

        if (!normalized.matches("[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException(
                    "Invalid border color: " + color
                    + ". Expected HEX format, e.g. FFFFFF");
        }

        return normalized.toUpperCase();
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
