package ru.dev.docx4j_wrapper.settings.enums;

/**
 * Выравнивание номера (маркера) уровня списка.
 *
 * <p>Соответствует {@code w:lvlJc} в OOXML. Каждое значение хранит
 * каноническое строковое представление из словаря OOXML (ST_Jc).
 * Преобразование в тип docx4j выполняется на уровне адаптера
 * (adapter/docx4j).</p>
 */
public enum LevelJustification {

    /** По левому краю (по умолчанию). */
    LEFT("left"),
    /** По центру. */
    CENTER("center"),
    /** По правому краю. */
    RIGHT("right");

    /**
     * Каноническое строковое значение из словаря OOXML (ST_Jc).
     */
    private final String value;

    LevelJustification(String value) {
        this.value = value;
    }

    /**
     * Возвращает каноническое строковое значение из словаря OOXML.
     *
     * @return строковое значение, например {@code "left"}; не {@code null}
     */
    public String getValue() {
        return this.value;
    }
}
