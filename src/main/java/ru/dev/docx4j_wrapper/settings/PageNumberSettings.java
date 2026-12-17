package ru.dev.docx4j_wrapper.settings;

import ru.dev.docx4j_wrapper.settings.enums.PageNumberFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberPosition;

/**
 * Настройки нумерации страниц.
 *
 * <p>Включение, начальный номер, формат и позиция отображения
 * (колонтитул/подвал, левый/центр/правый).</p>
 */
public class PageNumberSettings {
    
    private final boolean enabled;
    private final int startFrom;
    private final PageNumberFormat format;
    private final PageNumberPosition position;

    public PageNumberSettings(
            boolean enabled,
            int startFrom,
            PageNumberFormat format,
            PageNumberPosition position) {
        this.enabled = enabled;
        this.startFrom = startFrom;
        this.format = format;
        this.position = position;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getStartFrom() {
        return startFrom;
    }

    public PageNumberFormat getFormat() {
        return format;
    }

    public PageNumberPosition getPosition() {
        return position;
    }
}
