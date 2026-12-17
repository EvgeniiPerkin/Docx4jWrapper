package ru.dev.docx4j_wrapper.core;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.exceptions.InvalidFormatException;

/**
 * Статические фабрики документов: {@code create()} — новый пакет,
 * {@code from(WordprocessingMLPackage)} — существующий.
 */
public final class DocumentFactory {

    private DocumentFactory() {}

    public static DocumentContext create() 
            throws InvalidFormatException {

        WordprocessingMLPackage wordPackage =
                WordprocessingMLPackage.createPackage();

        return new DocumentContext(wordPackage);
    }
    
    public static DocumentContext from(WordprocessingMLPackage wordPackage) {
        return new DocumentContext(wordPackage);
    }
}
