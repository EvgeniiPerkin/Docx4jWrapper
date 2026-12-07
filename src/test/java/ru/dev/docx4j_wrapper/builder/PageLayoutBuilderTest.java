package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.enums.BorderDisplay;
import ru.dev.docx4j_wrapper.settings.enums.BorderStyle;
import ru.dev.docx4j_wrapper.settings.enums.GutterPosition;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.VerticalAlignment;

@DisplayName("PageLayoutBuilder")
class PageLayoutBuilderTest {

    // =====================================================================
    // 1. format()
    // =====================================================================

    @Nested
    @DisplayName("format()")
    class Format {

        @Test
        @DisplayName("format(A4) задаёт формат и стандартный размер")
        void shouldSetFormatAndStandardSize() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .build();

            assertEquals(PageFormat.A4, settings.getFormat());
            assertEquals(PageFormat.A4, settings.getPageSize().getFormat());
            assertEquals(21.0, settings.getPageSize().getWidth());
            assertEquals(29.7, settings.getPageSize().getHeight());
        }

        @Test
        @DisplayName("format(null) → NullPointerException")
        void shouldThrowWhenFormatIsNull() {
            assertThrows(NullPointerException.class,
                    () -> PageLayoutBuilder.create().format(null),
                    "format(null) should throw NullPointerException");
        }

        @Test
        @DisplayName("format(CUSTOM) → IllegalArgumentException")
        void shouldThrowWhenFormatIsCustom() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().format(PageFormat.CUSTOM),
                    "format(CUSTOM) should throw IllegalArgumentException");
        }
    }

    // =====================================================================
    // 2. customSize()
    // =====================================================================

    @Nested
    @DisplayName("customSize()")
    class CustomSize {

        @Test
        @DisplayName("customSize задаёт формат CUSTOM и заданные размеры")
        void shouldSetCustomFormatAndSize() {
            PageSettings settings = PageLayoutBuilder.create()
                    .customSize(20.0, 30.0)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .build();

            assertEquals(PageFormat.CUSTOM, settings.getFormat());
            assertEquals(PageFormat.CUSTOM, settings.getPageSize().getFormat());
            assertEquals(20.0, settings.getPageSize().getWidth());
            assertEquals(30.0, settings.getPageSize().getHeight());
        }

        @Test
        @DisplayName("customSize с нулевой шириной → IllegalArgumentException")
        void shouldThrowWhenWidthIsZero() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().customSize(0, 30.0),
                    "zero width should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("customSize с нулевой высотой → IllegalArgumentException")
        void shouldThrowWhenHeightIsZero() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().customSize(20.0, 0),
                    "zero height should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("customSize с отрицательными значениями → IllegalArgumentException")
        void shouldThrowWhenValuesAreNegative() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().customSize(-1.0, 30.0),
                    "negative width should throw IllegalArgumentException");
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().customSize(20.0, -1.0),
                    "negative height should throw IllegalArgumentException");
        }
    }

    // =====================================================================
    // 3. orientation()
    // =====================================================================

    @Nested
    @DisplayName("orientation()")
    class OrientationSetting {

        @Test
        @DisplayName("orientation сохраняет значение в модели")
        void shouldStoreOrientation() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.LANDSCAPE)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .build();

            assertEquals(Orientation.LANDSCAPE, settings.getOrientation());
        }

        @Test
        @DisplayName("orientation(null) → NullPointerException")
        void shouldThrowWhenOrientationIsNull() {
            assertThrows(NullPointerException.class,
                    () -> PageLayoutBuilder.create().orientation(null),
                    "orientation(null) should throw NullPointerException");
        }
    }

    // =====================================================================
    // 4. margins()
    // =====================================================================

    @Nested
    @DisplayName("margins()")
    class Margins {

        @Test
        @DisplayName("margins сохраняет значения в модели")
        void shouldStoreMargins() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.5, 3.0, 1.5)
                    .build();

            assertEquals(2.0, settings.getMargins().getTop());
            assertEquals(2.5, settings.getMargins().getBottom());
            assertEquals(3.0, settings.getMargins().getLeft());
            assertEquals(1.5, settings.getMargins().getRight());
        }

        @Test
        @DisplayName("margins создаёт MarginSettings с mirrorMargins = false")
        void shouldSetMirrorMarginsToFalse() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .build();

            assertFalse(settings.getMargins().isMirrorMargins());
        }

        @Test
        @DisplayName("margins допускает нулевые значения")
        void shouldAllowZeroMargins() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(0, 0, 0, 0)
                    .build();

            assertEquals(0.0, settings.getMargins().getTop());
            assertEquals(0.0, settings.getMargins().getBottom());
            assertEquals(0.0, settings.getMargins().getLeft());
            assertEquals(0.0, settings.getMargins().getRight());
        }

        @Test
        @DisplayName("margins с отрицательным верхним полем → IllegalArgumentException")
        void shouldThrowWhenTopMarginIsNegative() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().margins(-1.0, 2.0, 2.0, 2.0),
                    "negative top margin should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("margins с отрицательным нижним полем → IllegalArgumentException")
        void shouldThrowWhenBottomMarginIsNegative() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().margins(2.0, -1.0, 2.0, 2.0),
                    "negative bottom margin should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("margins с отрицательным левым полем → IllegalArgumentException")
        void shouldThrowWhenLeftMarginIsNegative() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().margins(2.0, 2.0, -1.0, 2.0),
                    "negative left margin should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("margins с отрицательным правым полем → IllegalArgumentException")
        void shouldThrowWhenRightMarginIsNegative() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().margins(2.0, 2.0, 2.0, -1.0),
                    "negative right margin should throw IllegalArgumentException");
        }
    }

    // =====================================================================
    // 5. gutter() / gutterPosition()
    // =====================================================================

    @Nested
    @DisplayName("gutter() / gutterPosition()")
    class Gutter {

        @Test
        @DisplayName("gutter создаёт GutterSettings с заданным размером")
        void shouldCreateGutterSettings() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .gutter(1.5)
                    .build();

            assertNotNull(settings.getGutter());
            assertEquals(1.5, settings.getGutter().getSize());
        }

        @Test
        @DisplayName("gutter задаёт позицию LEFT по умолчанию")
        void shouldUseLeftPositionByDefault() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .gutter(1.5)
                    .build();

            assertEquals(GutterPosition.LEFT, settings.getGutter().getPosition());
        }

        @Test
        @DisplayName("gutterPosition после gutter изменяет позицию")
        void shouldChangePositionAfterGutter() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .gutter(1.5)
                    .gutterPosition(GutterPosition.TOP)
                    .build();

            assertEquals(1.5, settings.getGutter().getSize());
            assertEquals(GutterPosition.TOP, settings.getGutter().getPosition());
        }

        @Test
        @DisplayName("gutterPosition до gutter сохраняется и учитывается")
        void shouldStorePositionBeforeGutter() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .gutterPosition(GutterPosition.TOP)
                    .gutter(1.5)
                    .build();

            assertEquals(1.5, settings.getGutter().getSize());
            assertEquals(GutterPosition.TOP, settings.getGutter().getPosition());
        }

        @Test
        @DisplayName("gutterPosition без gutter оставляет gutter == null")
        void shouldLeaveGutterNullWhenOnlyPositionIsSet() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .gutterPosition(GutterPosition.TOP)
                    .build();

            assertNull(settings.getGutter());
        }

        @Test
        @DisplayName("повторный вызов gutter обновляет размер, позиция сохраняется")
        void shouldUpdateSizeOnRepeatedGutterCall() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .gutter(1.5)
                    .gutterPosition(GutterPosition.TOP)
                    .gutter(2.0)
                    .build();

            assertEquals(2.0, settings.getGutter().getSize());
            assertEquals(GutterPosition.TOP, settings.getGutter().getPosition());
        }

        @Test
        @DisplayName("gutter с нулевым размером → IllegalArgumentException")
        void shouldThrowWhenGutterSizeIsZero() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().gutter(0),
                    "zero gutter size should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("gutter с отрицательным размером → IllegalArgumentException")
        void shouldThrowWhenGutterSizeIsNegative() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().gutter(-1.0),
                    "negative gutter size should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("gutterPosition(null) → NullPointerException")
        void shouldThrowWhenGutterPositionIsNull() {
            assertThrows(NullPointerException.class,
                    () -> PageLayoutBuilder.create().gutterPosition(null),
                    "gutterPosition(null) should throw NullPointerException");
        }
    }

    // =====================================================================
    // 6. headerMargin() / footerMargin() / флаги колонтитулов
    // =====================================================================

    @Nested
    @DisplayName("headerMargin() / footerMargin() / флаги колонтитулов")
    class HeaderFooter {

        @Test
        @DisplayName("headerMargin создаёт HeaderFooterSettings с заданным отступом")
        void shouldCreateHeaderFooterSettingsWithHeaderMargin() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .headerMargin(1.0)
                    .build();

            assertNotNull(settings.getHeaderFooter());
            assertEquals(1.0, settings.getHeaderFooter().getHeaderMargin());
        }

        @Test
        @DisplayName("headerMargin задаёт footerMargin по умолчанию 1.27 и флаги false")
        void shouldApplyDefaultsWhenOnlyHeaderMarginIsSet() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .headerMargin(1.0)
                    .build();

            assertEquals(1.27, settings.getHeaderFooter().getFooterMargin());
            assertFalse(settings.getHeaderFooter().isDifferentFirstPage());
            assertFalse(settings.getHeaderFooter().isDifferentOddAndEvenPages());
        }

        @Test
        @DisplayName("footerMargin создаёт HeaderFooterSettings с заданным отступом")
        void shouldCreateHeaderFooterSettingsWithFooterMargin() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .footerMargin(2.0)
                    .build();

            assertNotNull(settings.getHeaderFooter());
            assertEquals(2.0, settings.getHeaderFooter().getFooterMargin());
            assertEquals(1.27, settings.getHeaderFooter().getHeaderMargin());
        }

        @Test
        @DisplayName("differentFirstPage(true) создаёт модель с флагом true")
        void shouldCreateHeaderFooterSettingsWithDifferentFirstPage() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .differentFirstPage(true)
                    .build();

            assertNotNull(settings.getHeaderFooter());
            assertTrue(settings.getHeaderFooter().isDifferentFirstPage());
            assertEquals(1.27, settings.getHeaderFooter().getHeaderMargin());
            assertEquals(1.27, settings.getHeaderFooter().getFooterMargin());
            assertFalse(settings.getHeaderFooter().isDifferentOddAndEvenPages());
        }

        @Test
        @DisplayName("differentOddAndEvenPages(true) создаёт модель с флагом true")
        void shouldCreateHeaderFooterSettingsWithDifferentOddAndEvenPages() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .differentOddAndEvenPages(true)
                    .build();

            assertNotNull(settings.getHeaderFooter());
            assertTrue(settings.getHeaderFooter().isDifferentOddAndEvenPages());
            assertEquals(1.27, settings.getHeaderFooter().getHeaderMargin());
            assertEquals(1.27, settings.getHeaderFooter().getFooterMargin());
            assertFalse(settings.getHeaderFooter().isDifferentFirstPage());
        }

        @Test
        @DisplayName("differentFirstPage(false) создаёт модель с флагом false")
        void shouldCreateHeaderFooterSettingsWithFalseFlag() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .differentFirstPage(false)
                    .build();

            assertNotNull(settings.getHeaderFooter());
            assertFalse(settings.getHeaderFooter().isDifferentFirstPage());
        }

        @Test
        @DisplayName("повторный вызов headerMargin обновляет значение")
        void shouldUpdateHeaderMarginOnRepeatedCall() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .headerMargin(1.0)
                    .headerMargin(1.5)
                    .build();

            assertEquals(1.5, settings.getHeaderFooter().getHeaderMargin());
        }

        @Test
        @DisplayName("повторный вызов differentFirstPage обновляет значение")
        void shouldUpdateDifferentFirstPageOnRepeatedCall() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .differentFirstPage(true)
                    .differentFirstPage(false)
                    .build();

            assertFalse(settings.getHeaderFooter().isDifferentFirstPage());
        }

        @Test
        @DisplayName("headerMargin с нулевым значением → IllegalArgumentException")
        void shouldThrowWhenHeaderMarginIsZero() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().headerMargin(0),
                    "zero header margin should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("headerMargin с отрицательным значением → IllegalArgumentException")
        void shouldThrowWhenHeaderMarginIsNegative() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().headerMargin(-1.0),
                    "negative header margin should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("footerMargin с нулевым значением → IllegalArgumentException")
        void shouldThrowWhenFooterMarginIsZero() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().footerMargin(0),
                    "zero footer margin should throw IllegalArgumentException");
        }

        @Test
        @DisplayName("footerMargin с отрицательным значением → IllegalArgumentException")
        void shouldThrowWhenFooterMarginIsNegative() {
            assertThrows(IllegalArgumentException.class,
                    () -> PageLayoutBuilder.create().footerMargin(-1.0),
                    "negative footer margin should throw IllegalArgumentException");
        }
    }

    // =====================================================================
    // 7. pageBorder()
    // =====================================================================

    @Nested
    @DisplayName("pageBorder()")
    class PageBorder {

        @Test
        @DisplayName("pageBorder создаёт BorderSettings")
        void shouldCreateBorderSettings() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .pageBorder()
                    .build();

            assertNotNull(settings.getBorder());
        }

        @Test
        @DisplayName("pageBorder задаёт все значения по умолчанию")
        void shouldSetAllDefaultValues() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .pageBorder()
                    .build();

            var border = settings.getBorder();
            assertTrue(border.isEnabled());
            assertEquals(12, border.getSize());
            assertEquals("000000", border.getColor());
            assertEquals(BorderStyle.SINGLE, border.getStyle());
            assertEquals(0, border.getSpace());
            assertEquals(BorderDisplay.ALL_PAGES, border.getDisplay());
            assertTrue(border.isTop());
            assertTrue(border.isBottom());
            assertTrue(border.isLeft());
            assertTrue(border.isRight());
        }

        @Test
        @DisplayName("повторный вызов pageBorder не создаёт побочных эффектов")
        void shouldNotCreateSideEffectsOnRepeatedCall() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .pageBorder()
                    .pageBorder()
                    .build();

            var border = settings.getBorder();
            assertTrue(border.isEnabled());
            assertEquals(12, border.getSize());
            assertEquals("000000", border.getColor());
            assertEquals(BorderStyle.SINGLE, border.getStyle());
            assertEquals(0, border.getSpace());
            assertEquals(BorderDisplay.ALL_PAGES, border.getDisplay());
            assertTrue(border.isTop());
            assertTrue(border.isBottom());
            assertTrue(border.isLeft());
            assertTrue(border.isRight());
        }
    }

    // =====================================================================
    // 8. verticalAlignment()
    // =====================================================================

    @Nested
    @DisplayName("verticalAlignment()")
    class VerticalAlignmentSetting {

        @Test
        @DisplayName("verticalAlignment задаёт значение в модели")
        void shouldSetVerticalAlignment() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .verticalAlignment(VerticalAlignment.TOP)
                    .build();

            assertEquals(VerticalAlignment.TOP, settings.getVerticalAlignment());
        }

        @Test
        @DisplayName("verticalAlignment(null) → NullPointerException")
        void shouldThrowWhenVerticalAlignmentIsNull() {
            assertThrows(NullPointerException.class,
                    () -> PageLayoutBuilder.create().verticalAlignment(null),
                    "verticalAlignment(null) should throw NullPointerException");
        }

        @Test
        @DisplayName("повторный вызов заменяет предыдущее значение")
        void shouldReplaceValueOnRepeatedCall() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .verticalAlignment(VerticalAlignment.TOP)
                    .verticalAlignment(VerticalAlignment.BOTTOM)
                    .build();

            assertEquals(VerticalAlignment.BOTTOM, settings.getVerticalAlignment());
        }
    }

    // =====================================================================
    // 9. build() — обязательные параметры
    // =====================================================================

    @Nested
    @DisplayName("build() — обязательные параметры")
    class RequiredParameters {

        @Test
        @DisplayName("build без format/customSize → IllegalStateException")
        void shouldThrowWhenPageSizeIsMissing() {
            assertThrows(IllegalStateException.class,
                    () -> PageLayoutBuilder.create()
                            .orientation(Orientation.PORTRAIT)
                            .margins(2.0, 2.0, 2.0, 2.0)
                            .build(),
                    "build() without page size should throw IllegalStateException");
        }

        @Test
        @DisplayName("build без orientation → IllegalStateException")
        void shouldThrowWhenOrientationIsMissing() {
            assertThrows(IllegalStateException.class,
                    () -> PageLayoutBuilder.create()
                            .format(PageFormat.A4)
                            .margins(2.0, 2.0, 2.0, 2.0)
                            .build(),
                    "build() without orientation should throw IllegalStateException");
        }

        @Test
        @DisplayName("build без margins → IllegalStateException")
        void shouldThrowWhenMarginsAreMissing() {
            assertThrows(IllegalStateException.class,
                    () -> PageLayoutBuilder.create()
                            .format(PageFormat.A4)
                            .orientation(Orientation.PORTRAIT)
                            .build(),
                    "build() without margins should throw IllegalStateException");
        }
    }

    // =====================================================================
    // 10. Незаданные настройки
    // =====================================================================

    @Nested
    @DisplayName("Незаданные настройки")
    class UnsetSettings {

        @Test
        @DisplayName("build без gutter/headerFooter/border/verticalAlignment даёт null")
        void shouldLeaveOptionalSettingsNull() {
            PageSettings settings = PageLayoutBuilder.create()
                    .format(PageFormat.A4)
                    .orientation(Orientation.PORTRAIT)
                    .margins(2.0, 2.0, 2.0, 2.0)
                    .build();

            assertNull(settings.getGutter(),
                    "gutter should be null when not set");
            assertNull(settings.getHeaderFooter(),
                    "headerFooter should be null when not set");
            assertNull(settings.getBorder(),
                    "border should be null when not set");
            assertNull(settings.getVerticalAlignment(),
                    "verticalAlignment should be null when not set");
        }
    }
}
