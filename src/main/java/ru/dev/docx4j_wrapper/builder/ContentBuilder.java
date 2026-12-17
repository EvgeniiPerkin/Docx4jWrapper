package ru.dev.docx4j_wrapper.builder;

import java.util.Objects;

import org.docx4j.wml.Body;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jContentApplier;
import ru.dev.docx4j_wrapper.content.ContentBlock;
import ru.dev.docx4j_wrapper.core.DocumentContext;

/**
 * Флюентный билдер вставки блоков содержимого в тело документа.
 *
 * <p>Вставляет {@link ContentBlock}-блоки в {@code Body} до {@code w:sectPr}
 * через {@code Docx4jContentApplier}.</p>
 */
public final class ContentBuilder {

    private final DocumentContext context;
    private final Docx4jContentApplier contentApplier;

    public ContentBuilder(DocumentContext context) {
        this(context, (java.util.Set<String>) null);
    }

    public ContentBuilder(DocumentContext context, java.util.Set<String> registeredStyleIds) {
        this(context, new Docx4jContentApplier(context, registeredStyleIds));
    }

    public ContentBuilder(
            DocumentContext context,
            Docx4jContentApplier contentApplier) {

        this.context = Objects.requireNonNull(context, "DocumentContext must not be null");
        this.contentApplier = Objects.requireNonNull(contentApplier, "ContentApplier must not be null");
    }

    public ContentBuilder add(ContentBlock content) {
        Object docx4jElement = contentApplier.apply(content);

        Body body = context.getMainDocumentPart()
            .getJaxbElement()
            .getBody();

        int insertionIndex = getInsertionIndex(body);

        body.getContent().add(insertionIndex, docx4jElement);

        return this;
    }

    private int getInsertionIndex(Body body) {

        for (int i = body.getContent().size() - 1; i >= 0; i--) {

            Object element = body.getContent().get(i);

            if (element instanceof org.docx4j.wml.P) {

                org.docx4j.wml.P paragraph = (org.docx4j.wml.P) element;

                if (paragraph.getPPr() != null && paragraph.getPPr().getSectPr() != null) {
                    return i;
                }
            }
        }

        return body.getContent().size();
    }
}
