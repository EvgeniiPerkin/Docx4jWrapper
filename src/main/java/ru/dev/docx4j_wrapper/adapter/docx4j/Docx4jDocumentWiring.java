package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.Objects;
import java.util.Set;

import ru.dev.docx4j_wrapper.core.DocumentContext;

/**
 * Централизованная сборка applier'ов документа.
 *
 * <p>Создаёт один раз на документ общие экземпляры фабрики
 * inline-изображений (счётчик id), applier'а нумерации и
 * {@link Docx4jContentApplier}, которые используются и для основного
 * содержимого, и для содержимого колонтитулов. Рекомендуемый способ
 * сборки applier'ов для {@code DocumentBuilder}.</p>
 */
public final class Docx4jDocumentWiring {

    private final Docx4jContentApplier contentApplier;
    private final Docx4jSectionApplier sectionApplier;

    public Docx4jDocumentWiring(
            DocumentContext context,
            Set<String> registeredStyleIds) {

        Objects.requireNonNull(
            context, "DocumentContext must not be null");

        Docx4jNumberingApplier numberingApplier =
                new Docx4jNumberingApplier(context);
        Docx4jInlineImageFactory imageFactory =
                new Docx4jInlineImageFactory(context);

        Docx4jStyleApplier styleApplier = new Docx4jStyleApplier();
        Docx4jHyperlinkFactory hyperlinkFactory =
                new Docx4jHyperlinkFactory(context, styleApplier);

        Docx4jParagraphApplier paragraphApplier =
                new Docx4jParagraphApplier(
                        numberingApplier, registeredStyleIds, imageFactory,
                        hyperlinkFactory);
        Docx4jTableApplier tableApplier =
                new Docx4jTableApplier(paragraphApplier);

        this.contentApplier = new Docx4jContentApplier(
                paragraphApplier, tableApplier,
                new Docx4jImageApplier(imageFactory));

        this.sectionApplier = new Docx4jSectionApplier(
                new Docx4jPageLayoutApplier(),
                new Docx4jBorderApplier(),
                contentApplier);
    }

    /**
     * Content-applier для основного содержимого документа.
     */
    public Docx4jContentApplier contentApplier() {
        return contentApplier;
    }

    /**
     * Applier секций; колонтитулы применяются тем же
     * {@link #contentApplier()}, что и содержимое документа.
     */
    public Docx4jSectionApplier sectionApplier() {
        return sectionApplier;
    }
}