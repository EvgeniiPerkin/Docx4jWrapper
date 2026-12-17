package ru.dev.docx4j_wrapper.adapter.docx4j;

import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.settings.PageSettings;

/**
 * Интерфейс применения настроек страницы к документу.
 */
public interface PageLayoutApplier {
    void apply(
        PageSettings settings,
        DocumentContext context
    );
}
