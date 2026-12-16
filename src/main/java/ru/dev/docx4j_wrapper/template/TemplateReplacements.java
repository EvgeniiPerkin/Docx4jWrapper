package ru.dev.docx4j_wrapper.template;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.NoSuchElementException;
import java.util.Map;
import java.util.Objects;

/**
 * Неизменяемый набор замен текста для шаблона.
 *
 * <p>Пара «имя плейсхолдера → новое значение». Имя — ключ без фигурных
 * скобок: для плейсхолдера {@code {{client}}} в документе карта хранит
 * ключ {@code client}. Пустая строка-значение разрешена (плейсхолдер
 * будет заменён на пустоту).</p>
 *
 * <p>Ограничения:</p>
 * <ul>
 *   <li>ключи — непустые строки, не содержащие "{{" или "}}",
 *       иначе {@link IllegalArgumentException};</li>
 *   <li>значения — строки, пустая строка допустима;</li>
 *   <li>{@code null}-карта, {@code null}-ключи и {@code null}-значения
 *       запрещены ({@link NullPointerException}).</li>
 * </ul>
 *
 * <p>Карта копируется при создании; геттер возвращает неизменяемое
 * представление. Класс не зависит от docx4j.</p>
 */
public final class TemplateReplacements {

    private final Map<String, String> values;

    /**
     * Создаёт набор замен из карты.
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

        Map<String, String> copy = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();

            Objects.requireNonNull(key, "Key must not be null");
            Objects.requireNonNull(value, "Value must not be null");

            if (key.isBlank()) {
                throw new IllegalArgumentException("Key must not be blank");
            }
            if (key.contains("{{") || key.contains("}}")) {
                throw new IllegalArgumentException(
                        "Key must not contain braces: " + key);
            }

            copy.put(key, value);
        }

        this.values = Collections.unmodifiableMap(copy);
    }

    /**
     * Возвращает значение для указанного имени плейсхолдера.
     *
     * @param key имя плейсхолдера без фигурных скобок
     * @return значение замены
     * @throws NullPointerException если {@code key} — {@code null}
     * @throws NoSuchElementException если ключ отсутствует в наборе
     */
    public String get(String key) {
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
     * Неизменяемое представление всех замен.
     *
     * @return неизменяемая карта «имя плейсхолдера → значение»
     */
    public Map<String, String> asMap() {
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