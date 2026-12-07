package ru.dev.docx4j_wrapper.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.content.ContentBlock;
import ru.dev.docx4j_wrapper.content.HeaderContent;

/**
 * Fluent-билдер содержимого колонтитула.
 *
 * <p>Собирает список блоков {@link ContentBlock} и превращает их в
 * {@link HeaderContent}. Блоки добавляются в порядке вызова {@code add}.</p>
 *
 * <p>Пример:</p>
 * <pre>{@code
 * HeaderContent header = new HeaderBuilder()
 *         .add(paragraph)
 *         .add(table)
 *         .build();
 * }</pre>
 */
public final class HeaderBuilder {

    private final List<ContentBlock> blocks = new ArrayList<>();

    public HeaderBuilder add(ContentBlock block) {
        Objects.requireNonNull(block, "ContentBlock must not be null");
        blocks.add(block);
        return this;
    }

    public HeaderContent build() {
        return new HeaderContent(blocks);
    }
}
