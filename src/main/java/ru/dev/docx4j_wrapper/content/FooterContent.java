package ru.dev.docx4j_wrapper.content;

import java.util.List;

/**
 * Содержимое подвала: список блоков.
 *
 * <p>Все списки — {@code unmodifiableList}, {@code null}-элементы
 * запрещены.</p>
 */
public class FooterContent {
    private final List<ContentBlock> blocks;

    public FooterContent(List<ContentBlock> blocks) {
        this.blocks = blocks;
    }

    public List<ContentBlock> getBlocks() {
        return blocks;
    }
}
