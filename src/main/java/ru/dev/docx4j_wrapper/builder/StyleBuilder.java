package ru.dev.docx4j_wrapper.builder;

import java.math.BigInteger;

import org.docx4j.jaxb.Context;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.Color;
import org.docx4j.wml.HpsMeasure;
import org.docx4j.wml.RFonts;
import org.docx4j.wml.RPr;
import org.docx4j.wml.U;
import org.docx4j.wml.UnderlineEnumeration;

public class StyleBuilder {
    private final ObjectFactory factory;
    private final RPr rPr;

    private double fontSize = 10.5;
    private String fontName = "Times New Roman";
    private boolean bold;
    private boolean italic;
    private boolean underline;
    private String color = "000000";

    public StyleBuilder() {
        this.factory = Context.getWmlObjectFactory();
        this.rPr = factory.createRPr();
    }

    public StyleBuilder fontSize(double fontSize) {
        this.fontSize = fontSize;
        return this;
    }

    public StyleBuilder fontName(String fontName) {
        this.fontName = fontName;
        return this;
    }

    public StyleBuilder bold() {
        this.bold = true;
        return this;
    }

    public StyleBuilder italic() {
        this.italic = true;
        return this;
    }

    public StyleBuilder underline() {
        this.underline = true;
        return this;
    }

    public StyleBuilder color(String color) {
        this.color = color;
        return this;
    }

    public RPr build() {
        HpsMeasure size = factory.createHpsMeasure();
        size.setVal(BigInteger.valueOf(
            Math.round(fontSize * 2)
        ));

        rPr.setSz(size);
        rPr.setSzCs(size);

        RFonts fonts = factory.createRFonts();
        fonts.setAscii(fontName);
        fonts.setHAnsi(fontName);
        fonts.setCs(fontName);

        rPr.setRFonts(fonts);

        if (bold) {
            rPr.setB(new BooleanDefaultTrue());
        }

        if (italic) {
            rPr.setI(new BooleanDefaultTrue());
        }

        if (underline) {
            U underline = factory.createU();
            underline.setVal(UnderlineEnumeration.SINGLE);
            rPr.setU(underline);
        }

        Color colorElement = factory.createColor();
        colorElement.setVal(color);
        rPr.setColor(colorElement);

        return rPr;
    }
}
