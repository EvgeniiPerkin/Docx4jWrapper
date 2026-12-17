package ru.dev.docx4j_wrapper.settings;

import ru.dev.docx4j_wrapper.settings.enums.*;

/**
 * Настройки страницы и секции.
 *
 * <p>Формат и размер страницы, ориентация, поля, буквица, колонтитулы,
 * рамка страницы, вертикальное выравнивание и нумерация страниц.</p>
 */
public class PageSettings {

    private final PageFormat format;
    private final Orientation orientation;
    private final PageSizeSettings pageSize;
    private final MarginSettings margins;
    private final GutterSettings gutter;
    private final HeaderFooterSettings headerFooter;
    private final BorderSettings border;
    private final VerticalAlignment verticalAlignment;
    private final PageNumberSettings pageNumber;

    public PageSettings(
            PageFormat format,
            Orientation orientation,
            PageSizeSettings pageSize,
            MarginSettings margins,
            GutterSettings gutter,
            HeaderFooterSettings headerFooter,
            BorderSettings border,
            VerticalAlignment verticalAlignment) {
        this(format, orientation, pageSize, margins, gutter, headerFooter, border,
                verticalAlignment, null);
    }

    public PageSettings(
            PageFormat format,
            Orientation orientation,
            PageSizeSettings pageSize,
            MarginSettings margins,
            GutterSettings gutter,
            HeaderFooterSettings headerFooter,
            BorderSettings border,
            VerticalAlignment verticalAlignment,
            PageNumberSettings pageNumber) {
        this.format = format;
        this.orientation = orientation;
        this.pageSize = pageSize;
        this.margins = margins;
        this.gutter = gutter;
        this.headerFooter = headerFooter;
        this.border = border;
        this.verticalAlignment = verticalAlignment;
        this.pageNumber = pageNumber;
    }

    public PageFormat getFormat() {
        return this.format;
    }

    public Orientation getOrientation() {
        return this.orientation;
    }

    public PageSizeSettings getPageSize() {
        return this.pageSize;
    }

    public MarginSettings getMargins() {
        return this.margins;
    }

    public GutterSettings getGutter() {
        return this.gutter;
    }

    public HeaderFooterSettings getHeaderFooter() {
        return this.headerFooter;
    }

    public BorderSettings getBorder() {
        return this.border;
    }

    public VerticalAlignment getVerticalAlignment() {
        return this.verticalAlignment;
    }

    public PageNumberSettings getPageNumber() {
        return this.pageNumber;
    }
}
