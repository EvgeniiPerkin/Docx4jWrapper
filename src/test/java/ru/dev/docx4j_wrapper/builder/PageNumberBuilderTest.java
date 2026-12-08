package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.PageNumberSettings;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberPosition;

@DisplayName("PageNumberBuilder")
class PageNumberBuilderTest {

    // =====================================================================
    // 1. Значения по умолчанию
    // =====================================================================

    @Nested
    @DisplayName("Значения по умолчанию")
    class Defaults {

        @Test
        @DisplayName("enabled по умолчанию true")
        void shouldDefaultEnabledToTrue() {
            PageNumberSettings settings = PageNumberBuilder.create()
                    .format(PageNumberFormat.DECIMAL)
                    .position(PageNumberPosition.FOOTER_CENTER)
                    .build();

            assertTrue(settings.isEnabled());
        }

        @Test
        @DisplayName("startFrom по умолчанию 1")
        void shouldDefaultStartFromToOne() {
            PageNumberSettings settings = PageNumberBuilder.create()
                    .format(PageNumberFormat.DECIMAL)
                    .position(PageNumberPosition.FOOTER_CENTER)
                    .build();

            assertEquals(1, settings.getStartFrom());
        }
    }

    // =====================================================================
    // 2. Явные настройки
    // =====================================================================

    @Nested
    @DisplayName("Явные настройки")
    class ExplicitSettings {

        @Test
        @DisplayName("enabled(false) отключает нумерацию")
        void shouldDisableWhenEnabledFalse() {
            PageNumberSettings settings = PageNumberBuilder.create()
                    .enabled(false)
                    .format(PageNumberFormat.DECIMAL)
                    .position(PageNumberPosition.FOOTER_CENTER)
                    .build();

            assertFalse(settings.isEnabled());
        }

        @Test
        @DisplayName("enabled(true) включает нумерацию")
        void shouldEnableWhenEnabledTrue() {
            PageNumberSettings settings = PageNumberBuilder.create()
                    .enabled(true)
                    .format(PageNumberFormat.DECIMAL)
                    .position(PageNumberPosition.FOOTER_CENTER)
                    .build();

            assertTrue(settings.isEnabled());
        }

        @Test
        @DisplayName("startFrom задаёт номер первой страницы")
        void shouldSetStartFrom() {
            PageNumberSettings settings = PageNumberBuilder.create()
                    .startFrom(5)
                    .format(PageNumberFormat.DECIMAL)
                    .position(PageNumberPosition.FOOTER_CENTER)
                    .build();

            assertEquals(5, settings.getStartFrom());
        }

        @Test
        @DisplayName("format задаёт формат нумерации")
        void shouldSetFormat() {
            PageNumberSettings settings = PageNumberBuilder.create()
                    .format(PageNumberFormat.UPPER_ROMAN)
                    .position(PageNumberPosition.FOOTER_CENTER)
                    .build();

            assertEquals(PageNumberFormat.UPPER_ROMAN, settings.getFormat());
        }

        @Test
        @DisplayName("position задаёт позицию отображения")
        void shouldSetPosition() {
            PageNumberSettings settings = PageNumberBuilder.create()
                    .format(PageNumberFormat.DECIMAL)
                    .position(PageNumberPosition.HEADER_RIGHT)
                    .build();

            assertEquals(PageNumberPosition.HEADER_RIGHT, settings.getPosition());
        }

        @Test
        @DisplayName("все параметры вместе сохраняются в модели")
        void shouldStoreAllExplicitValues() {
            PageNumberSettings settings = PageNumberBuilder.create()
                    .enabled(false)
                    .startFrom(10)
                    .format(PageNumberFormat.LOWER_LETTER)
                    .position(PageNumberPosition.FOOTER_LEFT)
                    .build();

            assertFalse(settings.isEnabled());
            assertEquals(10, settings.getStartFrom());
            assertEquals(PageNumberFormat.LOWER_LETTER, settings.getFormat());
            assertEquals(PageNumberPosition.FOOTER_LEFT, settings.getPosition());
        }

        @Test
        @DisplayName("повторный вызов format заменяет значение")
        void shouldReplaceFormatOnRepeatedCall() {
            PageNumberSettings settings = PageNumberBuilder.create()
                    .format(PageNumberFormat.DECIMAL)
                    .format(PageNumberFormat.UPPER_LETTER)
                    .position(PageNumberPosition.FOOTER_CENTER)
                    .build();

            assertEquals(PageNumberFormat.UPPER_LETTER, settings.getFormat());
        }

        @Test
        @DisplayName("повторный вызов position заменяет значение")
        void shouldReplacePositionOnRepeatedCall() {
            PageNumberSettings settings = PageNumberBuilder.create()
                    .format(PageNumberFormat.DECIMAL)
                    .position(PageNumberPosition.FOOTER_LEFT)
                    .position(PageNumberPosition.FOOTER_RIGHT)
                    .build();

            assertEquals(PageNumberPosition.FOOTER_RIGHT, settings.getPosition());
        }
    }

    // =====================================================================
    // 3. Валидация startFrom
    // =====================================================================

    @Nested
    @DisplayName("Валидация startFrom")
    class StartFromValidation {

        @Test
        @DisplayName("startFrom(0) → IllegalArgumentException")
        void shouldThrowWhenStartFromIsZero() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageNumberBuilder.create().startFrom(0),
                    "startFrom(0) should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("startFrom(-1) → IllegalArgumentException")
        void shouldThrowWhenStartFromIsNegative() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageNumberBuilder.create().startFrom(-1),
                    "startFrom(-1) should throw IllegalArgumentException");
        }
    }

    // =====================================================================
    // 4. Валидация enum-параметров
    // =====================================================================

    @Nested
    @DisplayName("Валидация enum-параметров")
    class EnumValidation {

        @Test
        @DisplayName("format(null) → NullPointerException")
        void shouldThrowWhenFormatIsNull() {
            assertThrows(NullPointerException.class,
                    () -> PageNumberBuilder.create().format(null),
                    "format(null) should throw NullPointerException");
        }

        @Test
        @DisplayName("position(null) → NullPointerException")
        void shouldThrowWhenPositionIsNull() {
            assertThrows(NullPointerException.class,
                    () -> PageNumberBuilder.create().position(null),
                    "position(null) should throw NullPointerException");
        }
    }

    // =====================================================================
    // 5. build() — обязательные параметры
    // =====================================================================

    @Nested
    @DisplayName("build() — обязательные параметры")
    class RequiredParameters {

        @Test
        @DisplayName("build без format → IllegalStateException")
        void shouldThrowWhenFormatIsMissing() {
            assertThrows(IllegalStateException.class,
                    () -> PageNumberBuilder.create()
                            .position(PageNumberPosition.FOOTER_CENTER)
                            .build(),
                    "build() without format should throw IllegalStateException");
        }

        @Test
        @DisplayName("build без position → IllegalStateException")
        void shouldThrowWhenPositionIsMissing() {
            assertThrows(IllegalStateException.class,
                    () -> PageNumberBuilder.create()
                            .format(PageNumberFormat.DECIMAL)
                            .build(),
                    "build() without position should throw IllegalStateException");
        }

        @Test
        @DisplayName("build без format и position → IllegalStateException")
        void shouldThrowWhenBothAreMissing() {
            assertThrows(IllegalStateException.class,
                    () -> PageNumberBuilder.create().build(),
                    "build() without format and position should throw IllegalStateException");
        }
    }
}
