package ru.dev.docx4j_wrapper.content;

import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.TextStyle;

/**
 * Текстовый фрагмент абзаца: текст и необязательное символьное
 * форматирование.
 *
 * <p>{@code null}-стиль = «без индивидуального форматирования».</p>
 */
public class TextRun implements ParagraphContentElement {

    private final String text;
    private final TextStyle style;

    public TextRun(String text, TextStyle style) {
        this.text = Objects.requireNonNull(text, "Text must not be null");
        this.style = style;
    }

    public String getText() {
        return text;
    }

    public TextStyle getStyle() {
        return style;
    }
}
