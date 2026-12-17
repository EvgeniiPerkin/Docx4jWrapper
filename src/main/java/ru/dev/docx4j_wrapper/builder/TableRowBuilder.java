package ru.dev.docx4j_wrapper.builder;

import java.util.ArrayList;
import java.util.List;
import java.math.BigInteger;
import java.util.Objects;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jUnitConverter;
import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;
import ru.dev.docx4j_wrapper.settings.RowHeight;
import ru.dev.docx4j_wrapper.settings.enums.RowHeightRule;

/**
 * Флюентный билдер строки таблицы {@code TableRowContent}.
 *
 * <p>Ячейки, высота строки (twips или см), repeatHeader и cantSplit.</p>
 */
public final class TableRowBuilder {

    private final List<TableCellContent> cells = new ArrayList<>();
    private RowHeight height;
    private Boolean repeatHeader;
    private Boolean cantSplit;

    public TableRowBuilder add(TableCellContent cell) {
        Objects.requireNonNull(cell, "TableCellContent must not be null");
        cells.add(cell);
        return this;
    }

    public TableRowBuilder height(RowHeight height) {
        this.height = Objects.requireNonNull(height, "height");
        return this;
    }

    /**
     * Задаёт высоту строки в сантиметрах.
     *
     * <p>Конвертирует сантиметры в twips (1/20 пункта,
     * {@code round(cm * 1440 / 2.54)}) через
     * {@link Docx4jUnitConverter#cmToDxa(double)} и сохраняет как
     * {@link RowHeight}. Правило ({@link RowHeightRule#AT_LEAST} /
     * {@link RowHeightRule#EXACT}) определяет поведение, если содержимое
     * строки не помещается в заданную высоту.</p>
     *
     * @param heightCm высота строки в см; должна быть положительной
     * @param rule правило применения высоты; не {@code null}
     * @return этот билдер
     * @throws IllegalArgumentException если {@code heightCm <= 0}
     * @throws NullPointerException если {@code rule == null}
     */
    public TableRowBuilder heightCm(double heightCm, RowHeightRule rule) {
        if (heightCm <= 0) {
            throw new IllegalArgumentException(
                "Row height must be greater than 0");
        }
        Objects.requireNonNull(rule, "RowHeightRule must not be null");

        return height(new RowHeight(
                BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(heightCm)),
                rule));
    }

    public TableRowBuilder repeatHeader(boolean repeatHeader) {
        this.repeatHeader = repeatHeader;
        return this;
    }

    public TableRowBuilder cantSplit(boolean cantSplit) {
        this.cantSplit = cantSplit;
        return this;
    }

    public TableRowContent build() {
        return new TableRowContent(cells, height, repeatHeader, cantSplit);
    }
}
