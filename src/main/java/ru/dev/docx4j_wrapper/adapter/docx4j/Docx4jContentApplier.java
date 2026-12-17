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
/**
 * Диспетчер: блок содержимого модели → wml-объект ({@code P}, {@code Tbl}).
 *
 * <p>Один экземпляр на {@code DocumentContext}: общие фабрики изображений
 * и гиперссылок, applier'ы абзацев и таблиц.</p>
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

    /**
     * Legacy-путь без контекста документа.
     *
     * <p>Ограничения:</p>
     * <ul>
     *   <li>проверка ссылок на стили отключена
     *       ({@code registeredStyleIds == null}): ссылка на
     *       несуществующий стиль не обнаружится и может привести к
     *       некорректному DOCX;</li>
     *   <li>изображения не поддерживаются: {@link ImageContent} бросает
     *       {@link IllegalStateException};</li>
     *   <li>нумерация не применяется: абзацы с нумерацией потеряют её.</li>
     * </ul>
     *
     * @deprecated используйте конструкторы с {@link DocumentContext}
     *         или сборку через {@link Docx4jDocumentWiring}; конструктор
     *         оставлен только для обратной совместимости.
     */
    @Deprecated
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
        Docx4jStyleApplier styleApplier = new Docx4jStyleApplier();
        Docx4jHyperlinkFactory hyperlinkFactory =
                new Docx4jHyperlinkFactory(context, styleApplier);
        this.paragraphApplier = new Docx4jParagraphApplier(
                numberingApplier, registeredStyleIds, imageFactory,
                hyperlinkFactory);
        // Таблицы применяем абзацами, которые тоже знают реестр стилей,
        // иначе абзац в ячейке со ссылкой на стиль падает с ошибкой.
        this.tableApplier = new Docx4jTableApplier(
                new Docx4jParagraphApplier(
                        numberingApplier, registeredStyleIds, imageFactory,
                        hyperlinkFactory));
        this.imageApplier = new Docx4jImageApplier(imageFactory);
    }

    public Docx4jContentApplier(
            Docx4jParagraphApplier paragraphApplier,
            Docx4jTableApplier tableApplier) {
        this(paragraphApplier, tableApplier, null);
    }

    /**
     * Создаёт applier с готовыми экземплярами абзацев, таблиц и
     * изображений; используется {@link Docx4jDocumentWiring} для
     * разделения общего состояния (счётчики id, реестр нумерации)
     * между содержимым документа и колонтитулами.
     */
    Docx4jContentApplier(
            Docx4jParagraphApplier paragraphApplier,
            Docx4jTableApplier tableApplier,
            Docx4jImageApplier imageApplier) {
        this.paragraphApplier = Objects.requireNonNull(
            paragraphApplier, "ParagraphApplier must not be null");
        this.tableApplier = Objects.requireNonNull(
            tableApplier, "TableApplier must not be null");
        this.imageApplier = imageApplier;
    }

    public Object apply(ContentBlock content) {
        return apply(content, null);
    }

    /**
     * Применяет блок; {@code targetPart} — владелец relationship для
     * изображений (например {@code HeaderPart} при наполнении
     * колонтитула); {@code null} — MainDocumentPart.
     */
    public Object apply(
            ContentBlock content,
            org.docx4j.openpackaging.parts.Part targetPart) {
        if (content instanceof TableContent) {
            return tableApplier.apply((TableContent) content);
        }
        
        if (content instanceof ParagraphContent) {
            return paragraphApplier.apply(
                    (ParagraphContent) content, targetPart);
        }

        if (content instanceof ImageContent) {
            if (imageApplier == null) {
                throw new IllegalStateException(
                        "ImageContent requires Docx4jContentApplier "
                        + "created with DocumentContext");
            }
            return imageApplier.apply((ImageContent) content, targetPart);
        }

        throw new IllegalArgumentException(
            "Unsupported content block: "
            + content.getClass().getName());
    }
}
