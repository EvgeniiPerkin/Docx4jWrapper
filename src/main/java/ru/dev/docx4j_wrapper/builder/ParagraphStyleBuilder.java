package ru.dev.docx4j_wrapper.builder;

import java.math.BigInteger;

import ru.dev.docx4j_wrapper.settings.ParagraphStyle;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;

/**
 * Билдер неизменяемого описания именованного абзацного стиля
 * {@link ParagraphStyle}.
 *
 * <p>Пример:
 * <pre>{@code
 * ParagraphStyle heading = ParagraphStyleBuilder.create()
 *         .id("Heading1")
 *         .name("Заголовок 1")
 *         .basedOn("Normal")
 *         .alignment(ParagraphAlignment.CENTER)
 *         .indentation(null, null, BigInteger.valueOf(1440))
 *         .spacing(BigInteger.valueOf(240), BigInteger.valueOf(120))
 *         .keepNext(true)
 *         .build();
 * }</pre>
 */
public final class ParagraphStyleBuilder {

    private String id;
    private String name;
    private String basedOn;
    private ParagraphAlignment alignment;
    private BigInteger leftIndent;
    private BigInteger rightIndent;
    private BigInteger firstLineIndent;
    private BigInteger spacingBefore;
    private BigInteger spacingAfter;
    private Boolean keepNext;
    private TextStyle textStyle;

    private ParagraphStyleBuilder() {
    }

    /**
     * Создаёт билдер описания абзацного стиля.
     */
    public static ParagraphStyleBuilder create() {
        return new ParagraphStyleBuilder();
    }

    /**
     * Задаёт уникальный идентификатор стиля ({@code w:styleId}).
     */
    public ParagraphStyleBuilder id(String id) {
        this.id = id;
        return this;
    }

    /**
     * Задаёт отображаемое имя стиля ({@code w:name}).
     */
    public ParagraphStyleBuilder name(String name) {
        this.name = name;
        return this;
    }

    /**
     * Задаёт идентификатор базового стиля ({@code w:basedOn}).
     * Отсутствие вызова означает отсутствие базового стиля.
     */
    public ParagraphStyleBuilder basedOn(String basedOn) {
        this.basedOn = basedOn;
        return this;
    }

    /**
     * Задаёт выравнивание абзаца.
     */
    public ParagraphStyleBuilder alignment(ParagraphAlignment alignment) {
        this.alignment = alignment;
        return this;
    }

    /**
     * Задаёт отступы абзаца в twips (1/20 пункта).
     */
    public ParagraphStyleBuilder indentation(
            BigInteger left,
            BigInteger right,
            BigInteger firstLine) {

        this.leftIndent = left;
        this.rightIndent = right;
        this.firstLineIndent = firstLine;
        return this;
    }

    /**
     * Задаёт интервалы перед и после абзаца в twips.
     */
    public ParagraphStyleBuilder spacing(
            BigInteger before,
            BigInteger after) {

        this.spacingBefore = before;
        this.spacingAfter = after;
        return this;
    }

    /**
     * Задаёт свойство «не разрывать после абзаца».
     */
    public ParagraphStyleBuilder keepNext(boolean keepNext) {
        this.keepNext = keepNext;
        return this;
    }

    /**
     * Задаёт символьное форматирование стиля.
     */
    public ParagraphStyleBuilder textStyle(TextStyle textStyle) {
        this.textStyle = textStyle;
        return this;
    }

    /**
     * Создаёт описание стиля.
     *
     * @throws IllegalStateException если {@code id} или {@code name} не задан
     */
    public ParagraphStyle build() {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalStateException("Style id must be set before build()");
        }

        if (name == null || name.trim().isEmpty()) {
            throw new IllegalStateException("Style name must be set before build()");
        }

        return new ParagraphStyle(
                id,
                name,
                basedOn,
                alignment,
                leftIndent,
                rightIndent,
                firstLineIndent,
                spacingBefore,
                spacingAfter,
                keepNext,
                textStyle);
    }
}