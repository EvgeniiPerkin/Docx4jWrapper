package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.HeaderFooterContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.MarginSettings;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.SectionSettings;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;

@DisplayName("SectionBuilder")
class SectionBuilderTest {

    // =====================================================================
    // 1. Сохранение HeaderFooterContent
    // =====================================================================

    @Nested
    @DisplayName("Сохранение HeaderFooterContent")
    class StoringHeaderFooterContent {

        @Test
        @DisplayName("headerFooter(content) сохраняет значение в SectionSettings")
        void shouldStoreHeaderFooterContent() throws Exception {
            DocumentBuilder builder = newBuilder();
            HeaderFooterContent content = new HeaderFooterBuilder().build();

            builder.section()
                    .id("section-1")
                    .pageSettings(pageSettings())
                    .headerFooter(content)
                    .apply();

            SectionSettings settings = builder.getSections().get(0);
            assertSame(content, settings.getHeaderFooterContent(),
                    "SectionSettings should hold the provided HeaderFooterContent");
        }
    }

    // =====================================================================
    // 2. Запрет null
    // =====================================================================

    @Nested
    @DisplayName("Запрет null")
    class NullRejection {

        @Test
        @DisplayName("headerFooter(null) → NullPointerException")
        void shouldThrowWhenHeaderFooterContentIsNull() throws Exception {
            DocumentBuilder builder = newBuilder();

            assertThrows(NullPointerException.class,
                    () -> builder.section()
                            .id("section-1")
                            .pageSettings(pageSettings())
                            .headerFooter(null),
                    "headerFooter(null) should throw NullPointerException");
        }
    }

    // =====================================================================
    // 3. Значение по умолчанию
    // =====================================================================

    @Nested
    @DisplayName("Значение по умолчанию")
    class DefaultValue {

        @Test
        @DisplayName("без headerFooter() в SectionSettings будет null")
        void shouldUseNullHeaderFooterContentByDefault() throws Exception {
            DocumentBuilder builder = newBuilder();

            builder.section()
                    .id("section-1")
                    .pageSettings(pageSettings())
                    .apply();

            SectionSettings settings = builder.getSections().get(0);
            assertNull(settings.getHeaderFooterContent(),
                    "HeaderFooterContent should be null by default");
        }
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private DocumentBuilder newBuilder() throws Exception {
        DocumentContext context = DocumentFactory.create();
        return new DocumentBuilder(context);
    }

    private PageSettings pageSettings() {
        return new PageSettings(
                PageFormat.A4,
                Orientation.PORTRAIT,
                new PageSizeSettings(PageFormat.A4, 21.0, 29.7),
                new MarginSettings(2.0, 2.0, 2.0, 2.0, false),
                null, // gutter
                null, // headerFooter
                null, // border
                null  // verticalAlignment
        );
    }
}
