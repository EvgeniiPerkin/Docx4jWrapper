package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.FooterContent;
import ru.dev.docx4j_wrapper.content.HeaderContent;
import ru.dev.docx4j_wrapper.content.HeaderFooterContent;

@DisplayName("HeaderFooterBuilder")
class HeaderFooterBuilderTest {

    // =====================================================================
    // 1. Пустой билдер
    // =====================================================================

    @Nested
    @DisplayName("Пустой билдер")
    class EmptyBuilder {

        @Test
        @DisplayName("build() возвращает HeaderFooterContent со всеми null")
        void build_emptyBuilder_returnsAllNull() {
            HeaderFooterContent content = new HeaderFooterBuilder().build();

            assertNotNull(content);
            assertNull(content.getFirstPageHeader());
            assertNull(content.getFirstPageFooter());
            assertNull(content.getDefaultHeader());
            assertNull(content.getDefaultFooter());
            assertNull(content.getEvenHeader());
            assertNull(content.getEvenFooter());
        }
    }

    // =====================================================================
    // 2. Установка вариантов
    // =====================================================================

    @Nested
    @DisplayName("Установка вариантов")
    class SettingVariants {

        @Test
        @DisplayName("Все шесть вариантов сохраняются в модели")
        void build_allVariants_preserved() {
            HeaderContent firstPageHeader = new HeaderBuilder().build();
            FooterContent firstPageFooter = new FooterBuilder().build();
            HeaderContent defaultHeader = new HeaderBuilder().build();
            FooterContent defaultFooter = new FooterBuilder().build();
            HeaderContent evenHeader = new HeaderBuilder().build();
            FooterContent evenFooter = new FooterBuilder().build();

            HeaderFooterContent content = new HeaderFooterBuilder()
                    .firstPageHeader(firstPageHeader)
                    .firstPageFooter(firstPageFooter)
                    .defaultHeader(defaultHeader)
                    .defaultFooter(defaultFooter)
                    .evenHeader(evenHeader)
                    .evenFooter(evenFooter)
                    .build();

            assertSame(firstPageHeader, content.getFirstPageHeader());
            assertSame(firstPageFooter, content.getFirstPageFooter());
            assertSame(defaultHeader, content.getDefaultHeader());
            assertSame(defaultFooter, content.getDefaultFooter());
            assertSame(evenHeader, content.getEvenHeader());
            assertSame(evenFooter, content.getEvenFooter());
        }

        @Test
        @DisplayName("Незаданные варианты остаются null")
        void build_partialSet_othersNull() {
            HeaderContent defaultHeader = new HeaderBuilder().build();

            HeaderFooterContent content = new HeaderFooterBuilder()
                    .defaultHeader(defaultHeader)
                    .build();

            assertSame(defaultHeader, content.getDefaultHeader());
            assertNull(content.getFirstPageHeader());
            assertNull(content.getFirstPageFooter());
            assertNull(content.getDefaultFooter());
            assertNull(content.getEvenHeader());
            assertNull(content.getEvenFooter());
        }
    }

    // =====================================================================
    // 3. Некорректные аргументы
    // =====================================================================

    @Nested
    @DisplayName("Некорректные аргументы")
    class InvalidArguments {

        @Test
        @DisplayName("firstPageHeader(null) → NullPointerException")
        void firstPageHeaderNull_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new HeaderFooterBuilder().firstPageHeader(null),
                    "firstPageHeader(null) should throw NullPointerException");
        }

        @Test
        @DisplayName("firstPageFooter(null) → NullPointerException")
        void firstPageFooterNull_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new HeaderFooterBuilder().firstPageFooter(null),
                    "firstPageFooter(null) should throw NullPointerException");
        }

        @Test
        @DisplayName("defaultHeader(null) → NullPointerException")
        void defaultHeaderNull_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new HeaderFooterBuilder().defaultHeader(null),
                    "defaultHeader(null) should throw NullPointerException");
        }

        @Test
        @DisplayName("defaultFooter(null) → NullPointerException")
        void defaultFooterNull_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new HeaderFooterBuilder().defaultFooter(null),
                    "defaultFooter(null) should throw NullPointerException");
        }

        @Test
        @DisplayName("evenHeader(null) → NullPointerException")
        void evenHeaderNull_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new HeaderFooterBuilder().evenHeader(null),
                    "evenHeader(null) should throw NullPointerException");
        }

        @Test
        @DisplayName("evenFooter(null) → NullPointerException")
        void evenFooterNull_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new HeaderFooterBuilder().evenFooter(null),
                    "evenFooter(null) should throw NullPointerException");
        }
    }
}
