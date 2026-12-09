package ru.dev.docx4j_wrapper.validation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.MarginSettings;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.SectionSettings;
import ru.dev.docx4j_wrapper.settings.ValidationSettings;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;

/**
 * Stateless-валидатор макета.
 *
 * <p>Работает на модели ({@link SectionSettings} и вложенных настройках) и не
 * зависит от docx4j/WML. Вызывается явно:
 * {@code new LayoutValidator().validate(sections, settings)}.</p>
 *
 * <p>Выполняемые проверки (управляются флагами {@link ValidationSettings}):</p>
 * <ul>
 *   <li>{@code validatePageSize} — положительность размеров, соответствие
 *       стандартному формату (с учётом ориентации), согласованность
 *       ориентации с размерами;</li>
 *   <li>{@code validateMargins} — неотрицательность полей и их уместность в
 *       пределах размера страницы;</li>
 *   <li>{@code validateSections} — наличие {@code PageSettings} у каждой
 *       секции (уникальность id и порядок гарантирует {@code DocumentBuilder});</li>
 *   <li>{@code validateBorders} — заглушка, проверок не выполняет.</li>
 * </ul>
 *
 * <p>Отсутствующие {@code pageSize} или {@code margins} приводят к пропуску
 * соответствующих проверок; отсутствие {@code PageSettings} фиксируется
 * через {@code validateSections}.</p>
 */
public final class LayoutValidator {

    /** Допуск совпадения со стандартным размером страницы, см (включительно). */
    private static final double SIZE_TOLERANCE_CM = 0.1;

    /**
     * Эпсилон для сравнения размеров с плавающей точкой.
     * Компенсирует погрешность представления (например, {@code 21.1 - 21.0}
     * в double чуть больше {@code 0.1}), не влияя на семантику допуска.
     */
    private static final double EPSILON = 1e-9;

    /**
     * Валидирует макет секций.
     *
     * @param sections список секций; {@code null} не допускается
     *                 ({@link NullPointerException}); пустой список допустим
     *                 и даёт валидный результат
     * @param settings настройки валидации; {@code null} не допускается
     *                 ({@link NullPointerException})
     * @return результат валидации; {@code valid} вычисляется по режиму из
     *         {@code settings}
     */
    public ValidationResult validate(
            List<SectionSettings> sections,
            ValidationSettings settings) {

        Objects.requireNonNull(sections, "sections must not be null");
        Objects.requireNonNull(settings, "settings must not be null");

        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        for (SectionSettings section : sections) {
            String id = section.getId();
            PageSettings page = section.getPageSettings();

            if (page == null) {
                if (settings.isValidateSections()) {
                    errors.add("Секция '" + id + "' не имеет PageSettings");
                }
                continue;
            }

            if (settings.isValidatePageSize()) {
                validatePageSize(id, page, errors, warnings);
            }

            if (settings.isValidateMargins()) {
                validateMargins(id, page, errors);
            }
        }

        return new ValidationResult(settings.getMode(), errors, warnings);
    }

    private void validatePageSize(
            String sectionId,
            PageSettings page,
            List<String> errors,
            List<String> warnings) {

        PageSizeSettings pageSize = page.getPageSize();
        if (pageSize == null) {
            return;
        }

        double width = pageSize.getWidth();
        double height = pageSize.getHeight();

        if (width <= 0 || height <= 0) {
            errors.add("Секция '" + sectionId
                    + "': размер страницы должен быть положительным");
            return;
        }

        checkStandardSize(sectionId, pageSize, width, height, warnings);
        checkOrientation(sectionId, page.getOrientation(), width, height, warnings);
    }

    private void checkStandardSize(
            String sectionId,
            PageSizeSettings pageSize,
            double width,
            double height,
            List<String> warnings) {

        PageFormat format = pageSize.getFormat();
        if (format == null || format == PageFormat.CUSTOM) {
            return;
        }

        PageSizeSettings standard;
        try {
            standard = PageSizeSettings.standardSize(format);
        } catch (IllegalArgumentException e) {
            return;
        }

        double stdMin = Math.min(standard.getWidth(), standard.getHeight());
        double stdMax = Math.max(standard.getWidth(), standard.getHeight());
        double userMin = Math.min(width, height);
        double userMax = Math.max(width, height);

        if (Math.abs(userMin - stdMin) > SIZE_TOLERANCE_CM + EPSILON
                || Math.abs(userMax - stdMax) > SIZE_TOLERANCE_CM + EPSILON) {
            warnings.add("Секция '" + sectionId
                    + "': размер страницы отличается от стандартного для формата "
                    + format);
        }
    }

    private void checkOrientation(
            String sectionId,
            Orientation orientation,
            double width,
            double height,
            List<String> warnings) {

        if (orientation == null) {
            return;
        }

        boolean mismatch = (orientation == Orientation.PORTRAIT && width >= height)
                || (orientation == Orientation.LANDSCAPE && width <= height);

        if (mismatch) {
            warnings.add("Секция '" + sectionId
                    + "': ориентация не соответствует размерам страницы");
        }
    }

    private void validateMargins(
            String sectionId,
            PageSettings page,
            List<String> errors) {

        MarginSettings margins = page.getMargins();
        if (margins == null) {
            return;
        }

        double top = margins.getTop();
        double bottom = margins.getBottom();
        double left = margins.getLeft();
        double right = margins.getRight();

        if (top < 0 || bottom < 0 || left < 0 || right < 0) {
            errors.add("Секция '" + sectionId
                    + "': поле страницы не может быть отрицательным");
        }

        PageSizeSettings pageSize = page.getPageSize();
        if (pageSize == null) {
            return;
        }

        double width = pageSize.getWidth();
        double height = pageSize.getHeight();

        if (width > 0 && left + right >= width) {
            errors.add("Секция '" + sectionId
                    + "': сумма левых и правых полей не меньше ширины страницы");
        }
        if (height > 0 && top + bottom >= height) {
            errors.add("Секция '" + sectionId
                    + "': сумма верхнего и нижнего полей не меньше высоты страницы");
        }
    }
}
