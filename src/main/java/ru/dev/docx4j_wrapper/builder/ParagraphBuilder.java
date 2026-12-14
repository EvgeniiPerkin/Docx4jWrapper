package ru.dev.docx4j_wrapper.builder;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.NumberingReference;
import ru.dev.docx4j_wrapper.settings.ParagraphSettings;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;

/*
    Пример использования:
    ParagraphContent paragraph = new ParagraphBuilder()
        .alignment(ParagraphAlignment.CENTER)
        .spacing(BigInteger.ZERO, BigInteger.valueOf(200))
        .text("Обычный текст ")
        .text(
            "жирный текст",
            new StyleBuilder()
                .fontSize(14)
                .bold()
                .build()
        )
        .text(
            " курсивный текст",
            new StyleBuilder()
                .italic()
                .color("0000FF")
                .build()
        )
        .build();
*/
public final class ParagraphBuilder {
    
    private final List<TextRun> runs = new ArrayList<>();

    private ParagraphAlignment alignment;
    private BigInteger leftIndent;
    private BigInteger rightIndent;
    private BigInteger firstLineIndent;
    private BigInteger spacingBefore;
    private BigInteger spacingAfter;
    private Boolean keepNext;
    private NumberingReference numbering;
    private String styleId;

    /**
     * Добавляет текст без индивидуального форматирования.
     */
    public ParagraphBuilder text(String text) {
        return text(text, null);
    }

    /**
     * Добавляет текст с индивидуальным форматированием.
     */
    public ParagraphBuilder text(String text, TextStyle style) {
        runs.add(new TextRun(
                Objects.requireNonNull(text, "Text must not be null"),
                style));

        return this;
    }

    public ParagraphBuilder alignment(ParagraphAlignment alignment) {
        this.alignment = Objects.requireNonNull(
                alignment, "Alignment must not be null");
        return this;
    }

    /**
     * Значения задаются в twips (1/20 пункта).
     */
    public ParagraphBuilder indentation(
            BigInteger left,
            BigInteger right,
            BigInteger firstLine) {

        this.leftIndent = left;
        this.rightIndent = right;
        this.firstLineIndent = firstLine;

        return this;
    }

    /**
     * Значения задаются в twips.
     */
    public ParagraphBuilder spacing(
            BigInteger before,
            BigInteger after) {

        this.spacingBefore = before;
        this.spacingAfter = after;

        return this;
    }

    public ParagraphBuilder keepNext(boolean value) {
        this.keepNext = value;
        return this;
    }

    /**
     * Устанавливает ссылку на нумерацию списка.
     *
     * @param numbering ссылка на нумерацию; {@code null} — без нумерации
     * @return этот билдер
     */
    public ParagraphBuilder numbering(NumberingReference numbering) {
        this.numbering = numbering;
        return this;
    }

    /**
     * Устанавливает ссылку на именованный стиль абзаца.
     *
     * @param styleId идентификатор стиля в реестре документа;
     *                {@code null} — стиль не задан
     * @return этот билдер
     */
    public ParagraphBuilder style(String styleId) {
        this.styleId = styleId;
        return this;
    }

    /**
     * Создаёт независимую модель абзаца.
     */
    public ParagraphContent build() {
        ParagraphSettings settings = new ParagraphSettings(
            alignment,
            leftIndent,
            rightIndent,
            firstLineIndent,
            spacingBefore,
            spacingAfter,
            keepNext,
            numbering,
            styleId
        );

        return new ParagraphContent(runs, settings);
    }
}
