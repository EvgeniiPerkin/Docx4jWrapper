package ru.dev.docx4j_wrapper.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.GutterSettings;
import ru.dev.docx4j_wrapper.settings.HeaderFooterSettings;
import ru.dev.docx4j_wrapper.settings.MarginSettings;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.SectionSettings;
import ru.dev.docx4j_wrapper.settings.ValidationSettings;
import ru.dev.docx4j_wrapper.settings.enums.GutterPosition;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.SectionBreak;
import ru.dev.docx4j_wrapper.settings.enums.ValidationMode;
import ru.dev.docx4j_wrapper.settings.enums.VerticalAlignment;

/**
 * Тесты {@link LayoutValidator}.
 *
 * <p>Покрытие: положительность и стандартные размеры страницы,
 * согласованность ориентации, поля страницы, отсутствие PageSettings,
 * режимы STRICT/LENIENT, null и пустой список, отключённые флаги,
 * отсутствие проверок границ.</p>
 */
class LayoutValidatorTest {

    private final LayoutValidator validator = new LayoutValidator();

    // --- Тестовые хелперы -------------------------------------------------

    private static final PageSizeSettings A4_PORTRAIT =
            new PageSizeSettings(PageFormat.A4, 21.0, 29.7);

    private static final MarginSettings VALID_MARGINS =
            new MarginSettings(2.0, 2.0, 2.0, 2.0, false);

    private static PageSettings page(
            PageSizeSettings pageSize,
            Orientation orientation,
            MarginSettings margins) {
        return new PageSettings(
                PageFormat.A4,
                orientation,
                pageSize,
                margins,
                new GutterSettings(0, GutterPosition.LEFT),
                new HeaderFooterSettings(1.27, 1.27, false, false),
                null,
                VerticalAlignment.TOP,
                null);
    }

    private static SectionSettings section(String id, PageSettings pageSettings) {
        return new SectionSettings(
                id, "Section " + id, SectionBreak.NEXT_PAGE, 1, pageSettings, null);
    }

    private static ValidationResult validateStrict(SectionSettings... sections) {
        return new LayoutValidator().validate(
                List.of(sections), new ValidationSettings(ValidationMode.STRICT));
    }

    private static ValidationResult validateLenient(SectionSettings... sections) {
        return new LayoutValidator().validate(
                List.of(sections), new ValidationSettings(ValidationMode.LENIENT));
    }

    // --- Положительность и стандартные размеры ----------------------------

    @Nested
    @DisplayName("Проверка размера страницы")
    class PageSizeValidation {

        @Test
        @DisplayName("Корректный A4 портрет — без ошибок и предупреждений")
        void validA4Portrait_noIssues() {
            ValidationResult result = validateStrict(
                    section("s1", page(A4_PORTRAIT, Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.isValid());
            assertTrue(result.getErrors().isEmpty());
            assertTrue(result.getWarnings().isEmpty());
        }

        @Test
        @DisplayName("Нулевая ширина — ошибка")
        void zeroWidth_error() {
            ValidationResult result = validateStrict(
                    section("s1", page(
                            new PageSizeSettings(PageFormat.A4, 0, 29.7),
                            Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getErrors().stream()
                    .anyMatch(e -> e.contains("положительным")));
        }

        @Test
        @DisplayName("Нулевая высота — ошибка")
        void zeroHeight_error() {
            ValidationResult result = validateStrict(
                    section("s1", page(
                            new PageSizeSettings(PageFormat.A4, 21.0, 0),
                            Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getErrors().stream()
                    .anyMatch(e -> e.contains("положительным")));
        }

        @Test
        @DisplayName("Отрицательная ширина — ошибка")
        void negativeWidth_error() {
            ValidationResult result = validateStrict(
                    section("s1", page(
                            new PageSizeSettings(PageFormat.A4, -1, 29.7),
                            Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getErrors().stream()
                    .anyMatch(e -> e.contains("положительным")));
        }

        @Test
        @DisplayName("Отрицательная высота — ошибка")
        void negativeHeight_error() {
            ValidationResult result = validateStrict(
                    section("s1", page(
                            new PageSizeSettings(PageFormat.A4, 21.0, -1),
                            Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getErrors().stream()
                    .anyMatch(e -> e.contains("положительным")));
        }

        @Test
        @DisplayName("Стандартный размер A4 — без предупреждения")
        void standardSizeMatch_noWarning() {
            ValidationResult result = validateStrict(
                    section("s1", page(A4_PORTRAIT, Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getWarnings().isEmpty());
        }

        @Test
        @DisplayName("Отклонение от стандартного размера больше допуска — предупреждение")
        void standardSizeMismatch_warning() {
            ValidationResult result = validateStrict(
                    section("s1", page(
                            new PageSizeSettings(PageFormat.A4, 20.0, 28.0),
                            Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getWarnings().stream()
                    .anyMatch(w -> w.contains("стандартного")));
        }

        @Test
        @DisplayName("Отклонение ровно на допуск (0.1 см) — без предупреждения")
        void standardSizeBoundary_noWarning() {
            ValidationResult result = validateStrict(
                    section("s1", page(
                            new PageSizeSettings(PageFormat.A4, 21.1, 29.7),
                            Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getWarnings().isEmpty());
        }

        @Test
        @DisplayName("CUSTOM-формат — проверка стандартного размера не выполняется")
        void customFormat_noStandardCheck() {
            ValidationResult result = validateStrict(
                    section("s1", page(
                            new PageSizeSettings(PageFormat.CUSTOM, 20.0, 28.0),
                            Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getWarnings().stream()
                    .noneMatch(w -> w.contains("стандартного")));
        }

        @Test
        @DisplayName("pageSize == null — проверки размера пропускаются")
        void pageSizeNull_skipped() {
            ValidationResult result = validateStrict(
                    section("s1", page(null, Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getErrors().isEmpty());
            assertTrue(result.getWarnings().isEmpty());
        }
    }

    // --- Согласованность ориентации ---------------------------------------

    @Nested
    @DisplayName("Согласованность ориентации")
    class OrientationValidation {

        @Test
        @DisplayName("Портрет с портретными размерами — без предупреждения")
        void portraitConsistent_noWarning() {
            ValidationResult result = validateStrict(
                    section("s1", page(A4_PORTRAIT, Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getWarnings().isEmpty());
        }

        @Test
        @DisplayName("Ландшафт с ландшафтными размерами — без предупреждения")
        void landscapeConsistent_noWarning() {
            ValidationResult result = validateStrict(
                    section("s1", page(
                            new PageSizeSettings(PageFormat.A4, 29.7, 21.0),
                            Orientation.LANDSCAPE, VALID_MARGINS)));

            assertTrue(result.getWarnings().isEmpty());
        }

        @Test
        @DisplayName("Портрет с ландшафтными размерами — предупреждение")
        void portraitButLandscapeDims_warning() {
            ValidationResult result = validateStrict(
                    section("s1", page(
                            new PageSizeSettings(PageFormat.A4, 29.7, 21.0),
                            Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getWarnings().stream()
                    .anyMatch(w -> w.contains("ориентация")));
        }

        @Test
        @DisplayName("Ландшафт с портретными размерами — предупреждение")
        void landscapeButPortraitDims_warning() {
            ValidationResult result = validateStrict(
                    section("s1", page(
                            new PageSizeSettings(PageFormat.A4, 21.0, 29.7),
                            Orientation.LANDSCAPE, VALID_MARGINS)));

            assertTrue(result.getWarnings().stream()
                    .anyMatch(w -> w.contains("ориентация")));
        }

        @Test
        @DisplayName("orientation == null — проверка ориентации пропускается")
        void orientationNull_skipped() {
            ValidationResult result = validateStrict(
                    section("s1", page(A4_PORTRAIT, null, VALID_MARGINS)));

            assertTrue(result.getWarnings().stream()
                    .noneMatch(w -> w.contains("Ориентация")));
        }

        @Test
        @DisplayName("pageSize == null — проверка ориентации пропускается")
        void pageSizeNull_orientationSkipped() {
            ValidationResult result = validateStrict(
                    section("s1", page(null, Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getWarnings().stream()
                    .noneMatch(w -> w.contains("Ориентация")));
        }
    }

    // --- Поля страницы ----------------------------------------------------

    @Nested
    @DisplayName("Проверка полей страницы")
    class MarginValidation {

        @Test
        @DisplayName("Корректные поля — без ошибок")
        void validMargins_noErrors() {
            ValidationResult result = validateStrict(
                    section("s1", page(A4_PORTRAIT, Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getErrors().isEmpty());
        }

        @Test
        @DisplayName("Отрицательное верхнее поле — ошибка")
        void negativeTop_error() {
            ValidationResult result = validateStrict(
                    section("s1", page(A4_PORTRAIT, Orientation.PORTRAIT,
                            new MarginSettings(-1, 2.0, 2.0, 2.0, false))));

            assertTrue(result.getErrors().stream()
                    .anyMatch(e -> e.contains("отрицательным")));
        }

        @Test
        @DisplayName("Отрицательное нижнее поле — ошибка")
        void negativeBottom_error() {
            ValidationResult result = validateStrict(
                    section("s1", page(A4_PORTRAIT, Orientation.PORTRAIT,
                            new MarginSettings(2.0, -1, 2.0, 2.0, false))));

            assertTrue(result.getErrors().stream()
                    .anyMatch(e -> e.contains("отрицательным")));
        }

        @Test
        @DisplayName("Отрицательное левое поле — ошибка")
        void negativeLeft_error() {
            ValidationResult result = validateStrict(
                    section("s1", page(A4_PORTRAIT, Orientation.PORTRAIT,
                            new MarginSettings(2.0, 2.0, -1, 2.0, false))));

            assertTrue(result.getErrors().stream()
                    .anyMatch(e -> e.contains("отрицательным")));
        }

        @Test
        @DisplayName("Отрицательное правое поле — ошибка")
        void negativeRight_error() {
            ValidationResult result = validateStrict(
                    section("s1", page(A4_PORTRAIT, Orientation.PORTRAIT,
                            new MarginSettings(2.0, 2.0, 2.0, -1, false))));

            assertTrue(result.getErrors().stream()
                    .anyMatch(e -> e.contains("отрицательным")));
        }

        @Test
        @DisplayName("Сумма левых и правых полей больше ширины — ошибка")
        void leftRightExceedWidth_error() {
            // 12 + 12 = 24 > 21 (ширина A4)
            ValidationResult result = validateStrict(
                    section("s1", page(A4_PORTRAIT, Orientation.PORTRAIT,
                            new MarginSettings(2.0, 2.0, 12.0, 12.0, false))));

            assertTrue(result.getErrors().stream()
                    .anyMatch(e -> e.contains("ширины")));
        }

        @Test
        @DisplayName("Сумма верхнего и нижнего полей больше высоты — ошибка")
        void topBottomExceedHeight_error() {
            // 16 + 16 = 32 > 29.7 (высота A4)
            ValidationResult result = validateStrict(
                    section("s1", page(A4_PORTRAIT, Orientation.PORTRAIT,
                            new MarginSettings(16.0, 16.0, 2.0, 2.0, false))));

            assertTrue(result.getErrors().stream()
                    .anyMatch(e -> e.contains("высоты")));
        }

        @Test
        @DisplayName("margins == null — проверки полей пропускаются")
        void marginsNull_skipped() {
            ValidationResult result = validateStrict(
                    section("s1", page(A4_PORTRAIT, Orientation.PORTRAIT, null)));

            assertTrue(result.getErrors().isEmpty());
        }
    }

    // --- Отсутствие PageSettings ------------------------------------------

    @Nested
    @DisplayName("Отсутствие PageSettings")
    class SectionValidation {

        @Test
        @DisplayName("Секция без PageSettings — ошибка")
        void missingPageSettings_error() {
            ValidationResult result = validateStrict(
                    section("s1", null));

            assertTrue(result.getErrors().stream()
                    .anyMatch(e -> e.contains("PageSettings")));
        }

        @Test
        @DisplayName("Секция с PageSettings — без ошибки")
        void withPageSettings_noError() {
            ValidationResult result = validateStrict(
                    section("s1", page(A4_PORTRAIT, Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getErrors().stream()
                    .noneMatch(e -> e.contains("PageSettings")));
        }
    }

    // --- STRICT / LENIENT -------------------------------------------------

    @Nested
    @DisplayName("Режимы STRICT и LENIENT")
    class ModeValidation {

        @Test
        @DisplayName("STRICT: только предупреждения — невалидно")
        void strict_warningsOnly_invalid() {
            ValidationResult result = validateStrict(
                    section("s1", page(
                            new PageSizeSettings(PageFormat.A4, 20.0, 28.0),
                            Orientation.PORTRAIT, VALID_MARGINS)));

            assertEquals(0, result.getErrors().size());
            assertTrue(result.getWarnings().size() >= 1);
            assertTrue(!result.isValid());
        }

        @Test
        @DisplayName("LENIENT: только предупреждения — валидно")
        void lenient_warningsOnly_valid() {
            ValidationResult result = validateLenient(
                    section("s1", page(
                            new PageSizeSettings(PageFormat.A4, 20.0, 28.0),
                            Orientation.PORTRAIT, VALID_MARGINS)));

            assertEquals(0, result.getErrors().size());
            assertTrue(result.getWarnings().size() >= 1);
            assertTrue(result.isValid());
        }

        @Test
        @DisplayName("STRICT: ошибки — невалидно")
        void strict_errors_invalid() {
            ValidationResult result = validateStrict(
                    section("s1", page(
                            new PageSizeSettings(PageFormat.A4, 0, 29.7),
                            Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getErrors().size() >= 1);
            assertTrue(!result.isValid());
        }

        @Test
        @DisplayName("LENIENT: ошибки — невалидно")
        void lenient_errors_invalid() {
            ValidationResult result = validateLenient(
                    section("s1", page(
                            new PageSizeSettings(PageFormat.A4, 0, 29.7),
                            Orientation.PORTRAIT, VALID_MARGINS)));

            assertTrue(result.getErrors().size() >= 1);
            assertTrue(!result.isValid());
        }

        @Test
        @DisplayName("Ошибки и предупреждения сохраняются в обоих режимах")
        void bothModes_keepErrorsAndWarnings() {
            SectionSettings section = section("s1", page(
                    new PageSizeSettings(PageFormat.A4, 20.0, 28.0),
                    Orientation.PORTRAIT,
                    new MarginSettings(-1, 2.0, 2.0, 2.0, false)));

            ValidationResult strict = validateStrict(section);
            ValidationResult lenient = validateLenient(section);

            // В обоих режимах есть и ошибка (отрицательное поле), и предупреждение (размер)
            assertTrue(strict.getErrors().size() >= 1);
            assertTrue(strict.getWarnings().size() >= 1);
            assertTrue(lenient.getErrors().size() >= 1);
            assertTrue(lenient.getWarnings().size() >= 1);
        }
    }

    // --- Null и пустой список ---------------------------------------------

    @Nested
    @DisplayName("Null и пустой список")
    class NullAndEmptyValidation {

        @Test
        @DisplayName("sections == null — NullPointerException")
        void nullSections_npe() {
            assertThrows(NullPointerException.class, () ->
                    validator.validate(null, new ValidationSettings(ValidationMode.STRICT)));
        }

        @Test
        @DisplayName("settings == null — NullPointerException")
        void nullSettings_npe() {
            assertThrows(NullPointerException.class, () ->
                    validator.validate(List.of(), null));
        }

        @Test
        @DisplayName("Пустой список — валидно в STRICT")
        void emptyList_strict_valid() {
            ValidationResult result = validateStrict();

            assertTrue(result.isValid());
            assertTrue(result.getErrors().isEmpty());
            assertTrue(result.getWarnings().isEmpty());
        }

        @Test
        @DisplayName("Пустой список — валидно в LENIENT")
        void emptyList_lenient_valid() {
            ValidationResult result = validateLenient();

            assertTrue(result.isValid());
            assertTrue(result.getErrors().isEmpty());
            assertTrue(result.getWarnings().isEmpty());
        }
    }

    // --- Отключённые флаги ------------------------------------------------

    @Nested
    @DisplayName("Отключённые флаги")
    class DisabledFlagsValidation {

        @Test
        @DisplayName("validatePageSize=false — проверки размера пропускаются")
        void pageSizeDisabled_skipped() {
            ValidationSettings settings = new ValidationSettings(
                    ValidationMode.STRICT, false, true, true, true);
            ValidationResult result = new LayoutValidator().validate(
                    List.of(section("s1", page(
                            new PageSizeSettings(PageFormat.A4, 0, 29.7),
                            Orientation.PORTRAIT, VALID_MARGINS))),
                    settings);

            assertTrue(result.getErrors().isEmpty());
            assertTrue(result.getWarnings().isEmpty());
        }

        @Test
        @DisplayName("validateMargins=false — проверки полей пропускаются")
        void marginsDisabled_skipped() {
            ValidationSettings settings = new ValidationSettings(
                    ValidationMode.STRICT, true, false, true, true);
            ValidationResult result = new LayoutValidator().validate(
                    List.of(section("s1", page(A4_PORTRAIT, Orientation.PORTRAIT,
                            new MarginSettings(-1, 2.0, 2.0, 2.0, false)))),
                    settings);

            assertTrue(result.getErrors().isEmpty());
        }

        @Test
        @DisplayName("validateSections=false — проверки секций пропускаются")
        void sectionsDisabled_skipped() {
            ValidationSettings settings = new ValidationSettings(
                    ValidationMode.STRICT, true, true, false, true);
            ValidationResult result = new LayoutValidator().validate(
                    List.of(section("s1", null)),
                    settings);

            assertTrue(result.getErrors().stream()
                    .noneMatch(e -> e.contains("PageSettings")));
        }
    }

    // --- Границы (заглушка) -----------------------------------------------

    @Nested
    @DisplayName("Проверка границ — заглушка")
    class BordersValidation {

        @Test
        @DisplayName("validateBorders=true — проверок не выполняет")
        void bordersEnabled_noChecks() {
            ValidationSettings settings = new ValidationSettings(
                    ValidationMode.STRICT, true, true, true, true);
            ValidationResult result = new LayoutValidator().validate(
                    List.of(section("s1", page(A4_PORTRAIT, Orientation.PORTRAIT, VALID_MARGINS))),
                    settings);

            assertTrue(result.getErrors().isEmpty());
            assertTrue(result.getWarnings().isEmpty());
        }
    }
}
