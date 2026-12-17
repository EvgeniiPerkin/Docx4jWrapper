package ru.dev.docx4j_wrapper.template;

import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.TextStyle;

/**
 * Форматированное значение замены плейсхолдера: текст и необязательный
 * символьный стиль.
 *
 * <p>Неизменяемый. {@code null}-{@code style} означает отсутствие
 * дополнительного форматирования. Пустая строка в {@code value}
 * допустима (плейсхолдер заменяется на пустоту), {@code null} — нет.</p>
 */
public final class FormattedValue {

    private final String value;
    private final TextStyle style;

    /**
     * Создаёт значение без форматирования.
     *
     * @throws NullPointerException если {@code value} — {@code null}
     */
    public FormattedValue(String value) {
        this(value, null);
    }

    /**
     * Создаёт значение с индивидуальным форматированием.
     *
     * @param value текст подстановки; пустая строка допустима
     * @param style символьный стиль; {@code null} — без форматирования
     * @throws NullPointerException если {@code value} — {@code null}
     */
    public FormattedValue(String value, TextStyle style) {
        this.value = Objects.requireNonNull(value, "Value must not be null");
        this.style = style;
    }

    public String getValue() {
        return value;
    }

    /**
     * @return символьный стиль значения; {@code null} — без форматирования
     */
    public TextStyle getStyle() {
        return style;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FormattedValue other)) {
            return false;
        }
        return value.equals(other.value)
                && Objects.equals(style, other.style);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value, style);
    }

    @Override
    public String toString() {
        return "FormattedValue[" + value + "]";
    }
}