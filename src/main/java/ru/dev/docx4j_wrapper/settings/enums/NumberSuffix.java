package ru.dev.docx4j_wrapper.settings.enums;

/**
 * Символ-разделитель после номера уровня списка.
 *
 * <p>Определяет, что выводится между номером и текстом пункта.
 * Каждое значение хранит каноническое строковое представление из
 * словаря OOXML (ST_NumberSuffix). Преобразование в тип docx4j
 * выполняется на уровне адаптера (adapter/docx4j).</p>
 */
public enum NumberSuffix {

    /** Табуляция (по умолчанию в Word). */
    TAB("tab"),
    /** Один пробел. */
    SPACE("space"),
    /** Разделитель отсутствует — текст следует сразу за номером. */
    NOTHING("nothing");

    /**
     * Каноническое строковое значение из словаря OOXML (ST_NumberSuffix).
     */
    private final String value;

    NumberSuffix(String value) {
        this.value = value;
    }

    /**
     * Возвращает каноническое строковое значение из словаря OOXML.
     *
     * @return строковое значение, например {@code "tab"}; не {@code null}
     */
    public String getValue() {
        return this.value;
    }
}
