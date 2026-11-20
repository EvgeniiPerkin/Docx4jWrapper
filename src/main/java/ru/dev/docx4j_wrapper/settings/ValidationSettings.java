package ru.dev.docx4j_wrapper.settings;

import ru.dev.docx4j_wrapper.settings.enums.ValidationMode;

public class ValidationSettings {

    private final ValidationMode mode;
    private final boolean validatePageSize;
    private final boolean validateMargins;
    private final boolean validateSections;
    private final boolean validateBorders;

    public ValidationSettings(
            ValidationMode mode,
            boolean validatePageSize,
            boolean validateMargins,
            boolean validateSections,
            boolean validateBorders) {
        this.mode = mode;
        this.validatePageSize = validatePageSize;
        this.validateMargins = validateMargins;
        this.validateSections = validateSections;
        this.validateBorders = validateBorders;
    }
    
    public ValidationMode getMode() {
        return mode;
    }
    public boolean isValidatePageSize() {
        return validatePageSize;
    }
    public boolean isValidateMargins() {
        return validateMargins;
    }
    public boolean isValidateSections() {
        return validateSections;
    }
    public boolean isValidateBorders() {
        return validateBorders;
    }    
}
