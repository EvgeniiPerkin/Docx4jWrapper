package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.util.List;

import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.STBorder;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tr;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.TableSettings;
import ru.dev.docx4j_wrapper.settings.TableColumnSettings;
import ru.dev.docx4j_wrapper.settings.RowHeight;
import ru.dev.docx4j_wrapper.settings.enums.RowHeightRule;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;
import ru.dev.docx4j_wrapper.table.TableCell;
import ru.dev.docx4j_wrapper.table.TableData;
import ru.dev.docx4j_wrapper.table.TableRow;

@DisplayName("Полный цикл: TableData → Mapper → Applier → Tbl")
class TableFullCycleIntegrationTest {

    @Test
    @DisplayName("Объединения и текст сохраняются, настройки применяются")
    void shouldPreserveStructureAndApplySettings() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(
                        new TableCell(0, 0, "wide\ntext", 2, true, false),
                        new TableCell(0, 2, "B", 1))),
                new TableRow(1, List.of(
                        new TableCell(1, 0, null, 1, false, true),
                        new TableCell(1, 1, "D", 1)))));

        TableContent content = Docx4jTableDataMapper.map(data);
        assertNull(content.getSettings(), "mapper не задаёт оформление");

        // Пересобираем с настройками (TableContent immutable, settings в конструкторе)
        List<TableRowContent> rows = content.getRows();
        TableRowContent rowWithHeight = new TableRowContent(
                rows.get(1).getCells(),
                new RowHeight(BigInteger.valueOf(400), RowHeightRule.EXACT),
                null, null);
        TableContent withSettings = new TableContent(
                List.of(rows.get(0), rowWithHeight),
                new TableSettings(60.0,
                        ru.dev.docx4j_wrapper.settings.enums.TableAlignment.CENTER,
                        true, null, null),
                List.of(new TableColumnSettings(1500.0),
                        new TableColumnSettings(1500.0),
                        new TableColumnSettings(1000.0)));

        Tbl tbl = new Docx4jTableApplier().apply(withSettings);

        // Структура: 2 строки, 2 ячейки в первой
        assertEquals(2, tbl.getContent().size());
        Tr firstRow = (Tr) tbl.getContent().get(0);
        assertEquals(2, firstRow.getContent().size());

        // gridSpan сохранён
        var wide = (org.docx4j.wml.Tc) firstRow.getContent().get(0);
        assertNotNull(wide.getTcPr().getGridSpan());
        assertEquals(BigInteger.valueOf(2), wide.getTcPr().getGridSpan().getVal());

        // Многострочный текст: два абзаца
        assertEquals(2, wide.getContent().size());

        // vMerge сохранён во второй строке
        Tr secondRow = (Tr) tbl.getContent().get(1);
        var contCell = (org.docx4j.wml.Tc) secondRow.getContent().get(0);
        assertNotNull(contCell.getTcPr().getVMerge());

        // Пустая ячейка → пустой абзац
        assertEquals(1, contCell.getContent().size());

        // Настройки таблицы применены так же, как для обычного TableContent
        assertEquals("pct", tbl.getTblPr().getTblW().getType());
        assertEquals(BigInteger.valueOf(3000), tbl.getTblPr().getTblW().getW());
        assertEquals(JcEnumeration.CENTER, tbl.getTblPr().getJc().getVal());
        assertEquals(STBorder.SINGLE,
                tbl.getTblPr().getTblBorders().getTop().getVal());

        // Ширины колонок
        assertEquals(3, tbl.getTblGrid().getGridCol().size());
        assertEquals(BigInteger.valueOf(150000),
                tbl.getTblGrid().getGridCol().get(0).getW());

        // Высота строки
        assertFalse(secondRow.getTrPr().getCnfStyleOrDivIdOrGridBefore().isEmpty());
    }

    @Test
    @DisplayName("TableData без настроек проходит через Applier как есть")
    void shouldApplyMapperOutputWithoutSettings() {
        TableData data = new TableData(List.of(
                new TableRow(0, List.of(new TableCell(0, 0, "x", 1)))));
        Tbl tbl = new Docx4jTableApplier()
                .apply(Docx4jTableDataMapper.map(data));
        assertEquals(1, tbl.getContent().size());
        // tblGrid создаётся только при заданных колонках — существующее поведение
        assertNull(tbl.getTblGrid());
    }
}