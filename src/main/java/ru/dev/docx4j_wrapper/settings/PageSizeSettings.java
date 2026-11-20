package ru.dev.docx4j_wrapper.settings;

import ru.dev.docx4j_wrapper.settings.enums.PageFormat;

/**
 * PageSizeSettings
 */
public class PageSizeSettings {

    private final double width;

    private final double height;

    private final PageFormat format;

    public PageSizeSettings(
            PageFormat format,
            double width,
            double height) {

        this.format = format;
        this.width = width;
        this.height = height;
    }

    public double getWidth() {
        return width;
    }

    public double getHeight() {
        return height;
    }

    public PageFormat getFormat() {
        return format;
    }
}
