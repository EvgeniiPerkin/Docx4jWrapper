package ru.dev.docx4j_wrapper.content;

import java.util.List;

public class HeaderContent {
    private final List<ContentBlock> blocks;

    public HeaderContent(List<ContentBlock> blocks) {
        this.blocks = blocks;
    }

    public List<ContentBlock> getBlocks() {
        return blocks;
    }
}
