package ru.dev.docx4j_wrapper.template;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Неизменяемый набор замен текста для шаблона.
 *
 * <p>Пара «имя плейсхолдера → новое значение». Имя — ключ без фигурных
 * скобок: для плейсхолдера {@code {{client}}} в карте хранится ключ
 * {@code client}. Значение может быть простым текстом или
 * {@link FormattedValue} — текстом с индивидуальным символьным стилем
 * (фабрика {@link #ofFormatted(Map)}). Пустая строка-значение разрешена
 * (плейсхолдер будет заменён на пустоту).</p>
 *
 * <p>Ограничения:</p>
 * <ul>
 *   <li>ключи — непустые строки, не содержащие "{{" или "}}",
 *       иначе {@link IllegalArgumentException};</li>
 *   <li>значения — непустые {@link FormattedValue}, пустая строка в
 *       значении допустима;</li>
 *   <li>{@code null}-карта, {@code null}-ключи, {@code null}-значения
 *       и {@code null}-{@link FormattedValue} запрещены
 *       ({@link NullPointerException}).</li>
 * </ul>
 *
 * <p>Карта копируется при создании; геттеры возвращают неизменяемые
 * представления. Класс не зависит от docx4j.</p>
 */
public final class TemplateReplacements {

    private final Map<String, FormattedValue> values;

    /**
     * Создаёт набор замен из карты простых строк (старый API).
     *
     * @param values карта «имя плейсхолдера → значение»; обязательна,
     *               копируется; {@code null}-ключи и {@code null}-значения
     *               запрещены; пустая карта допустима
     * @throws NullPointerException  если {@code values} — {@code null}
     * @throws IllegalArgumentException если ключ пустой или содержит
     *         фигурные скобки
     */
    public TemplateReplacements(Map<String, String> values) {
        Objects.requireNonNull(values, "Values must not be null");

        Map<String, FormattedValue> copy = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            copy.put(entry.getKey(), new FormattedValue(entry.getValue()));
        }

        this.values = validateAndFreeze(copy);
    }

    /**
     * Приватный конструктор для {@link #ofFormatted(Map)}: принимает
     * {@link LinkedHashMap}, чтобы избежать конфликта стирания типов
     * с конструктором {@code Map<String, String>}.
     */
    private TemplateReplacements(LinkedHashMap<String, FormattedValue> values) {
        this.values = validateAndFreeze(values);
    }

    /**
     * Создаёт набор замен с форматированными значениями.
     *
     * @param values карта «имя плейсхолдера → {@link FormattedValue}»;
     *               обязательна, копируется; {@code null}-ключи и
     *               {@code null}-значения запрещены; пустая карта допустима
     * @throws NullPointerException  если {@code values} — {@code null}
     * @throws IllegalArgumentException если ключ пустой или содержит
     *         фигурные скобки
     */
    public static TemplateReplacements ofFormatted(
            Map<String, FormattedValue> values) {

        Objects.requireNonNull(values, "Values must not be null");
        return new TemplateReplacements(new LinkedHashMap<>(values));
    }

    /** Валидирует ключи и возвращает неизменяемое представление. */
    private static Map<String, FormattedValue> validateAndFreeze(
            Map<String, FormattedValue> source) {

        Map<String, FormattedValue> result = new LinkedHashMap<>();
        for (Map.Entry<String, FormattedValue> entry : source.entrySet()) {
            String key = entry.getKey();
            FormattedValue value = entry.getValue();

            Objects.requireNonNull(key, "Key must not be null");
            Objects.requireNonNull(value, "Value must not be null");

            if (key.isBlank()) {
                throw new IllegalArgumentException("Key must not be blank");
            }
            if (key.contains("{{") || key.contains("}}")) {
                throw new IllegalArgumentException(
                        "Key must not contain braces: " + key);
            }

            result.put(key, value);
        }

        return Collections.unmodifiableMap(result);
    }

    /**
     * Возвращает строковое значение для указанного имени плейсхолдера.
     *
     * @param key имя плейсхолдера без фигурных скобок
     * @return значение замены; {@code null}, если ключ отсутствует
     * @throws NullPointerException если {@code key} — {@code null}
     */
    public String get(String key) {
        FormattedValue value = getFormatted(key);
        return value == null ? null : value.getValue();
    }

    /**
     * Возвращает форматированное значение для указанного имени.
     *
     * @param key имя плейсхолдера без фигурных скобок
     * @return форматированное значение замены; {@code null}, если ключ
     *         отсутствует в наборе
     * @throws NullPointerException если {@code key} — {@code null}
     */
    public FormattedValue getFormatted(String key) {
        Objects.requireNonNull(key, "Key must not be null");
        return values.get(key);
    }

    /**
     * Проверяет наличие замены для указанного имени.
     *
     * @param key имя плейсхолдера без фигурных скобок
     * @return {@code true}, если замена присутствует
     */
    public boolean contains(String key) {
        Objects.requireNonNull(key, "Key must not be null");
        return values.containsKey(key);
    }

    /**
     * Количество замен.
     *
     * @return число пар «ключ → значение»
     */
    public int size() {
        return values.size();
    }

    /**
     * Неизменяемое представление всех замен (старый API): строковые
     * значения без стилей.
     *
     * @return неизменяемая карта «имя плейсхолдера → значение»
     */
    public Map<String, String> asMap() {
        Map<String, String> plain = new LinkedHashMap<>();
        for (Map.Entry<String, FormattedValue> entry : values.entrySet()) {
            plain.put(entry.getKey(), entry.getValue().getValue());
        }
        return Collections.unmodifiableMap(plain);
    }

    /**
     * Неизменяемое представление всех замен с форматированием.
     *
     * @return неизменяемая карта «имя плейсхолдера → {@link FormattedValue}»
     */
    public Map<String, FormattedValue> asFormattedMap() {
        return values;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TemplateReplacements other)) {
            return false;
        }
        return values.equals(other.values);
    }

    @Override
    public int hashCode() {
        return values.hashCode();
    }

    @Override
    public String toString() {
        return "TemplateReplacements" + values;
    }
}