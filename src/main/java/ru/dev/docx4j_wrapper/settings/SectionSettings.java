package ru.dev.docx4j_wrapper.settings;

import ru.dev.docx4j_wrapper.content.HeaderFooterContent;
import ru.dev.docx4j_wrapper.settings.enums.SectionBreak;

/*
SectionSettings section2 = new SectionSettings(
    "section-2",
    "Основная часть",
    SectionBreak.NEXT_PAGE,
    2,
    mainPageSettings
);
 */
/**
 * Настройки секции документа.
 *
 * <p>Идентификатор (уникальный, непустой), имя, разрыв секции,
 * последовательный {@code order}, настройки страницы и колонтитулы.</p>
 */
public class SectionSettings {

    private final String id;
    private final String name;
    private final SectionBreak sectionBreak;
    private final int order;
    private final PageSettings pageSettings;
    private final HeaderFooterContent headerFooterContent;
    
    public SectionSettings(
            String id,
            String name,
            SectionBreak sectionBreak,
            int order,
            PageSettings pageSettings) {

        this(id, name, sectionBreak, order, pageSettings, null);
    }
    
    public SectionSettings(
            String id,
            String name,
            SectionBreak sectionBreak,
            int order,
            PageSettings pageSettings,
            HeaderFooterContent headerFooterContent) {
        this.id = id;
        this.name = name;
        this.sectionBreak = sectionBreak;
        this.order = order;
        this.pageSettings = pageSettings;
        this.headerFooterContent = headerFooterContent;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public SectionBreak getSectionBreak() {
        return sectionBreak;
    }

    public int getOrder() {
        return order;
    }

    public PageSettings getPageSettings() {
        return pageSettings;
    }

    public HeaderFooterContent getHeaderFooterContent() {
        return headerFooterContent;
    }
}
