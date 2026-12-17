package ru.dev.docx4j_wrapper.settings;

/**
 * Настройки колонтитулов и подвалов страницы.
 *
 * <p>Отступы колонтитула и подвала (см) и флаги разных колонтитулов
 * для первой страницы и чётных/нечётных страниц.</p>
 */
public class HeaderFooterSettings {

    private final double headerMargin;
    private final double footerMargin;
    private final boolean differentFirstPage;
    private final boolean differentOddAndEvenPages;
    
    public HeaderFooterSettings(
            double headerMargin,
            double footerMargin,
            boolean differentFirstPage,
            boolean differentOddAndEvenPages) {
        this.headerMargin = headerMargin;
        this.footerMargin = footerMargin;
        this.differentFirstPage = differentFirstPage;
        this.differentOddAndEvenPages = differentOddAndEvenPages;
    }
    public double getHeaderMargin() {
        return headerMargin;
    }
    public double getFooterMargin() {
        return footerMargin;
    }
    public boolean isDifferentFirstPage() {
        return differentFirstPage;
    }
    public boolean isDifferentOddAndEvenPages() {
        return differentOddAndEvenPages;
    }    
}
