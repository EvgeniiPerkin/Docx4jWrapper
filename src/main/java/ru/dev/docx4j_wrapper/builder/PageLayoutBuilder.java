package ru.dev.docx4j_wrapper.builder;

import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.BorderSettings;
import ru.dev.docx4j_wrapper.settings.GutterSettings;
import ru.dev.docx4j_wrapper.settings.HeaderFooterSettings;
import ru.dev.docx4j_wrapper.settings.MarginSettings;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.enums.BorderDisplay;
import ru.dev.docx4j_wrapper.settings.enums.BorderStyle;
import ru.dev.docx4j_wrapper.settings.enums.GutterPosition;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.VerticalAlignment;

/*
    Пример использования:
    PageSettings pageSettings = PageLayoutBuilder.create()
        .format(PageFormat.A4)
        .orientation(Orientation.PORTRAIT)
        .margins(2.0, 2.0, 3.0, 1.5)
        .gutter(0.5)
        .build();
*/
/**
 * Флюентный билдер настроек страницы {@code PageSettings}.
 *
 * <p>Формат и размер страницы, ориентация, поля, буквица, отступы
 * колонтитулов, флаги разных страниц, рамка страницы и вертикальное
 * выравнивание.</p>
 */
public final class PageLayoutBuilder {

    private static final double DEFAULT_MARGIN = 1.27;

    private PageSizeSettings pageSize;
    private Orientation orientation;
    private MarginSettings margins;
    private Double gutterSize;
    private GutterPosition gutterPosition;
    private Double headerMargin;
    private Double footerMargin;
    private Boolean differentFirstPage;
    private Boolean differentOddAndEvenPages;
    private BorderSettings border;
    private VerticalAlignment verticalAlignment;

    private PageLayoutBuilder() {
    }

    public static PageLayoutBuilder create() {
        return new PageLayoutBuilder();
    }

    /**
     * Задаёт стандартный формат страницы.
     *
     * <p>Для {@link PageFormat#CUSTOM} используйте
     * {@link #customSize(double, double)}.</p>
     */
    public PageLayoutBuilder format(PageFormat format) {
        Objects.requireNonNull(format, "PageFormat must not be null");

        if (format == PageFormat.CUSTOM) {
            throw new IllegalArgumentException(
                "Use customSize() for custom page size");
        }

        this.pageSize = PageSizeSettings.standardSize(format);
        return this;
    }

    /**
     * Задаёт нестандартный размер страницы. Значения в см.
     */
    public PageLayoutBuilder customSize(double width, double height) {
        if (width <= 0) {
            throw new IllegalArgumentException(
                "width must be greater than zero");
        }

        if (height <= 0) {
            throw new IllegalArgumentException(
                "height must be greater than zero");
        }

        this.pageSize = new PageSizeSettings(PageFormat.CUSTOM, width, height);
        return this;
    }

    public PageLayoutBuilder orientation(Orientation orientation) {
        this.orientation = Objects.requireNonNull(
                orientation, "Orientation must not be null");
        return this;
    }

    /**
     * Значения в см.
     */
    public PageLayoutBuilder margins(
            double top,
            double bottom,
            double left,
            double right) {

        if (top < 0) {
            throw new IllegalArgumentException(
                "top margin must not be negative");
        }

        if (bottom < 0) {
            throw new IllegalArgumentException(
                "bottom margin must not be negative");
        }

        if (left < 0) {
            throw new IllegalArgumentException(
                "left margin must not be negative");
        }

        if (right < 0) {
            throw new IllegalArgumentException(
                "right margin must not be negative");
        }

        this.margins = new MarginSettings(top, bottom, left, right, false);
        return this;
    }

    /**
     * Задаёт размер переплётного поля. Значение в см.
     *
     * <p>Позиция по умолчанию — {@link GutterPosition#LEFT}.
     * Изменить позицию можно через
     * {@link #gutterPosition(GutterPosition)}.</p>
     */
    public PageLayoutBuilder gutter(double size) {
        if (size <= 0) {
            throw new IllegalArgumentException(
                "gutter size must be greater than zero");
        }

        this.gutterSize = size;
        return this;
    }

    /**
     * Задаёт позицию переплётного поля.
     *
     * <p>Если {@link #gutter(double)} ещё не вызывался, позиция
     * сохраняется и будет учтена при создании модели. Если задана
     * только позиция без размера, переплётное поле не создаётся —
     * в модели {@code gutter} остаётся {@code null}.</p>
     */
    public PageLayoutBuilder gutterPosition(GutterPosition position) {
        this.gutterPosition = Objects.requireNonNull(
                position, "GutterPosition must not be null");
        return this;
    }

    /**
     * Задаёт отступ колонтитула от верхнего края страницы. Значение в см.
     *
     * <p>Если задан только один параметр колонтитулов, остальные
     * получают значения по умолчанию: отступы — 1.27 см, флаги —
     * {@code false}.</p>
     */
    public PageLayoutBuilder headerMargin(double value) {
        if (value <= 0) {
            throw new IllegalArgumentException(
                "header margin must be greater than zero");
        }

        this.headerMargin = value;
        return this;
    }

    /**
     * Задаёт отступ колонтитула от нижнего края страницы. Значение в см.
     *
     * <p>Если задан только один параметр колонтитулов, остальные
     * получают значения по умолчанию: отступы — 1.27 см, флаги —
     * {@code false}.</p>
     */
    public PageLayoutBuilder footerMargin(double value) {
        if (value <= 0) {
            throw new IllegalArgumentException(
                "footer margin must be greater than zero");
        }

        this.footerMargin = value;
        return this;
    }

    /**
     * Указывает, что первая страница имеет отдельные
     * колонтитулы.
     */
    public PageLayoutBuilder differentFirstPage(boolean value) {
        this.differentFirstPage = value;
        return this;
    }

    /**
     * Указывает, что чётные и нечётные страницы имеют
     * разные колонтитулы.
     */
    public PageLayoutBuilder differentOddAndEvenPages(boolean value) {
        this.differentOddAndEvenPages = value;
        return this;
    }

    /**
     * Включает рамку страницы со значениями по умолчанию:
     * размер 12, цвет {@code "000000"}, стиль {@link BorderStyle#SINGLE},
     * отступ 0, отображение на всех страницах, все четыре стороны.
     */
    public PageLayoutBuilder pageBorder() {
        this.border = new BorderSettings(
            true,
            12,
            "000000",
            BorderStyle.SINGLE,
            0,
            BorderDisplay.ALL_PAGES,
            true,
            true,
            true,
            true);
        return this;
    }

    /**
     * Задаёт вертикальное выравнивание текста на странице.
     */
    public PageLayoutBuilder verticalAlignment(VerticalAlignment alignment) {
        this.verticalAlignment = Objects.requireNonNull(
                alignment, "VerticalAlignment must not be null");
        return this;
    }

    /**
     * Создаёт модель настроек страницы.
     *
     * <p>Формат страницы в модели берётся из заданного размера —
     * {@code format()} и {@code customSize()} поддерживают согласованность
     * формата и размеров автоматически.</p>
     */
    public PageSettings build() {
        if (pageSize == null) {
            throw new IllegalStateException(
                "Page size must be specified: use format() or customSize()");
        }

        if (orientation == null) {
            throw new IllegalStateException(
                "Orientation must be specified");
        }

        if (margins == null) {
            throw new IllegalStateException(
                "Margins must be specified");
        }

        GutterSettings gutter = null;
        if (gutterSize != null) {
            GutterPosition position = gutterPosition != null
                ? gutterPosition
                : GutterPosition.LEFT;
            gutter = new GutterSettings(gutterSize, position);
        }

        HeaderFooterSettings headerFooter = null;
        if (headerMargin != null || footerMargin != null
                || differentFirstPage != null
                || differentOddAndEvenPages != null) {
            headerFooter = new HeaderFooterSettings(
                headerMargin != null ? headerMargin : DEFAULT_MARGIN,
                footerMargin != null ? footerMargin : DEFAULT_MARGIN,
                differentFirstPage != null ? differentFirstPage : false,
                differentOddAndEvenPages != null
                    ? differentOddAndEvenPages : false);
        }

        return new PageSettings(
            pageSize.getFormat(),
            orientation,
            pageSize,
            margins,
            gutter,
            headerFooter,
            border,
            verticalAlignment);
    }
}
