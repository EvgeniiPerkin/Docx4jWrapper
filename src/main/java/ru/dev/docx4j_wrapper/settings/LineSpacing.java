package ru.dev.docx4j_wrapper.settings;

import java.math.BigInteger;
import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.enums.LineSpacingRule;

/**
 * Межстрочный интервал абзаца ({@code w:spacing@w:line}, {@code w:lineRule}).
 *
 * <p>Правило и значение задаются вместе:</p>
 * <ul>
 *   <li>{@link LineSpacingRule#AUTO} — кратность стандартного интервала:
 *       значение в {@code w:line} равно {@code round(factor * 240)},
 *       т.е. 1.0 → 240, 1.5 → 360, 2.0 → 480;</li>
 *   <li>{@link LineSpacingRule#EXACT} — точная высота строки, twips (1/20 пункта);</li>
 *   <li>{@link LineSpacingRule#AT_LEAST} — минимальная высота строки, twips.</li>
 * </ul>
 *
 * <p>Создаётся через фабрики {@link #multiple(double)}, {@link #exact(BigInteger)}
 * и {@link #atLeast(BigInteger)}. {@code null} самого {@code LineSpacing}
 * в настройках означает «интервал не задан»; внутри объекта {@code null}
 * не допускается.</p>
 */
public final class LineSpacing {

    /** Стандартный межстрочный интервал в единицах {@code w:line}. */
    public static final BigInteger SINGLE_LINE = BigInteger.valueOf(240);

    private final BigInteger value;
    private final LineSpacingRule rule;

    private LineSpacing(BigInteger value, LineSpacingRule rule) {
        this.value = value;
        this.rule = rule;
    }

    /**
     * Кратность стандартного межстрочного интервала (правило AUTO).
     *
     * <p>Значение {@code w:line} вычисляется как
     * {@code Math.round(factor * 240)}: 1.0 → 240, 1.15 → 276,
     * 1.5 → 360, 2.0 → 480.</p>
     *
     * @param factor положительное конечное число
     * @throws IllegalArgumentException если {@code factor} не конечен или не больше нуля
     */
    public static LineSpacing multiple(double factor) {
        if (Double.isNaN(factor) || Double.isInfinite(factor) || factor <= 0.0) {
            throw new IllegalArgumentException(
                    "Line spacing factor must be finite and greater than zero: " + factor);
        }

        BigInteger line = BigInteger.valueOf(Math.round(factor * 240.0));
        if (line.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Line spacing factor is too small: " + factor);
        }

        return new LineSpacing(line, LineSpacingRule.AUTO);
    }

    /**
     * Точная высота строки (правило EXACT), в twips (1/20 пункта).
     *
     * @param twips положительное значение
     * @throws IllegalArgumentException если {@code twips} не больше нуля
     */
    public static LineSpacing exact(BigInteger twips) {
        return fixed(twips, LineSpacingRule.EXACT);
    }

    /**
     * Минимальная высота строки (правило AT_LEAST), в twips (1/20 пункта).
     *
     * @param twips положительное значение
     * @throws IllegalArgumentException если {@code twips} не больше нуля
     */
    public static LineSpacing atLeast(BigInteger twips) {
        return fixed(twips, LineSpacingRule.AT_LEAST);
    }

    private static LineSpacing fixed(BigInteger twips, LineSpacingRule rule) {
        Objects.requireNonNull(twips, "Twips must not be null");
        Objects.requireNonNull(rule, "Rule must not be null");

        if (twips.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Line spacing must be greater than zero: " + twips);
        }

        return new LineSpacing(twips, rule);
    }

    public BigInteger getValue() {
        return value;
    }

    public LineSpacingRule getRule() {
        return rule;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof LineSpacing other)) {
            return false;
        }
        return value.equals(other.value) && rule == other.rule;
    }

    @Override
    public int hashCode() {
        return Objects.hash(value, rule);
    }

    @Override
    public String toString() {
        return "LineSpacing{rule=" + rule + ", value=" + value + "}";
    }
}