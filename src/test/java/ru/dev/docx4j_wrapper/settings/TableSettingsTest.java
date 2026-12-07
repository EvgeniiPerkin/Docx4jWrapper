package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.TableAlignment;

@DisplayName("TableSettings тесты")
public class TableSettingsTest {
    @Test
    @DisplayName("Сохраняет переданные настройки")
    void shouldStoreSettings() {
        TableSettings settings = new TableSettings(
                100.0,
                TableAlignment.CENTER,
                true
        );

        assertEquals(100.0, settings.getWidth());
        assertEquals(TableAlignment.CENTER, settings.getAlignment());
        assertEquals(true, settings.getBorders());
    }

    @Test
    @DisplayName("Допускает null для необязательных настроек")
    void shouldAllowNullSettings() {
        TableSettings settings = new TableSettings(
                null,
                null,
                null
        );

        assertNull(settings.getWidth());
        assertNull(settings.getAlignment());
        assertNull(settings.getBorders());
    }

    @Test
    @DisplayName("Сохраняет явно отключённые границы")
    void shouldPreserveDisabledBorders() {
        TableSettings settings = new TableSettings(
                80.0,
                TableAlignment.LEFT,
                false
        );

        assertEquals(false, settings.getBorders());
    }

    @Test
    @DisplayName("Сохраняет отступ таблицы")
    void shouldStoreIndent() {
        TableIndent indent = new TableIndent(BigInteger.valueOf(720));

        TableSettings settings = new TableSettings(
                100.0,
                TableAlignment.CENTER,
                true,
                indent
        );

        assertEquals(indent, settings.getIndent());
        assertEquals(BigInteger.valueOf(720), settings.getIndent().getValue());
    }

    @Test
    @DisplayName("Старый конструктор возвращает null для отступа")
    void oldConstructor_returnsNullIndent() {
        TableSettings settings = new TableSettings(
                100.0,
                TableAlignment.CENTER,
                true
        );

        assertNull(settings.getIndent());
    }

    @Test
    @DisplayName("Сохраняет интервал между ячейками")
    void shouldStoreCellSpacing() {
        TableCellSpacing cellSpacing = new TableCellSpacing(BigInteger.valueOf(100));

        TableSettings settings = new TableSettings(
                100.0,
                TableAlignment.CENTER,
                true,
                null,
                cellSpacing
        );

        assertEquals(cellSpacing, settings.getCellSpacing());
        assertEquals(BigInteger.valueOf(100), settings.getCellSpacing().getValue());
    }

    @Test
    @DisplayName("Старый конструктор возвращает null для интервала между ячейками")
    void oldConstructor_returnsNullCellSpacing() {
        TableSettings settings = new TableSettings(
                100.0,
                TableAlignment.CENTER,
                true
        );

        assertNull(settings.getCellSpacing());
    }

    @Test
    @DisplayName("Сохраняет индивидуальные границы таблицы")
    void shouldStoreTableBorders() {
        TableBorders tableBorders = new TableBorders(
                true, false, null, true, null, false);

        TableSettings settings = new TableSettings(
                100.0,
                TableAlignment.CENTER,
                true,
                null,
                null,
                tableBorders
        );

        assertEquals(tableBorders, settings.getTableBorders());
        assertEquals(Boolean.TRUE, settings.getTableBorders().getTop());
        assertEquals(Boolean.FALSE, settings.getTableBorders().getBottom());
        assertNull(settings.getTableBorders().getLeft());
        assertEquals(Boolean.TRUE, settings.getTableBorders().getRight());
        assertNull(settings.getTableBorders().getInsideH());
        assertEquals(Boolean.FALSE, settings.getTableBorders().getInsideV());
    }

    @Test
    @DisplayName("Старый конструктор возвращает null для индивидуальных границ")
    void oldConstructor_returnsNullTableBorders() {
        TableSettings settings = new TableSettings(
                100.0,
                TableAlignment.CENTER,
                true
        );

        assertNull(settings.getTableBorders());
    }

    @Test
    @DisplayName("Сохраняет размер границ таблицы")
    void shouldStoreBorderSize() {
        BorderSize borderSize = new BorderSize(
                1.0, 2.0, 3.0, 4.0, 5.0, 6.0);

        TableSettings settings = new TableSettings(
                100.0,
                TableAlignment.CENTER,
                true,
                null,
                null,
                null,
                borderSize
        );

        assertEquals(borderSize, settings.getBorderSize());
        assertEquals(1.0, settings.getBorderSize().getTop());
        assertEquals(2.0, settings.getBorderSize().getBottom());
        assertEquals(3.0, settings.getBorderSize().getLeft());
        assertEquals(4.0, settings.getBorderSize().getRight());
        assertEquals(5.0, settings.getBorderSize().getInsideH());
        assertEquals(6.0, settings.getBorderSize().getInsideV());
    }

    @Test
    @DisplayName("Старый конструктор возвращает null для размера границ")
    void oldConstructor_returnsNullBorderSize() {
        TableSettings settings = new TableSettings(
                100.0,
                TableAlignment.CENTER,
                true
        );

        assertNull(settings.getBorderSize());
    }

    @Test
    @DisplayName("Сохраняет цвет границ таблицы")
    void shouldStoreBorderColor() {
        BorderColor borderColor = new BorderColor(
                "FF0000", "00FF00", "0000FF", "FFFF00", "FF00FF", "00FFFF");

        TableSettings settings = new TableSettings(
                100.0,
                TableAlignment.CENTER,
                true,
                null,
                null,
                null,
                null,
                borderColor
        );

        assertEquals(borderColor, settings.getBorderColor());
        assertEquals("FF0000", settings.getBorderColor().getTop());
        assertEquals("00FF00", settings.getBorderColor().getBottom());
        assertEquals("0000FF", settings.getBorderColor().getLeft());
        assertEquals("FFFF00", settings.getBorderColor().getRight());
        assertEquals("FF00FF", settings.getBorderColor().getInsideH());
        assertEquals("00FFFF", settings.getBorderColor().getInsideV());
    }

    @Test
    @DisplayName("Старый конструктор возвращает null для цвета границ")
    void oldConstructor_returnsNullBorderColor() {
        TableSettings settings = new TableSettings(
                100.0,
                TableAlignment.CENTER,
                true
        );

        assertNull(settings.getBorderColor());
    }
}
