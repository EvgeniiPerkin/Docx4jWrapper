package ru.dev.docx4j_wrapper.builder;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jUnitConverter;
import ru.dev.docx4j_wrapper.settings.NumberingDefinition;
import ru.dev.docx4j_wrapper.settings.NumberingLevel;
import ru.dev.docx4j_wrapper.settings.enums.LevelJustification;
import ru.dev.docx4j_wrapper.settings.enums.NumberSuffix;
import ru.dev.docx4j_wrapper.settings.enums.NumberingFormat;

/**
 * Fluent-билдер определения многоуровневой нумерации.
 *
 * <p>Пример:</p>
 * <pre>{@code
 * NumberingDefinition def = NumberingBuilder.create()
 *     .level(0)
 *         .numFormat(NumberingFormat.DECIMAL)
 *         .levelText("%1.")
 *         .start(1)
 *         .numberPosition(BigInteger.valueOf(720))
 *         .textIndent(BigInteger.valueOf(1080))
 *         .suffix(NumberSuffix.TAB)
 *         .justification(LevelJustification.LEFT)
 *     .level(1)
 *         .numFormat(NumberingFormat.DECIMAL)
 *         .levelText("%1.%2.")
 *         .numberPosition(BigInteger.valueOf(1440))
 *         .textIndent(BigInteger.valueOf(1800))
 *         .suffix(NumberSuffix.TAB)
 *     .build();
 * }</pre>
 *
 * <p>Уровни должны быть непрерывными: нельзя задать 0 и 2, не задав 1.
 * Допускается от 1 до 9 уровней. Повторный вызов {@code level(n)}
 * позволяет вернуться к настройке уже выбранного уровня.</p>
 */
public final class NumberingBuilder {

    private static final int MAX_LEVEL = 8;

    private final TreeMap<Integer, LevelState> levels = new TreeMap<>();

    private NumberingBuilder() {
    }

    public static NumberingBuilder create() {
        return new NumberingBuilder();
    }

    /**
     * Выбирает уровень по индексу (0–8) и возвращает API его настройки.
     * Повторный вызов с тем же индексом возвращает к тому же уровню.
     */
    public LevelBuilder level(int index) {
        if (index < 0 || index > MAX_LEVEL) {
            throw new IllegalArgumentException(
                    "Level index must be between 0 and " + MAX_LEVEL);
        }
        return new LevelBuilder(index);
    }

    /**
     * Собирает {@link NumberingDefinition}.
     *
     * @throws IllegalStateException если уровней нет, больше 9 или есть пропуски
     */
    public NumberingDefinition build() {
        if (levels.isEmpty()) {
            throw new IllegalStateException(
                    "At least one level is required");
        }

        int maxIndex = levels.lastKey();
        if (levels.size() != maxIndex + 1) {
            throw new IllegalStateException(
                    "Levels must be contiguous: cannot skip a level "
                            + "(have " + levels.size() + " levels, "
                            + "max index " + maxIndex + ")");
        }

        List<NumberingLevel> result = new ArrayList<>();
        for (int i = 0; i <= maxIndex; i++) {
            LevelState state = levels.get(i);
            validateIndents(i, state);
            result.add(new NumberingLevel(
                    state.numFormat,
                    state.levelText,
                    state.start,
                    state.numberPosition,
                    state.textIndent,
                    state.suffix,
                    state.justification));
        }

        return new NumberingDefinition(result);
    }

    /**
     * API настройки одного уровня.
     */
    public final class LevelBuilder {

        private final LevelState state;

        private LevelBuilder(int index) {
            this.state = levels.computeIfAbsent(index, k -> new LevelState());
        }

        public LevelBuilder numFormat(NumberingFormat format) {
            this.state.numFormat = Objects.requireNonNull(
                    format, "numFormat must not be null");
            return this;
        }

        public LevelBuilder levelText(String text) {
            this.state.levelText = Objects.requireNonNull(
                    text, "levelText must not be null");
            return this;
        }

        public LevelBuilder start(int start) {
            this.state.start = start;
            return this;
        }

        /**
         * Положение номера от левого края, twips (1/20 пункта).
         */
        public LevelBuilder numberPosition(BigInteger value) {
            this.state.numberPosition = Objects.requireNonNull(
                    value, "numberPosition must not be null");
            return this;
        }

        /**
         * Положение начала текста от левого края, twips (1/20 пункта).
         */
        public LevelBuilder textIndent(BigInteger value) {
            this.state.textIndent = Objects.requireNonNull(
                    value, "textIndent must not be null");
            return this;
        }

        /**
         * Положение номера от левого края в сантиметрах.
         *
         * <p>Конвертирует в twips через
         * {@link ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jUnitConverter}.
         * Значение должно быть конечным и неотрицательным. Перекрывает
         * ранее заданное положение номера (в см или twips).</p>
         *
         * @throws IllegalArgumentException если значение не конечное или
         *         отрицательное
         */
        public LevelBuilder numberPositionCm(double cm) {
            this.state.numberPosition = toTwips(cm, "numberPositionCm");
            return this;
        }

        /**
         * Положение начала текста от левого края в сантиметрах.
         *
         * <p>Конвертирует в twips через
         * {@link ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jUnitConverter}.
         * Значение должно быть конечным и неотрицательным. Перекрывает
         * ранее заданный отступ текста (в см или twips).</p>
         *
         * @throws IllegalArgumentException если значение не конечное или
         *         отрицательное
         */
        public LevelBuilder textIndentCm(double cm) {
            this.state.textIndent = toTwips(cm, "textIndentCm");
            return this;
        }

        /**
         * Задаёт положение номера и отступ текста в сантиметрах одним вызовом.
         *
         * <p>Оба значения должны быть конечными и неотрицательными.
         * Проверка {@code textIndent >= numberPosition} выполняется в
         * {@code build()}.</p>
         *
         * @throws IllegalArgumentException если любое значение не конечное
         *         или отрицательное
         */
        public LevelBuilder listIndentation(double numberPositionCm,
                double textIndentCm) {
            BigInteger number =
                    toTwips(numberPositionCm, "numberPositionCm");
            BigInteger text =
                    toTwips(textIndentCm, "textIndentCm");
            this.state.numberPosition = number;
            this.state.textIndent = text;
            return this;
        }

        private static BigInteger toTwips(double cm, String paramName) {
            if (Double.isNaN(cm) || Double.isInfinite(cm) || cm < 0) {
                throw new IllegalArgumentException(
                        paramName + " must be finite and non-negative, "
                                + "but was: " + cm);
            }
            return BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(cm));
        }

        public LevelBuilder suffix(NumberSuffix suffix) {
            this.state.suffix = Objects.requireNonNull(
                    suffix, "suffix must not be null");
            return this;
        }

        public LevelBuilder justification(LevelJustification justification) {
            this.state.justification = Objects.requireNonNull(
                    justification, "justification must not be null");
            return this;
        }

        /**
         * Переключается на другой уровень (0–8).
         */
        public LevelBuilder level(int index) {
            return NumberingBuilder.this.level(index);
        }

        /**
         * Собирает {@link NumberingDefinition}.
         */
        public NumberingDefinition build() {
            return NumberingBuilder.this.build();
        }
    }

    /**
     * Проверяет, что {@code textIndent >= numberPosition}, если оба заданы.
     * Частичная спецификация (только одно значение) допустима.
     */
    private void validateIndents(int levelIndex, LevelState state) {
        if (state.textIndent != null && state.numberPosition != null
                && state.textIndent.compareTo(state.numberPosition) < 0) {
            throw new IllegalStateException(
                    "Level " + levelIndex + ": textIndent ("
                            + state.textIndent
                            + ") must be >= numberPosition ("
                            + state.numberPosition + ")");
        }
    }

    /**
     * Мутабельное состояние уровня между вызовами {@code level(n)}.
     */
    private static final class LevelState {
        NumberingFormat numFormat;
        String levelText;
        Integer start;
        BigInteger numberPosition;
        BigInteger textIndent;
        NumberSuffix suffix;
        LevelJustification justification;
    }
}
