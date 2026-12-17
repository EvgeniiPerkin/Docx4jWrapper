package ru.dev.docx4j_wrapper.content;

/**
 * Набор колонтитулов и подвалов секции: шесть независимых вариантов
 * (FIRST/DEFAULT/EVEN × Header/Footer).
 *
 * <p>{@code null} варианта = «не задано».</p>
 */
public class HeaderFooterContent {
    
    private final HeaderContent firstPageHeader;
    private final FooterContent firstPageFooter;

    private final HeaderContent defaultHeader;
    private final FooterContent defaultFooter;

    private final HeaderContent evenHeader;
    private final FooterContent evenFooter;

    public HeaderFooterContent(
            HeaderContent firstPageHeader,
            FooterContent firstPageFooter,
            HeaderContent defaultHeader,
            FooterContent defaultFooter,
            HeaderContent evenHeader,
            FooterContent evenFooter) {
        this.firstPageHeader = firstPageHeader;
        this.firstPageFooter = firstPageFooter;
        this.defaultHeader = defaultHeader;
        this.defaultFooter = defaultFooter;
        this.evenHeader = evenHeader;
        this.evenFooter = evenFooter;
    }

    public HeaderContent getFirstPageHeader() {
        return firstPageHeader;
    }

    public FooterContent getFirstPageFooter() {
        return firstPageFooter;
    }

    public HeaderContent getDefaultHeader() {
        return defaultHeader;
    }

    public FooterContent getDefaultFooter() {
        return defaultFooter;
    }

    public HeaderContent getEvenHeader() {
        return evenHeader;
    }

    public FooterContent getEvenFooter() {
        return evenFooter;
    }
    
}
