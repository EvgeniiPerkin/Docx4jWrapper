package ru.dev.docx4j_wrapper.validation;

import java.util.List;

public class LayoutValidator {

    private boolean valid;

    private List<String> errors;

    private List<String> warnings;

    public boolean isValid() {
        return valid;
    }

    public List<String> getErrors() {
        return errors;
    }

    public List<String> getWarnings() {
        return warnings;
    }
}
