package ru.dev.docx4j_wrapper.builder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jSectionApplier;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.settings.SectionSettings;

public final class DocumentBuilder {

    private final DocumentContext context;
    private final Docx4jSectionApplier sectionApplier;
    private ContentBuilder contentBuilder;

    private final List<SectionSettings> sections = new ArrayList<>();
    private final Set<String> sectionIds = new HashSet<>();

    public DocumentBuilder(DocumentContext context) {
        this(context, new Docx4jSectionApplier());
    }

    public DocumentBuilder(
            DocumentContext context,
            Docx4jSectionApplier sectionApplier) {

        this.context = Objects.requireNonNull(
                context, "DocumentContext must not be null");

        this.sectionApplier = Objects.requireNonNull(
                sectionApplier, "Docx4jSectionApplier must not be null");
    }

    public ContentBuilder content() {
        if (contentBuilder == null) {
            contentBuilder = new ContentBuilder(context);
        }
        return contentBuilder;
    }
    
    public SectionBuilder section() {
        return new SectionBuilder(this);
    }

    void addSection(SectionSettings settings) {

        Objects.requireNonNull(settings, "SectionSettings must not be null");

        String id = Objects.requireNonNull(
                settings.getId(), "Section id must not be null");

        if (id.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Section id must not be empty");
        }

        if (sectionIds.contains(id)) {
            throw new IllegalArgumentException(
                    "Section with id '" + id + "' already exists");
        }

        int expectedOrder = sections.size() + 1;

        if (settings.getOrder() != expectedOrder) {
            throw new IllegalArgumentException(
                    "Invalid section order. Expected: " + expectedOrder
                    + ", actual: " + settings.getOrder());
        }

        if (sections.isEmpty()) {
            sectionApplier.applyFirstSection(settings, context);
        } else {
            sectionApplier.addSection(settings, context);
        }

        sections.add(settings);
        sectionIds.add(id);
    }

    public DocumentContext getContext() {
        return context;
    }

    public List<SectionSettings> getSections() {
        return Collections.unmodifiableList(sections);
    }
}
