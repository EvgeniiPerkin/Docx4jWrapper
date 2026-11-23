package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("TableColumnSettings тесты")
public class TableColumnSettingsTest {

    @Test
    @DisplayName("Сохраняет переданную ширину")
    void shouldStoreWidth() {
        TableColumnSettings settings = new TableColumnSettings(30.0);

        assertEquals(30.0, settings.getWidth());
    }

    @Test
    @DisplayName("Допускает null для ширины")
    void shouldAllowNullWidth() {
        TableColumnSettings settings = new TableColumnSettings(null);

        assertNull(settings.getWidth());
    }
}
