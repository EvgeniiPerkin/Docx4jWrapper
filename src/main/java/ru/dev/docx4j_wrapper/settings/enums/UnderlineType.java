package ru.dev.docx4j_wrapper.settings.enums;

/**
 * Тип подчёркивания текста ({@code w:u/@w:val}).
 *
 * <p>Отличается от {@code Boolean underline} в {@code TextStyle}:
 * {@code underlineType} задаёт конкретный вид линии и имеет приоритет
 * над {@code underline}. Соответствие значениям OOXML:</p>
 *
 * <ul>
 *   <li>{@link #NONE} — {@code none} (подчёркивание снято);</li>
 *   <li>{@link #SINGLE} — {@code single} (одинарная линия);</li>
 *   <li>{@link #DOUBLE} — {@code double} (двойная линия);</li>
 *   <li>{@link #DOTTED} — {@code dotted} (точечная линия);</li>
 *   <li>{@link #DASH} — {@code dash} (линия из тире);</li>
 *   <li>{@link #WAVE} — {@code wave} (волнистая линия);</li>
 *   <li>{@link #WORDS} — {@code words} (подчёркивание только слов,
 *       пробелы не подчёркиваются).</li>
 * </ul>
 */
public enum UnderlineType {

    /** Подчёркивание снято ({@code w:u val="none"}). */
    NONE,

    /** Одинарная линия ({@code w:u val="single"}). */
    SINGLE,

    /** Двойная линия ({@code w:u val="double"}). */
    DOUBLE,

    /** Точечная линия ({@code w:u val="dotted"}). */
    DOTTED,

    /** Линия из тире ({@code w:u val="dash"}). */
    DASH,

    /** Волнистая линия ({@code w:u val="wave"}). */
    WAVE,

    /** Подчёркивание только слов ({@code w:u val="words"}). */
    WORDS
}