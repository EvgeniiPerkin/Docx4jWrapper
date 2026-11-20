package ru.dev.docx4j_wrapper.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.ParagraphSettings;

public class ParagraphContent implements ContentBlock {
    
    private final List<TextRun> runs;
    private final ParagraphSettings settings;

    public ParagraphContent(
            List<TextRun> runs,
            ParagraphSettings settings) {

        Objects.requireNonNull(runs, "Runs must not be null");

        this.runs = Collections.unmodifiableList(new ArrayList<>(runs));

        this.settings = settings;
    }

    public List<TextRun> getRuns() {
        return runs;
    }

    public ParagraphSettings getSettings() {
        return settings;
    }
}
