package ru.dev.docx4j_wrapper.content;

import ru.dev.docx4j_wrapper.settings.TextStyle;

/**
 * Элемент содержимого абзаца — поле номера страницы ({@code PAGE}).
 *
 * <p>При применении преобразуется в поле Word вида
 * {@code w:fldChar(BEGIN)} → {@code w:instrText(" PAGE ")} →
 * {@code w:fldChar(SEPARATE)} → {@code w:t(кэшированное значение)} →
 * {@code w:fldChar(END)}. Отображаемое значение вычисляется текстовым
 * процессором при открытии или печати документа.</p>
 *
 * <p>В отличие от {@link TextRun}, элемент не хранит текст: номер
 * подставляется процессором автоматически, поэтому один и тот же абзац
 * показывает разные номера на разных страницах.</p>
 */
public class PageNumberRun implements ParagraphContentElement {

    private final TextStyle style;

    /**
     * @param style индивидуальное форматирование текста поля;
     *              {@code null} — «не задано» (наследуется от стилей
     *              документа и темы)
     */
    public PageNumberRun(TextStyle style) {
        this.style = style;
    }

    public TextStyle getStyle() {
        return style;
    }
}