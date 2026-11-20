package ru.dev.docx4j_wrapper.builder;

import java.math.BigInteger;

import org.docx4j.jaxb.Context;

import java.util.Objects;

import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.Jc;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.PPrBase;
import org.docx4j.wml.R;
import org.docx4j.wml.RPr;
import org.docx4j.wml.Text;

public final class ParagraphBuilder {
    
    private final ObjectFactory factory;
    private final P paragraph;

    public ParagraphBuilder() {
        this.factory = Context.getWmlObjectFactory();
        this.paragraph = factory.createP();
    }

    /**
     * Добавляет текст в абзац.
     */
    public ParagraphBuilder text(String text) {
        return text(text, null);
    }

    /**
     * Добавляет текст с настройками форматирования.
     */
    public ParagraphBuilder text(String text, RPr runProperties) {
        Objects.requireNonNull(text, "text");

        R run = factory.createR();

        if (runProperties != null) {
            run.setRPr(runProperties);
        }

        Text textElement = factory.createText();
        textElement.setValue(text);

        // Сохраняем пробелы в начале и конце строки.
        textElement.setSpace("preserve");

        run.getContent().add(textElement);
        paragraph.getContent().add(run);

        return this;
    }

    /**
     * Устанавливает выравнивание абзаца.
     */
    public ParagraphBuilder alignment(JcEnumeration alignment) {
        PPr pPr = getOrCreatePPr();

        Jc jc = factory.createJc();
        jc.setVal(alignment);

        pPr.setJc(jc);

        return this;
    }

    /**
     * Устанавливает отступы абзаца.
     * Значения задаются в twips (1/20 пункта).
     */
    public ParagraphBuilder indentation(
            BigInteger left,
            BigInteger right,
            BigInteger firstLine) {

        PPr pPr = getOrCreatePPr();

        PPrBase.Ind ind = factory.createPPrBaseInd();
        ind.setLeft(left);
        ind.setRight(right);
        ind.setFirstLine(firstLine);

        pPr.setInd(ind);

        return this;
    }

    /**
     * Устанавливает интервал до и после абзаца.
     * Значения задаются в twips.
     */
    public ParagraphBuilder spacing(
            BigInteger before,
            BigInteger after) {

        PPr pPr = getOrCreatePPr();

        PPrBase.Spacing spacing = factory.createPPrBaseSpacing();
        spacing.setBefore(before);
        spacing.setAfter(after);

        pPr.setSpacing(spacing);

        return this;
    }

    /**
     * Добавляет пустую строку в конце абзаца.
     */
    public ParagraphBuilder keepNext(boolean value) {
        PPr pPr = getOrCreatePPr();

        BooleanDefaultTrue keepNext =
                factory.createBooleanDefaultTrue();

        keepNext.setVal(value);
        pPr.setKeepNext(keepNext);

        return this;
    }

    /**
     * Возвращает готовый абзац.
     */
    public P build() {
        return paragraph;
    }

    private PPr getOrCreatePPr() {
        if (paragraph.getPPr() == null) {
            paragraph.setPPr(factory.createPPr());
        }

        return paragraph.getPPr();
    }
}
