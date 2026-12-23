package ru.dev.docx4j_wrapper.settings;

import java.math.BigInteger;
import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.enums.TabAlignment;

/**
 * Табулятор абзаца ({@code w:tabs/w:tab}).
 *
 * <p>Позиция задаётся в twips (1/20 пункта) — расстояние от левого
 * края текстовой области абзаца. {@link TabAlignment} определяет
 * выравнивание текста относительно позиции: LEFT — по левому краю,
 * RIGHT — текст заканчивается на позиции табулятора.</p>
 *
 * <p>Неизменяемый класс: позиция обязана быть положительной,
 * выравнивание — заданным. Список табуляторов абзаца хранится
 * в {@code ParagraphSettings}: {@code null} или пустой список
 * означает «табуляторы не заданы».</p>
 */
public final class TabStop {

    private final BigInteger position;
    private final TabAlignment alignment;

    /**
     * @param position позиция табулятора в twips (1/20 пункта);
     *                 должна быть больше нуля
     * @param alignment выравнивание текста относительно позиции
     * @throws IllegalArgumentException если позиция не задана или не больше нуля
     */
    public TabStop(BigInteger position, TabAlignment alignment) {
        Objects.requireNonNull(position, "Position must not be null");
        Objects.requireNonNull(alignment, "Alignment must not be null");

        if (position.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Tab stop position must be greater than zero: " + position);
        }

        this.position = position;
        this.alignment = alignment;
    }

    /**
     * @return позиция табулятора в twips (1/20 пункта)
     */
    public BigInteger getPosition() {
        return position;
    }

    /**
     * @return выравнивание текста относительно позиции табулятора
     */
    public TabAlignment getAlignment() {
        return alignment;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TabStop other)) {
            return false;
        }
        return position.equals(other.position) && alignment == other.alignment;
    }

    @Override
    public int hashCode() {
        return Objects.hash(position, alignment);
    }

    @Override
    public String toString() {
        return "TabStop{position=" + position + ", alignment=" + alignment + "}";
    }
}