package ru.dev.docx4j_wrapper.settings;

import ru.dev.docx4j_wrapper.settings.enums.BorderDisplay;
import ru.dev.docx4j_wrapper.settings.enums.BorderStyle;

/**
 * Настройки рамки страницы ( OOXML {@code w:pgBorders}).
 *
 * <p>Включение, толщина (единицы {@code w:sz}), цвет, стиль, отступ,
 * отображение и наличие рамки по каждой из четырёх сторон.</p>
 */
public class BorderSettings {
    private final boolean enabled;
    private final int size;
    private final String color;
    private final BorderStyle style;
    private final int space;
    private final BorderDisplay display;
    private final boolean top;
    private final boolean bottom;
    private final boolean left;
    private final boolean right;

    public BorderSettings(
            boolean enabled,
            int size,
            String color,
            BorderStyle style,
            int space,
            BorderDisplay display,
            boolean top,
            boolean bottom,
            boolean left,
            boolean right) {
        this.enabled = enabled;
        this.size = size;
        this.color = color;
        this.style = style;
        this.space = space;
        this.display = display;
        this.top = top;
        this.bottom = bottom;
        this.left = left;
        this.right = right;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getSize() {
        return size;
    }

    public String getColor() {
        return color;
    }

    public BorderStyle getStyle() {
        return style;
    }

    public int getSpace() {
        return space;
    }

    public BorderDisplay getDisplay() {
        return display;
    }

    public boolean isTop() {
        return top;
    }

    public boolean isBottom() {
        return bottom;
    }

    public boolean isLeft() {
        return left;
    }

    public boolean isRight() {
        return right;
    }
}
