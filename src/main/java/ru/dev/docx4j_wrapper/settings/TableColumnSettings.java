package ru.dev.docx4j_wrapper.settings;

/**
 * Настройки колонки таблицы.
 *
 * <p>Ширина в процентах (0–100); сумма ширин колонок обязана
 * равняться 100.</p>
 */
public class TableColumnSettings {

    private final Double width;

    public TableColumnSettings(Double width) {
        this.width = width;
    }

    public Double getWidth() {
        return width;
    }
}
