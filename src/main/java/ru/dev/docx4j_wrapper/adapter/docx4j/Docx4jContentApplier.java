package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.Objects;

import ru.dev.docx4j_wrapper.content.ContentBlock;
import ru.dev.docx4j_wrapper.content.ParagraphContent;

/*
Object временный вариант, который не рекомендуестя оставлять в финальной архитектуре. 
Лучше сначала определить типы блоков и механизм добавления, 
а затем выбрать строгую типизацию.
*/
public final class Docx4jContentApplier {
    
    private final Docx4jParagraphApplier paragraphApplier;

    public Docx4jContentApplier() {
        this(new Docx4jParagraphApplier());
    }

    public Docx4jContentApplier(Docx4jParagraphApplier paragraphApplier) {
        this.paragraphApplier = Objects.requireNonNull(paragraphApplier);
    }

    public Object apply(ContentBlock content) {
        if (content instanceof ParagraphContent) {
            return paragraphApplier.apply((ParagraphContent) content);
        }

        throw new IllegalArgumentException(
            "Unsupported content block: "
            + content.getClass().getName());
    }
}
