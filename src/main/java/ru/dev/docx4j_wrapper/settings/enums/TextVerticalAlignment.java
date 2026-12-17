package ru.dev.docx4j_wrapper.settings.enums;

/**
 * Вертикальное выравнивание текста в run'е ({@code w:vertAlign}).
 *
 * <p>Отличается от {@link VerticalAlignment}, который относится к
 * выравниванию содержимого <em>ячейки таблицы</em>. Применяется к
 * символному форматированию текста.</p>
 *
 * <p>Соответствие значениям OOXML:</p>
 *
 * <ul>
 *   <li>{@link #BASELINE} — {@code baseline} (обычная строка);</li>
 *   <li>{@link #SUPERSCRIPT} — {@code superscript} (верхний индекс);</li>
 *   <li>{@link #SUBSCRIPT} — {@code subscript} (нижний индекс).</li>
 * </ul>
 */
public enum TextVerticalAlignment {

    /** Обычная строка ({@code w:vertAlign val="baseline"}). */
    BASELINE,

    /** Верхний индекс ({@code w:vertAlign val="superscript"}). */
    SUPERSCRIPT,

    /** Нижний индекс ({@code w:vertAlign val="subscript"}). */
    SUBSCRIPT
}