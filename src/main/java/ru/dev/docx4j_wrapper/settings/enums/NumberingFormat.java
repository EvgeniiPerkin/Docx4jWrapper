package ru.dev.docx4j_wrapper.settings.enums;

/**
 * Формат нумерации уровня списка.
 *
 * <p>Каждое значение хранит каноническое строковое представление из
 * словаря OOXML (ST_NumberFormat). Преобразование в тип docx4j
 * ({@code org.docx4j.wml.NumberFormat}) выполняется на уровне адаптера
 * (adapter/docx4j) через {@code NumberFormat.fromValue(getValue())}.</p>
 */
public enum NumberingFormat {

    /** Арабские цифры: 1, 2, 3. */
    DECIMAL("decimal"),
    /** Арабские цифры с ведущим нулём: 01, 02, 03. */
    DECIMAL_ZERO("decimalZero"),
    /** Римские цифры прописными: I, II, III. */
    UPPER_ROMAN("upperRoman"),
    /** Римские цифры строчными: i, ii, iii. */
    LOWER_ROMAN("lowerRoman"),
    /** Латинские буквы прописными: A, B, C. */
    UPPER_LETTER("upperLetter"),
    /** Латинские буквы строчными: a, b, c. */
    LOWER_LETTER("lowerLetter"),
    /** Маркер-буллит (символ задаётся через {@code lvlText}). */
    BULLET("bullet");

    /**
     * Каноническое строковое значение из словаря OOXML (ST_NumberFormat).
     */
    private final String value;

    NumberingFormat(String value) {
        this.value = value;
    }

    /**
     * Возвращает каноническое строковое значение из словаря OOXML.
     *
     * @return строковое значение, например {@code "decimal"}; не {@code null}
     */
    public String getValue() {
        return this.value;
    }
}
