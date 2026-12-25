package ru.dev.docx4j_wrapper.content.markup;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.SpecialCharacter;
import ru.dev.docx4j_wrapper.settings.enums.TextVerticalAlignment;

/**
 * Разбор строкового представления текстовой разметки.
 *
 * <p>Преобразует строку с разметкой в упорядоченный список текстовых
 * фрагментов {@link TextRun}. Класс работает только с моделями проекта
 * и не зависит от docx4j: применение стилей к OOXML выполняется в
 * (адаптерами или билдерами).</p>
 *
 * <h2>Синтаксис</h2>
 *
 * <table>
 * <caption>Поддерживаемые конструкции</caption>
 * <tr><th>Разметка</th><th>Значение</th></tr>
 * <tr><td>{@code {+b}…{/b}}</td><td>полужирный</td></tr>
 * <tr><td>{@code {+i}…{/i}}</td><td>курсив</td></tr>
 * <tr><td>{@code {+u}…{/u}}</td><td>подчёркнутый</td></tr>
 * <tr><td>{@code {+s}…{/s}}</td><td>зачёркнутый</td></tr>
 * <tr><td>{@code {+sub}…{/sub}}</td><td>нижний индекс</td></tr>
 * <tr><td>{@code {+sup}…{/sup}}</td><td>верхний индекс</td></tr>
 * <tr><td>{@code {+color=RRGGBB}…{/color}}</td><td>цвет текста</td></tr>
 * <tr><td>{@code {+size=NN}…{/size}}</td><td>размер шрифта (пункты)</td></tr>
 * <tr><td>{@code {nbsp}}, {@code {nbhyph}}, {@code {mdash}}, {@code {ndash}},
 *     {@code {ensp}}, {@code {emsp}}, {@code {thinsp}}</td>
 *     <td>специальные символы (именованные ключи)</td></tr>
 * <tr><td>{@code {u+XXXX}}</td>
 *     <td>юникод-символ по code point: 1–6 HEX-цифр
 *     (например, {@code {u+00AD}} — мягкий перенос, {@code {u+1F600}} —
 *     символ вне BMP)</td></tr>
 * <tr><td>{@code {{}} и {}}}</td><td>литеральные {@code &#123;} и {@code &#125;}</td></tr>
 * </table>
 *
 * <h2>Вложенность</h2>
 *
 * <p>Теги могут вкладываться: {@code {+b}жирный и {+i}курсив{/i} снова
 * жирный{/b}}. Стиль каждого фрагмента — объединение стилей всех
 * открытых на момент фрагмента тегов. Закрытие тега должно соответствовать
 * вершине стека открытых тегов: перекрёстное закрытие
 * ({@code {+b}{+i}…{/b}{/i}}) — ошибка.</p>
 *
 * <h2>Ошибки</h2>
 *
 * <p>Все ошибки — {@link IllegalArgumentException}: незакрытый тег,
 * неизвестный тег, закрывающий тег без открывающего (или не по вершине
 * стека), неверный цвет или размер, неизвестная конструкция в фигурных
 * скобках. Молчаливое игнорирование неизвестной разметки не
 * предусмотрено.</p>
 *
 * <h2>Юникод-escape {u+XXXX}</h2>
 *
 * <p>Конструкция {@code {u+XXXX}} (префикс {@code u+} или {@code U+},
 * 1–6 шестнадцатеричных цифр) вставляет символ по code point —
 * любой печатный символ Юникода, включая не входящий в
 * {@link SpecialCharacter} (мягкий перенос U+00AD, ZWSP U+200B и т.п.).
 * Допустимый диапазон — {@code 0x20–0x10FFFF}: управляющие символы
 * и суррогаты отклоняются. Именованные ключи остаются предпочтительным
 * путём для часто используемых символов; {@code {u+…}} — escape для
 * редких.</p>
 */
public final class TextMarkupParser {

    private static final Map<String, SpecialCharacter> SPECIALS = Map.of(
            "nbsp", SpecialCharacter.NON_BREAKING_SPACE,
            "nbhyph", SpecialCharacter.NON_BREAKING_HYPHEN,
            "mdash", SpecialCharacter.EM_DASH,
            "ndash", SpecialCharacter.EN_DASH,
            "ensp", SpecialCharacter.EN_SPACE,
            "emsp", SpecialCharacter.EM_SPACE,
            "thinsp", SpecialCharacter.THIN_SPACE);

    /**
     * Разбирает строку с разметкой.
     *
     * <p>Пустая строка возвращает пустой список. Непустой текст без
     * разметки — один {@link TextRun} со стилем {@code null}.
     * Соседние фрагменты не объединяются: границы форматирования
     * соответствуют границам разметки.</p>
     *
     * @param markup строка с разметкой; {@code null} — ошибка
     * @return неизменяемый список текстовых фрагментов
     * @throws NullPointerException      если {@code markup} — {@code null}
     * @throws IllegalArgumentException  при lỗiе разметки
     */
    public List<TextRun> parse(String markup) {
        Objects.requireNonNull(markup, "Markup must not be null");

        List<TextRun> result = new ArrayList<>();
        Deque<String> openTags = new ArrayDeque<>();
        Deque<TextStyle> styles = new ArrayDeque<>();
        StringBuilder text = new StringBuilder();
        TextStyle current = null;

        int i = 0;
        int length = markup.length();
        while (i < length) {
            char c = markup.charAt(i);

            if (c == '{') {
                if (i + 1 < length && markup.charAt(i + 1) == '{') {
                    text.append('{');
                    i += 2;
                    continue;
                }

                if (i + 1 < length && markup.charAt(i + 1) == '}') {
                    text.append('}');
                    i += 2;
                    continue;
                }

                // Конструкция в фигурных скобках: считываем до '}'.
                int close = markup.indexOf('}', i);
                if (close < 0) {
                    throw new IllegalArgumentException(
                            "Незакрытая фигурная скобка в позиции " + i);
                }
                String body = markup.substring(i + 1, close);

                if (body.startsWith("+")) {
                    flush(result, text, current);
                    String name = body.substring(1);
                    TextStyle style = parseOpenTag(name, i);
                    openTags.push(currentTagName(name));
                    styles.push(style);
                    current = mergeAll(styles);
                } else if (body.startsWith("/")) {
                    flush(result, text, current);
                    String name = body.substring(1);
                    if (openTags.isEmpty()) {
                        throw new IllegalArgumentException(
                                "Закрывающий тег {" + body + "} без "
                                        + "открывающего, позиция " + i);
                    }
                    String top = openTags.peek();
                    if (!top.equals(name)) {
                        throw new IllegalArgumentException(
                                "Закрытие {" + body + "} не соответствует "
                                        + "вершине стека {" + top + "},"
                                        + " позиция " + i);
                    }
                    openTags.pop();
                    styles.pop();
                    current = mergeAll(styles);
                } else if (body.startsWith("u+") || body.startsWith("U+")) {
                    int codePoint = parseUnicodeEscape(body, i);
                    flush(result, text, current);
                    result.add(new TextRun(
                            new String(Character.toChars(codePoint)), null));
                } else {
                    SpecialCharacter special = SPECIALS.get(body);
                    if (special == null) {
                        throw new IllegalArgumentException(
                                "Неизвестная конструкция {" + body
                                        + "}, позиция " + i);
                    }
                    flush(result, text, current);
                    result.add(new TextRun(
                            new String(Character.toChars(special.getCodePoint())),
                            null));
                }
                i = close + 1;
                continue;
            }

            if (c == '}') {
                if (i + 1 < length && markup.charAt(i + 1) == '}') {
                    text.append('}');
                    i += 2;
                    continue;
                }
                // Одиночная '}' — литерал.
                text.append('}');
                i++;
                continue;
            }

            text.append(c);
            i++;
        }

        if (!openTags.isEmpty()) {
            throw new IllegalArgumentException(
                    "Незакрытый тег {" + openTags.peek() + "}");
        }

        flush(result, text, current);
        return List.copyOf(result);
    }

    /**
     * Разбирает юникод-escape {@code {u+XXXX}}: префикс {@code u+}/{@code U+}
     * и 1–6 HEX-цифр.
     *
     * <p>Допустимый диапазон code point — {@code 0x20–0x10FFFF}
     * (печатные символы, включая символы вне BMP). Управляющие символы
     * и surrogates отклоняются: Word не отображает их в тексте.
     * Символы {@code U+2028}/{@code U+2029} (LINE/PARAGRAPH_SEPARATOR)
     * синтаксически допустимы, но их поведение в Word зависит от
     * версии редактора (см. Javadoc {@link SpecialCharacter}).</p>
     *
     * @param body     тело конструкции без фигурных скобок (например, {@code u+2011})
     * @param position позиция конструкции во входной строке (для сообщения об ошибке)
     * @return code point символа
     * @throws IllegalArgumentException некорректный HEX или символ вне диапазона
     */
    private static int parseUnicodeEscape(String body, int position) {
        String hex = body.substring(2);
        if (!hex.matches("[0-9A-Fa-f]{1,6}")) {
            throw new IllegalArgumentException(
                    "Неверная юникод-конструкция {" + body
                            + "}, ожидается u+HEX (1–6 шестнадцатеричных цифр),"
                            + " позиция " + position);
        }
        int codePoint = Integer.parseInt(hex, 16);
        if (codePoint < 0x20 || codePoint > 0x10FFFF) {
            throw new IllegalArgumentException(
                    "Юникод-символ {" + body + "} вне диапазона"
                            + " 0x20–0x10FFFF, позиция " + position);
        }
        return codePoint;
    }

    private static void flush(
            List<TextRun> result, StringBuilder text, TextStyle current) {

        if (text.length() > 0) {
            result.add(new TextRun(text.toString(), current));
            text.setLength(0);
        }
    }

    private static String currentTagName(String openBody) {
        int eq = openBody.indexOf('=');
        return eq < 0 ? openBody : openBody.substring(0, eq);
    }

    private static TextStyle parseOpenTag(String body, int position) {
        int eq = body.indexOf('=');
        String name = eq < 0 ? body : body.substring(0, eq);
        String value = eq < 0 ? null : body.substring(eq + 1);

        TextStyleBuilder builder = new TextStyleBuilder();
        switch (name) {
            case "b" -> builder.bold();
            case "i" -> builder.italic();
            case "u" -> builder.underline();
            case "s" -> builder.strikethrough();
            case "sub" -> builder.verticalAlignment(TextVerticalAlignment.SUBSCRIPT);
            case "sup" -> builder.verticalAlignment(TextVerticalAlignment.SUPERSCRIPT);
            case "color" -> {
                if (value == null || !value.matches("[0-9A-Fa-f]{6}")) {
                    throw new IllegalArgumentException(
                            "Неверный цвет '{" + body + "}', ожидается "
                                    + "HEX RGB (6 символов), позиция " + position);
                }
                builder.color(value);
            }
            case "size" -> {
                if (value == null) {
                    throw new IllegalArgumentException(
                            "Неверный размер '{" + body
                                    + "}', ожидается число, позиция " + position);
                }
                try {
                    double size = Double.parseDouble(value);
                    if (size <= 0) {
                        throw new NumberFormatException();
                    }
                    builder.fontSize(size);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                            "Неверный размер '{" + body
                                    + "}', ожидается положительное число,"
                                    + " позиция " + position);
                }
            }
            default -> throw new IllegalArgumentException(
                    "Неизвестный тег {" + body + "}, позиция " + position);
        }
        return builder.build();
    }

    /**
     * Пересобирает накопленный стиль из всех слоёв стека от нижнего
     * к верхнему: свойства верхних слоёв перекрывают свойства нижних.
     *
     * <p>Пересборка на каждом открытии/закрытии тега исключает
     * рассогласование стека и накопленного стиля.</p>
     *
     * @param styles слои стилей открытых тегов (пустой — нет стилей)
     * @return накопленный стиль или {@code null}, если стек пуст
     */
    private static TextStyle mergeAll(Deque<TextStyle> styles) {
        if (styles.isEmpty()) {
            return null;
        }
        TextStyleBuilder builder = new TextStyleBuilder();
        // Итератор ArrayDeque идёт от вершины к основанию —
        // инвертируем, чтобы применять слои снизу вверх.
        List<TextStyle> bottomUp = new ArrayList<>(styles);
        java.util.Collections.reverse(bottomUp);
        for (TextStyle layer : bottomUp) {
            applyToBuilder(builder, layer);
        }
        return builder.build();
    }

    private static void applyToBuilder(TextStyleBuilder builder, TextStyle tag) {
        TextStyle source = tag;
        if (source.getFontSize() != null) {
            builder.fontSize(source.getFontSize());
        }
        if (source.getFontName() != null) {
            builder.fontName(source.getFontName());
        }
        if (source.getBold() != null) {
            builder.bold(source.getBold());
        }
        if (source.getItalic() != null) {
            builder.italic(source.getItalic());
        }
        if (source.getUnderline() != null) {
            builder.underline(source.getUnderline());
        }
        if (source.getColor() != null) {
            builder.color(source.getColor());
        }
        if (source.getStrikethrough() != null) {
            builder.strikethrough(source.getStrikethrough());
        }
        if (source.getDoubleStrikethrough() != null) {
            builder.doubleStrikethrough(source.getDoubleStrikethrough());
        }
        if (source.getHighlight() != null) {
            builder.highlight(source.getHighlight());
        }
        if (source.getUnderlineType() != null) {
            builder.underlineType(source.getUnderlineType());
        }
        if (source.getVerticalAlignment() != null) {
            builder.verticalAlignment(source.getVerticalAlignment());
        }
    }
}