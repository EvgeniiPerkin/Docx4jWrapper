package ru.dev.docx4j_wrapper.builder;

import java.util.Objects;

import ru.dev.docx4j_wrapper.content.FooterContent;
import ru.dev.docx4j_wrapper.content.HeaderContent;
import ru.dev.docx4j_wrapper.content.HeaderFooterContent;

/**
 * Fluent-билдер набора колонтитулов и колонтитульных полей.
 *
 * <p>Собирает шесть независимых вариантов — для первой страницы, для
 * чётных страниц и по умолчанию — каждый из колонтитула
 * ({@link HeaderContent}) и подвала ({@link FooterContent}). Незаданные
 * варианты остаются {@code null} и означают «не задано».</p>
 *
 * <p>Пример:</p>
 * <pre>{@code
 * HeaderFooterContent headerFooter = new HeaderFooterBuilder()
 *         .defaultHeader(new HeaderBuilder().add(paragraph).build())
 *         .defaultFooter(new FooterBuilder().add(paragraph).build())
 *         .build();
 * }</pre>
 */
public final class HeaderFooterBuilder {

    private HeaderContent firstPageHeader;
    private FooterContent firstPageFooter;
    private HeaderContent defaultHeader;
    private FooterContent defaultFooter;
    private HeaderContent evenHeader;
    private FooterContent evenFooter;

    public HeaderFooterBuilder firstPageHeader(HeaderContent header) {
        this.firstPageHeader = Objects.requireNonNull(
                header, "firstPageHeader must not be null");
        return this;
    }

    public HeaderFooterBuilder firstPageFooter(FooterContent footer) {
        this.firstPageFooter = Objects.requireNonNull(
                footer, "firstPageFooter must not be null");
        return this;
    }

    public HeaderFooterBuilder defaultHeader(HeaderContent header) {
        this.defaultHeader = Objects.requireNonNull(
                header, "defaultHeader must not be null");
        return this;
    }

    public HeaderFooterBuilder defaultFooter(FooterContent footer) {
        this.defaultFooter = Objects.requireNonNull(
                footer, "defaultFooter must not be null");
        return this;
    }

    public HeaderFooterBuilder evenHeader(HeaderContent header) {
        this.evenHeader = Objects.requireNonNull(
                header, "evenHeader must not be null");
        return this;
    }

    public HeaderFooterBuilder evenFooter(FooterContent footer) {
        this.evenFooter = Objects.requireNonNull(
                footer, "evenFooter must not be null");
        return this;
    }

    public HeaderFooterContent build() {
        return new HeaderFooterContent(
                firstPageHeader,
                firstPageFooter,
                defaultHeader,
                defaultFooter,
                evenHeader,
                evenFooter);
    }
}
