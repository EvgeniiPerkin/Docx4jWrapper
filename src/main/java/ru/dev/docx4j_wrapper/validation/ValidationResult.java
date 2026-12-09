package ru.dev.docx4j_wrapper.validation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.enums.ValidationMode;

/**
 * Результат валидации макета.
 *
 * <p>Несёт итоговый флаг {@code valid} и неизменяемые списки ошибок
 * ({@code errors}) и предупреждений ({@code warnings}). Ошибки и
 * предупреждения всегда сохраняются в результате независимо от режима;
 * режим влияет только на итоговый {@code valid}:</p>
 * <ul>
 *   <li>{@link ValidationMode#STRICT} — {@code valid} истинно, только если
 *       нет ни ошибок, ни предупреждений;</li>
 *   <li>{@link ValidationMode#LENIENT} — {@code valid} истинно, если нет
 *       ошибок (предупреждения на {@code valid} не влияют).</li>
 * </ul>
 *
 * <p>Значение {@code valid} вычисляется в конструкторе на основании режима,
 * ошибок и предупреждений и не может быть передано явно.</p>
 *
 * <p>Класс неизменяемый: списки копируются и возвращаются как
 * {@code unmodifiableList}.</p>
 */
public final class ValidationResult {

    private final boolean valid;
    private final List<String> errors;
    private final List<String> warnings;

    /**
     * Создаёт результат валидации и вычисляет {@code valid} по режиму.
     *
     * @param mode     режим валидации; {@code null} не допускается
     *                 ({@link NullPointerException})
     * @param errors   список ошибок; {@code null} трактуется как пустой
     *                 список; элементы списка не могут быть {@code null}
     *                 ({@link IllegalArgumentException})
     * @param warnings список предупреждений; {@code null} трактуется как
     *                 пустой список; элементы списка не могут быть
     *                 {@code null} ({@link IllegalArgumentException})
     */
    public ValidationResult(
            ValidationMode mode,
            List<String> errors,
            List<String> warnings) {

        ValidationMode resolvedMode = Objects.requireNonNull(
                mode, "ValidationMode must not be null");

        this.errors = copyUnmodifiable(errors, "errors");
        this.warnings = copyUnmodifiable(warnings, "warnings");

        boolean hasErrors = !this.errors.isEmpty();
        boolean hasWarnings = !this.warnings.isEmpty();

        this.valid = resolvedMode == ValidationMode.LENIENT
                ? !hasErrors
                : !hasErrors && !hasWarnings;
    }

    /**
     * @return {@code true}, если макет валиден в соответствии с режимом
     *         (см. описание класса)
     */
    public boolean isValid() {
        return valid;
    }

    /**
     * @return неизменяемый список ошибок; пустой, если ошибок нет
     */
    public List<String> getErrors() {
        return errors;
    }

    /**
     * @return неизменяемый список предупреждений; пустой, если их нет
     */
    public List<String> getWarnings() {
        return warnings;
    }

    private static List<String> copyUnmodifiable(List<String> source, String name) {
        List<String> safeSource = (source == null) ? Collections.emptyList() : source;
        for (String item : safeSource) {
            if (item == null) {
                throw new IllegalArgumentException(
                        name + " must not contain null elements");
            }
        }
        return Collections.unmodifiableList(new ArrayList<>(safeSource));
    }
}
