package ru.dev.docx4j_wrapper.settings;

import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.enums.PageFormat;

/**
 * Размер страницы: ширина и высота в сантиметрах (см) и формат.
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

    /**
     * Стандартный размер страницы для известного формата.
     *
     * <p>Размеры заданы в см в портретной ориентации. Для
     * {@link PageFormat#CUSTOM} метод бросает
     * {@link IllegalArgumentException} — нестандартный размер задаётся
     * явно через конструктор.</p>
     *
     * @param format стандартный формат страницы
     * @return размер страницы для заданного формата
     */
    public static PageSizeSettings standardSize(PageFormat format) {
        Objects.requireNonNull(format, "PageFormat must not be null");

        switch (format) {
            case A3:
                return new PageSizeSettings(format, 29.7, 42.0);
            case A4:
                return new PageSizeSettings(format, 21.0, 29.7);
            case A5:
                return new PageSizeSettings(format, 14.8, 21.0);
            case A6:
                return new PageSizeSettings(format, 10.5, 14.8);
            case LETTER:
                return new PageSizeSettings(format, 21.59, 27.94);
            case LEGAL:
                return new PageSizeSettings(format, 21.59, 35.56);
            case TABLOID:
                return new PageSizeSettings(format, 27.94, 43.18);
            case CUSTOM:
                throw new IllegalArgumentException(
                    "CUSTOM format has no standard size; "
                    + "use the constructor with explicit dimensions");
            default:
                throw new IllegalArgumentException(
                    "Unsupported page format: " + format);
        }
    }
}
