package ru.dev.docx4j_wrapper.builder;

import java.util.Objects;

import ru.dev.docx4j_wrapper.content.HeaderFooterContent;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.SectionSettings;
import ru.dev.docx4j_wrapper.settings.enums.SectionBreak;

/**
 * Флюентный билдер секции {@code SectionSettings}.
 *
 * <p>Идентификатор, имя, разрыв секции, настройки страницы и
 * колонтитулы; применяет результат в {@link DocumentBuilder}.</p>
 */
public final class SectionBuilder {
    private final DocumentBuilder documentBuilder;

    private String id;
    private String name;
    private SectionBreak sectionBreak = SectionBreak.NEXT_PAGE;
    private PageSettings pageSettings;
    private HeaderFooterContent headerFooterContent;

    SectionBuilder(DocumentBuilder documentBuilder) {
        this.documentBuilder = Objects.requireNonNull(
                documentBuilder, "DocumentBuilder must not be null");
    }

    public SectionBuilder id(String id) {
        this.id = id;
        return this;
    }

    public SectionBuilder name(String name) {
        this.name = name;
        return this;
    }

    public SectionBuilder sectionBreak(SectionBreak sectionBreak) {
        this.sectionBreak = Objects.requireNonNull(
                sectionBreak, "SectionBreak must not be null");
        return this;
    }

    public SectionBuilder pageSettings(PageSettings pageSettings) {
        this.pageSettings = Objects.requireNonNull(
                pageSettings, "PageSettings must not be null");
        return this;
    }

    /**
     * Задаёт набор колонтитулов и колонтитульных полей для секции.
     *
     * <p>Независимые варианты (FIRST/DEFAULT/EVEN) определяются
     * содержимым {@link HeaderFooterContent}. Если вариант не задан
     * ({@code null}), соответствующий колонтитул не создаётся.</p>
     */
    public SectionBuilder headerFooter(HeaderFooterContent content) {
        this.headerFooterContent = Objects.requireNonNull(
                content, "HeaderFooterContent must not be null");
        return this;
    }

    public void apply() {

        if (id == null || id.trim().isEmpty()) {
            throw new IllegalStateException(
                    "Section id must be specified");
        }

        if (pageSettings == null) {
            throw new IllegalStateException(
                    "PageSettings must be specified");
        }

        int order = documentBuilder.getSections().size() + 1;

        SectionSettings settings = new SectionSettings(
                id,
                name,
                sectionBreak,
                order,
                pageSettings,
                headerFooterContent
        );

        documentBuilder.addSection(settings);
    }
}
