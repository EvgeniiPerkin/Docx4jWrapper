package ru.dev.docx4j_wrapper.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.content.ContentBlock;
import ru.dev.docx4j_wrapper.content.FooterContent;

/**
 * Fluent-билдер содержимого колонтитульного поля (подвала).
 *
 * <p>Собирает список блоков {@link ContentBlock} и превращает их в
 * {@link FooterContent}. Блоки добавляются в порядке вызова {@code add}.</p>
 *
 * <p>Пример:</p>
 * <pre>{@code
 * FooterContent footer = new FooterBuilder()
 *         .add(paragraph)
 *         .build();
 * }</pre>
 */
public final class FooterBuilder {

    private final List<ContentBlock> blocks = new ArrayList<>();

    public FooterBuilder add(ContentBlock block) {
        Objects.requireNonNull(block, "ContentBlock must not be null");
        blocks.add(block);
        return this;
    }

    public FooterContent build() {
        return new FooterContent(blocks);
    }
}
