package ru.dev.docx4j_wrapper.settings.enums;

/**
 * Тип именованного стиля Word.
 *
 * <p>Определяет, к какому элементу документа применяется стиль.
 * В v1 реализован только {@link #PARAGRAPH}; {@link #TABLE} и
 * {@link #CHARACTER} объявлены для будущего расширения.
 */
public enum StyleType {

    /** Абзацный стиль ({@code w:pStyle}). */
    PARAGRAPH,

    /** Табличный стиль ({@code w:tblStyle}). */
    TABLE,

    /** Символьный стиль ({@code w:rStyle}). */
    CHARACTER
}