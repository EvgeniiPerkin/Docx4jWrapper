package ru.dev.docx4j_wrapper.content;

import ru.dev.docx4j_wrapper.settings.TextStyle;

/**
 * Элемент содержимого абзаца — символ табуляции ({@code w:r > w:tab}).
 *
 * <p>При применении преобразуется в run {@code w:r} с единственным
 * дочерним элементом {@code w:tab}: текст абзаца сдвигается к
 * ближайшему табулятору из {@code w:tabs} настроек абзаца.</p>
 *
 * <p>От {@link TextRun} отличается тем, что не содержит текста:
 * отображаемое содержимое символа табуляции задаётся позицией
 * табулятора и выравниванием. Индивидуальное форматирование
 * (например, подчёркивание) применяется к {@code w:rPr} run'а —
 * подчёркнутый tab-run даёт сплошную линию до табулятора.</p>
 */
public class TabRun implements ParagraphContentElement {

    private final TextStyle style;

    /**
     * Создаёт элемент табуляции без индивидуального форматирования.
     */
    public TabRun() {
        this(null);
    }

    /**
     * @param style индивидуальное форматирование run'а;
     *              {@code null} — «не задано» (наследовать по умолчанию)
     */
    public TabRun(TextStyle style) {
        this.style = style;
    }

    /**
     * @return индивидуальное форматирование;
     *         {@code null} — «не задано»
     */
    public TextStyle getStyle() {
        return style;
    }
}