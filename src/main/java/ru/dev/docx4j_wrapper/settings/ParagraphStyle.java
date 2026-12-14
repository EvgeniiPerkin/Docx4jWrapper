package ru.dev.docx4j_wrapper.settings;

import java.math.BigInteger;

import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;
import ru.dev.docx4j_wrapper.settings.enums.StyleType;

/**
 * Неизменяемое описание именованного абзацного стиля ({@code w:pStyle}).
 *
 * <p>Стиль регистрируется один раз на уровне документа
 * ({@code DocumentBuilder.addStyle}) и хранится в {@code styles.xml};
 * абзацы ссылаются на него по {@code id}.
 *
 * <p>Все свойства nullable: {@code null} — свойство не задано и
 * наследуется по цепочке {@code basedOn} либо из значения по умолчанию
 * (в этом случае не попадает в {@code w:pPr} / {@code w:rPr} стиля).
 *
 * <p>Семантика наследования: наследование задаётся ссылкой {@code basedOn}
 * (сохраняется в {@code w:basedOn} в {@code styles.xml}); свойства родителя
 * не копируются.
 */
public final class ParagraphStyle {

    private final String id;
    private final String name;
    private final String basedOn;
    private final ParagraphAlignment alignment;
    private final BigInteger leftIndent;
    private final BigInteger rightIndent;
    private final BigInteger firstLineIndent;
    private final BigInteger spacingBefore;
    private final BigInteger spacingAfter;
    private final Boolean keepNext;
    private final TextStyle textStyle;

    /**
     * Создаёт описание абзацного стиля.
     *
     * @param id              уникальный идентификатор стиля ({@code w:styleId}),
     *                        обязательная непустая строка
     * @param name            отображаемое имя стиля ({@code w:name}),
     *                        обязательная непустая строка
     * @param basedOn         идентификатор базового стиля ({@code w:basedOn});
     *                        {@code null} — без базового стиля
     * @param alignment       выравнивание; {@code null} — не задано
     * @param leftIndent      левый отступ в twips (1/20 пункта); {@code null} — не задан
     * @param rightIndent     правый отступ в twips (1/20 пункта); {@code null} — не задан
     * @param firstLineIndent отступ первой строки в twips (1/20 пункта); {@code null} — не задан
     * @param spacingBefore   интервал перед абзацем в twips; {@code null} — не задан
     * @param spacingAfter    интервал после абзаца в twips; {@code null} — не задан
     * @param keepNext        не разрывать после абзаца; {@code null} — не задано
     * @param textStyle       символьное форматирование ({@code w:rPr} стиля);
     *                        {@code null} — не задано
     * @throws IllegalArgumentException если {@code id} или {@code name} —
     *         {@code null} или пустая строка
     */
    public ParagraphStyle(
            String id,
            String name,
            String basedOn,
            ParagraphAlignment alignment,
            BigInteger leftIndent,
            BigInteger rightIndent,
            BigInteger firstLineIndent,
            BigInteger spacingBefore,
            BigInteger spacingAfter,
            Boolean keepNext,
            TextStyle textStyle) {

        requireNonEmpty(id, "Id must not be null or empty");
        requireNonEmpty(name, "Name must not be null or empty");

        this.id = id;
        this.name = name;
        this.basedOn = basedOn;
        this.alignment = alignment;
        this.leftIndent = leftIndent;
        this.rightIndent = rightIndent;
        this.firstLineIndent = firstLineIndent;
        this.spacingBefore = spacingBefore;
        this.spacingAfter = spacingAfter;
        this.keepNext = keepNext;
        this.textStyle = textStyle;
    }

    private static void requireNonEmpty(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(message);
        }
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getBasedOn() {
        return basedOn;
    }

    public ParagraphAlignment getAlignment() {
        return alignment;
    }

    public BigInteger getLeftIndent() {
        return leftIndent;
    }

    public BigInteger getRightIndent() {
        return rightIndent;
    }

    public BigInteger getFirstLineIndent() {
        return firstLineIndent;
    }

    public BigInteger getSpacingBefore() {
        return spacingBefore;
    }

    public BigInteger getSpacingAfter() {
        return spacingAfter;
    }

    public Boolean getKeepNext() {
        return keepNext;
    }

    public TextStyle getTextStyle() {
        return textStyle;
    }

    /**
     * Возвращает тип стиля.
     *
     * <p>Всегда {@link StyleType#PARAGRAPH}: {@code ParagraphStyle} —
     * абзацный стиль. Метод оставлен для единообразия с будущими
     * {@code TableStyle} и {@code CharacterStyle}.
     */
    public StyleType getStyleType() {
        return StyleType.PARAGRAPH;
    }
}