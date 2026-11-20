package ru.dev.docx4j_wrapper.content;

import java.util.List;

/**
 * FooterContent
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
