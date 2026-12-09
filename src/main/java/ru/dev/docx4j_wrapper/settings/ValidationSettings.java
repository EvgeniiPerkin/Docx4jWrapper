package ru.dev.docx4j_wrapper.settings;

import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.enums.ValidationMode;

/**
 * Настройки валидации макета.
 *
 * <p>Определяют режим валидации и набор проверяемых аспектов. Настройки
 * передаются явно в {@code LayoutValidator.validate(sections, settings)};
 * к {@code DocumentBuilder} и {@code DocumentContext} не прикрепляются —
 * валидация остаётся самостоятельным этапом.</p>
 *
 * <p>Значения по умолчанию: {@code mode = STRICT}, все четыре флага
 * {@code true}. Флаги независимы: каждый включает или отключает свою
 * группу проверок.</p>
 *
 * <p>Семантика флагов:</p>
 * <ul>
 *   <li>{@code validatePageSize} — проверка размера страницы
 *       (размеры, ориентация, соответствие стандартному формату);</li>
 *   <li>{@code validateMargins} — проверка полей страницы (неотрицательность,
 *       уместность в пределах размера страницы);</li>
 *   <li>{@code validateSections} — проверка качества модели секций
 *       (наличие {@code PageSettings}); уникальность id и порядок
 *       {@code DocumentBuilder} уже гарантируют и повторно не проверяются;</li>
 *   <li>{@code validateBorders} — <b>заглушка</b>: фактическая проверка
 *       границ отложена до появления модельного представления табличного
 *       контента. Включённый флаг проверок не выполняет.</li>
 * </ul>
 */
public class ValidationSettings {

    private final ValidationMode mode;
    private final boolean validatePageSize;
    private final boolean validateMargins;
    private final boolean validateSections;
    private final boolean validateBorders;

    /**
     * Создаёт настройки валидации со всеми параметрами явно.
     *
     * @param mode             режим валидации; {@code null} не допускается
     *                         ({@link NullPointerException})
     * @param validatePageSize проверять ли размер страницы
     * @param validateMargins  проверять ли поля страницы
     * @param validateSections проверять ли качество модели секций
     * @param validateBorders  флаг-заглушка; проверок не выполняет
     */
    public ValidationSettings(
            ValidationMode mode,
            boolean validatePageSize,
            boolean validateMargins,
            boolean validateSections,
            boolean validateBorders) {

        this.mode = Objects.requireNonNull(mode, "ValidationMode must not be null");
        this.validatePageSize = validatePageSize;
        this.validateMargins = validateMargins;
        this.validateSections = validateSections;
        this.validateBorders = validateBorders;
    }

    /**
     * Создаёт настройки валидации с указанным режимом и всеми флагами
     * включёнными ({@code true}).
     *
     * @param mode режим валидации; {@code null} не допускается
     *             ({@link NullPointerException})
     */
    public ValidationSettings(ValidationMode mode) {
        this(mode, true, true, true, true);
    }

    /**
     * @return режим валидации; не {@code null}
     */
    public ValidationMode getMode() {
        return mode;
    }

    /**
     * @return {@code true}, если включена проверка размера страницы
     */
    public boolean isValidatePageSize() {
        return validatePageSize;
    }

    /**
     * @return {@code true}, если включена проверка полей страницы
     */
    public boolean isValidateMargins() {
        return validateMargins;
    }

    /**
     * @return {@code true}, если включена проверка качества модели секций
     */
    public boolean isValidateSections() {
        return validateSections;
    }

    /**
     * @return {@code true}, если включён флаг проверки границ
     *         (заглушка — проверок не выполняет)
     */
    public boolean isValidateBorders() {
        return validateBorders;
    }
}
