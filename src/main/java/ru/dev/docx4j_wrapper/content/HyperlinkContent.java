package ru.dev.docx4j_wrapper.content;

import java.net.URI;
import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.TextStyle;

/**
 * Элемент содержимого абзаца — гиперссылка на внешний сайт.
 *
 * <p>Неизменяемая модель: при применении преобразуется в
 * {@code w:hyperlink} с внешним relationship типа HYPERLINK
 * ({@code TargetMode.EXTERNAL}). Текст ссылки хранится в модели,
 * поэтому замена плейсхолдеров внутри {@code w:hyperlink} работает
 * штатно.</p>
 *
 * <p>Поля:</p>
 * <ul>
 *   <li>{@code text} — отображаемый текст ссылки; пустая строка
 *       допускается (пустой текст — не ошибка модели);</li>
 *   <li>{@code uri} — абсолютный http/https-адрес; проверяется
 *       в конструкторе;</li>
 *   <li>{@code style} — индивидуальное форматирование текста ссылки;
 *       {@code null} = «не задано» (без явного оформления).</li>
 * </ul>
 */
public final class HyperlinkContent implements ParagraphContentElement {

    private final String text;
    private final URI uri;
    private final TextStyle style;

    /**
     * Создаёт модель гиперссылки.
     *
     * @param text  отображаемый текст ссылки; {@code null} не допускается,
     *              пустая строка допустима
     * @param uri   абсолютный http/https-адрес; схема проверяется без
     *              учёта регистра, host должен быть непустым
     * @param style индивидуальное форматирование текста ссылки;
     *              {@code null} = «не задано»
     * @throws NullPointerException     если {@code text} или {@code uri} —
     *                                  {@code null}
     * @throws IllegalArgumentException если {@code uri} относительный,
     *                                  схема не http/https или host пуст
     */
    public HyperlinkContent(String text, URI uri, TextStyle style) {
        Objects.requireNonNull(text, "Text must not be null");
        Objects.requireNonNull(uri, "Uri must not be null");

        if (!uri.isAbsolute()) {
            throw new IllegalArgumentException(
                    "URI must be absolute: " + uri);
        }

        String scheme = uri.getScheme();
        if (scheme == null
                || (!"http".equalsIgnoreCase(scheme)
                        && !"https".equalsIgnoreCase(scheme))) {
            throw new IllegalArgumentException(
                    "URI scheme must be http or https: " + uri);
        }

        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            throw new IllegalArgumentException(
                    "URI host must not be empty: " + uri);
        }

        this.text = text;
        this.uri = uri;
        this.style = style;
    }

    /**
     * Возвращает отображаемый текст ссылки.
     *
     * @return текст ссылки; может быть пустой строкой
     */
    public String getText() {
        return text;
    }

    /**
     * Возвращает адрес гиперссылки.
     *
     * @return абсолютный http/https URI
     */
    public URI getUri() {
        return uri;
    }

    /**
     * Возвращает индивидуальное форматирование текста ссылки.
     *
     * @return форматирование; {@code null}, если не задано
     */
    public TextStyle getStyle() {
        return style;
    }
}