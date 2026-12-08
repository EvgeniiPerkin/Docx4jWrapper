package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.GutterPosition;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberPosition;

@DisplayName("PageSettings тесты")
public class PageSettingsTest {

    private PageNumberSettings pageNumber() {
        return new PageNumberSettings(
                true, 1, PageNumberFormat.DECIMAL, PageNumberPosition.FOOTER_CENTER);
    }

    // =====================================================================
    // 1. 9-аргументный конструктор сохраняет PageNumberSettings
    // =====================================================================

    @Test
    @DisplayName("9-аргументный конструктор сохраняет переданный PageNumberSettings")
    void shouldStorePageNumberSettings() {
        PageNumberSettings pageNumber = pageNumber();

        PageSettings settings = new PageSettings(
                PageFormat.A4,
                Orientation.PORTRAIT,
                PageSizeSettings.standardSize(PageFormat.A4),
                new MarginSettings(2.0, 2.0, 2.0, 2.0, false),
                null,
                null,
                null,
                null,
                pageNumber);

        assertSame(pageNumber, settings.getPageNumber());
    }

    // =====================================================================
    // 2. null — отсутствие нумерации
    // =====================================================================

    @Test
    @DisplayName("8-аргументный конструктор оставляет pageNumber == null")
    void shouldLeavePageNumberNullWithLegacyConstructor() {
        PageSettings settings = new PageSettings(
                PageFormat.A4,
                Orientation.PORTRAIT,
                PageSizeSettings.standardSize(PageFormat.A4),
                new MarginSettings(2.0, 2.0, 2.0, 2.0, false),
                null,
                null,
                null,
                null);

        assertNull(settings.getPageNumber());
    }

    @Test
    @DisplayName("явная null в 9-аргументном конструкторе означает отсутствие нумерации")
    void shouldAllowExplicitNullPageNumber() {
        PageSettings settings = new PageSettings(
                PageFormat.A4,
                Orientation.PORTRAIT,
                PageSizeSettings.standardSize(PageFormat.A4),
                new MarginSettings(2.0, 2.0, 2.0, 2.0, false),
                null,
                null,
                null,
                null,
                null);

        assertNull(settings.getPageNumber());
    }

    // =====================================================================
    // 3. Совместимость старых конструкторов
    // =====================================================================

    @Test
    @DisplayName("8-аргументный конструктор сохраняет остальные поля без изменений")
    void shouldPreserveOtherFieldsWithLegacyConstructor() {
        PageSizeSettings pageSize = PageSizeSettings.standardSize(PageFormat.A4);
        MarginSettings margins = new MarginSettings(2.0, 2.5, 3.0, 1.5, false);
        GutterSettings gutter = new GutterSettings(1.0, GutterPosition.LEFT);

        PageSettings settings = new PageSettings(
                PageFormat.A4,
                Orientation.LANDSCAPE,
                pageSize,
                margins,
                gutter,
                null,
                null,
                null);

        assertEquals(PageFormat.A4, settings.getFormat());
        assertEquals(Orientation.LANDSCAPE, settings.getOrientation());
        assertSame(pageSize, settings.getPageSize());
        assertSame(margins, settings.getMargins());
        assertSame(gutter, settings.getGutter());
        assertNull(settings.getHeaderFooter());
        assertNull(settings.getBorder());
        assertNull(settings.getVerticalAlignment());
        assertNull(settings.getPageNumber());
    }
}
