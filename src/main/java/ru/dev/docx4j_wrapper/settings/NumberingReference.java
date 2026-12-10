package ru.dev.docx4j_wrapper.settings;

import java.util.Objects;

/**
 * Ссылка абзаца на многоуровневую нумерацию.
 *
 * <p>Связывает абзац с определением нумерации и конкретным уровнем (ilvl).
 * Один объект {@code NumberingDefinition} в нескольких
 * {@code NumberingReference} означает одну нумерацию (продолжение счётчика);
 * разные объекты — независимые списки.</p>
 *
 * <p>Поле {@code level} — номер уровня от 0 до 8, не превышающий
 * фактическое количество уровней в {@code definition}.</p>
 */
public class NumberingReference {

    private static final int MAX_LEVEL = 8;

    private final NumberingDefinition definition;
    private final int level;

    public NumberingReference(NumberingDefinition definition, int level) {
        Objects.requireNonNull(definition, "Definition must not be null");

        if (level < 0 || level > MAX_LEVEL) {
            throw new IllegalArgumentException(
                    "Level must be between 0 and " + MAX_LEVEL);
        }

        if (level >= definition.getLevels().size()) {
            throw new IllegalArgumentException(
                    "Level " + level + " exceeds the number of levels ("
                            + definition.getLevels().size()
                            + ") in the definition");
        }

        this.definition = definition;
        this.level = level;
    }

    public NumberingDefinition getDefinition() {
        return definition;
    }

    public int getLevel() {
        return level;
    }
}
