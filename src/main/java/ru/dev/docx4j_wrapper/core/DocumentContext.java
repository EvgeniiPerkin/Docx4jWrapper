package ru.dev.docx4j_wrapper.core;

import java.util.Objects;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;

/**
 * Неизменяемый контейнер документа {@code WordprocessingMLPackage}.
 *
 * <p>Создаётся только через {@link DocumentFactory}. Даёт доступ к
 * {@code WordprocessingMLPackage} и {@code MainDocumentPart} документа.</p>
 */
public final class DocumentContext {
    
    private final WordprocessingMLPackage wordPackage;

    DocumentContext(WordprocessingMLPackage wordPackage) {
        this.wordPackage = Objects.requireNonNull(
            wordPackage,
            "WordprocessingMLPackage must not be null"
        );
    }

    public WordprocessingMLPackage getWordPackage() {
        return wordPackage;
    }

    public MainDocumentPart getMainDocumentPart() {
        return wordPackage.getMainDocumentPart();
    }
}
