package ru.dev.docx4j_wrapper.settings.enums;

/**
 * Часто используемые специальные символы текстового процессора Word.
 *
 * <p>Каждому значению соответствует один Unicode code point. Символы
 * добавляются в поток абзаца как обычный текст (методы
 * {@code ParagraphBuilder.addSpecialCharacter(...)} и
 * {@code ParagraphBuilder.addUnicode(int)}).</p>
 *
 * <p><b>Замечание.</b> Управляющие символы Word (табуляция, разрыв
 * строки, разрыв страницы) здесь намеренно отсутствуют: они должны
 * представляться специальными элементами OOXML ({@code w:tab},
 * {@code w:br}, {@code w:lastRenderedPageBreak}), а не текстом.</p>
 */
public enum SpecialCharacter {

    /** Неразрывный пробел (U+00A0). */
    NON_BREAKING_SPACE(0x00A0),

    /** Неразрывный дефис (U+2011). */
    NON_BREAKING_HYPHEN(0x2011),

    /** Длинное тире (U+2014). */
    EM_DASH(0x2014),

    /** Короткое тире (U+2013). */
    EN_DASH(0x2013),

    /** Широкий пробел, равный ширине «M» (U+2003). */
    EM_SPACE(0x2003),

    /** Полукегельная шпация, ширина «N» (U+2002). */
    EN_SPACE(0x2002),

    /** Тонкий пробел (U+2009). */
    THIN_SPACE(0x2009),

    /** Пробел нулевой ширины (U+200B). */
    ZERO_WIDTH_SPACE(0x200B),

    /** Запрет лигатуры, soft hyphen-аналог (U+200C). */
    ZERO_WIDTH_NON_JOINER(0x200C),

    /** Принудительное соединение символов (U+200D). */
    ZERO_WIDTH_JOINER(0x200D),

    /**
     * Разделитель строк (U+2028).
     *
     * <p>Текстовый represent-символ, а не структурный разрыв строки
     * ({@code w:br}); поведение при открытии в Word зависит от версии
     * редактора.</p>
     */
    LINE_SEPARATOR(0x2028),

    /**
     * Разделитель абзацев (U+2029).
     *
     * <p>Текстовый represent-символ, а не структурный разрыв абзаца;
     * поведение при открытии в Word зависит от версии редактора.</p>
     */
    PARAGRAPH_SEPARATOR(0x2029);

    private final int codePoint;

    SpecialCharacter(int codePoint) {
        this.codePoint = codePoint;
    }

    /**
     * Возвращает Unicode code point символа.
     *
     * <p>Для создания строки используйте
     * {@link Character#toChars(int)} — приведение к {@code char}
     * корректно только для символов BMP.</p>
     */
    public int getCodePoint() {
        return codePoint;
    }
}