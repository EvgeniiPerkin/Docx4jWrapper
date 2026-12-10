package ru.dev.docx4j_wrapper.settings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Определение многоуровневой нумерации списка.
 *
 * <p>Содержит список уровней (от 1 до 9). Индекс элемента в списке
 * соответствует номеру уровня (ilvl): {@code levels.get(0)} — уровень 0,
 * {@code levels.get(1)} — уровень 1 и т.д. Список может быть короче 9 —
 * отсутствующие уровни наследуют настройки по умолчанию OOXML.</p>
 *
 * <p>Один объект {@code NumberingDefinition} в нескольких абзацах означает
 * одну нумерацию (продолжение счётчика); разные объекты — независимые
 * списки. Идентификатор {@code numId} назначает адаптер.</p>
 */
public class NumberingDefinition {

    private static final int MAX_LEVELS = 9;

    private final List<NumberingLevel> levels;

    public NumberingDefinition(List<NumberingLevel> levels) {
        Objects.requireNonNull(levels, "Levels must not be null");

        if (levels.isEmpty()) {
            throw new IllegalArgumentException("Levels must not be empty");
        }

        if (levels.size() > MAX_LEVELS) {
            throw new IllegalArgumentException(
                    "Levels must not exceed " + MAX_LEVELS + " levels");
        }

        if (levels.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "Levels must not contain null elements");
        }

        this.levels = Collections.unmodifiableList(new ArrayList<>(levels));
    }

    public List<NumberingLevel> getLevels() {
        return levels;
    }
}
