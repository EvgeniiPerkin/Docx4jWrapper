package ru.dev.docx4j_wrapper.settings.enums;

/**
 * Режим валидации макета.
 *
 * <p>Определяет, как на итоговый {@code valid} в {@code ValidationResult}
 * влияют ошибки и предупреждения. Ошибки и предупреждения всегда
 * сохраняются в результате независимо от режима; режим влияет только на
 * {@code valid}:</p>
 * <ul>
 *   <li>{@link #STRICT} — {@code valid} истинно, только если нет ни
 *       ошибок, ни предупреждений;</li>
 *   <li>{@link #LENIENT} — {@code valid} истинно, если нет ошибок
 *       (предупреждения на {@code valid} не влияют).</li>
 * </ul>
 */
public enum ValidationMode {
    STRICT,
    LENIENT
}
