package ru.dev.docx4j_wrapper.settings;

import ru.dev.docx4j_wrapper.settings.enums.GutterPosition;

/**
 * Настройки буквицы (переплётного поля): размер (см) и позиция.
 */
public class GutterSettings {

    private final double size;

    private final GutterPosition position;

    public GutterSettings(
        double size,
        GutterPosition position) {

        this.size = size;
        this.position = position;
    }

    public double getSize() {
        return size;
    }

    public GutterPosition getPosition() {
        return position;
    }
}
