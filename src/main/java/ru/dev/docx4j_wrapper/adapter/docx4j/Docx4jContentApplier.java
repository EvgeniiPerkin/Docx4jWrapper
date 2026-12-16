package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.Objects;

import ru.dev.docx4j_wrapper.content.ContentBlock;
import ru.dev.docx4j_wrapper.content.ImageContent;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;

/*
Object временный вариант, который не рекомендуестя оставлять в финальной архитектуре. 
Лучше сначала определить типы блоков и механизм добавления, 
а затем выбрать строгую типизацию.
*/
public final class Docx4jContentApplier {
    
    private final Docx4jParagraphApplier paragraphApplier;
    private final Docx4jTableApplier tableApplier;

    /**
     * Applier изображений; создаётся один раз на DocumentContext
     * (счётчик id уникален в пределах экземпляра).
     * {@code null}, если applier создан без контекста.
     */
    private final Docx4jImageApplier imageApplier;

    public Docx4jContentApplier() {
        this(new Docx4jParagraphApplier(), new Docx4jTableApplier());
    }

    public Docx4jContentApplier(DocumentContext context) {
        this(context, null);
    }

    public Docx4jContentApplier(
            DocumentContext context,
            java.util.Set<String> registeredStyleIds) {
        Objects.requireNonNull(context, "DocumentContext must not be null");
        Docx4jNumberingApplier numberingApplier =
                new Docx4jNumberingApplier(context);
        // Общая фабрика: счётчик id уникален для всего документа,
        // включая изображения внутри абзацев.
        Docx4jInlineImageFactory imageFactory =
                new Docx4jInlineImageFactory(context);
        this.paragraphApplier = new Docx4jParagraphApplier(
                numberingApplier, registeredStyleIds, imageFactory);
        // Таблицы применяем абзацами, которые тоже знают реестр стилей,
        // иначе абзац в ячейке со ссылкой на стиль падает с ошибкой.
        this.tableApplier = new Docx4jTableApplier(
                new Docx4jParagraphApplier(
                        numberingApplier, registeredStyleIds, imageFactory));
        this.imageApplier = new Docx4jImageApplier(imageFactory);
    }

    public Docx4jContentApplier(
            Docx4jParagraphApplier paragraphApplier,
            Docx4jTableApplier tableApplier) {
        this.paragraphApplier = Objects.requireNonNull(
            paragraphApplier, "ParagraphApplier must not be null");
        this.tableApplier = Objects.requireNonNull(
            tableApplier, "TableApplier must not be null");
        this.imageApplier = null;
    }

    public Object apply(ContentBlock content) {
        if (content instanceof TableContent) {
            return tableApplier.apply((TableContent) content);
        }
        
        if (content instanceof ParagraphContent) {
            return paragraphApplier.apply((ParagraphContent) content);
        }

        if (content instanceof ImageContent) {
            if (imageApplier == null) {
                throw new IllegalStateException(
                        "ImageContent requires Docx4jContentApplier "
                        + "created with DocumentContext");
            }
            return imageApplier.apply((ImageContent) content);
        }

        throw new IllegalArgumentException(
            "Unsupported content block: "
            + content.getClass().getName());
    }
}
