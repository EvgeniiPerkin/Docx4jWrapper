package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.math.BigInteger;
import java.util.List;

import jakarta.xml.bind.JAXBElement;

import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.CTBorder;
import org.docx4j.wml.CTHeight;
import org.docx4j.wml.CTShd;
import org.docx4j.wml.CTTblPPr;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.P;
import org.docx4j.wml.STBorder;
import org.docx4j.wml.STHeightRule;
import org.docx4j.wml.STVAnchor;
import org.docx4j.wml.STVerticalJc;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.TblBorders;
import org.docx4j.wml.TblGridCol;
import org.docx4j.wml.TblPr;
import org.docx4j.wml.TblWidth;
import org.docx4j.wml.Tc;
import org.docx4j.wml.TcMar;
import org.docx4j.wml.TcPr;
import org.docx4j.wml.Tr;
import org.docx4j.wml.TrPr;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.TableBuilder;
import ru.dev.docx4j_wrapper.builder.TableCellBuilder;
import ru.dev.docx4j_wrapper.builder.TableRowBuilder;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;
import ru.dev.docx4j_wrapper.settings.BorderColor;
import ru.dev.docx4j_wrapper.settings.BorderSize;
import ru.dev.docx4j_wrapper.settings.CellMargins;
import ru.dev.docx4j_wrapper.settings.RowHeight;
import ru.dev.docx4j_wrapper.settings.TableBorders;
import ru.dev.docx4j_wrapper.settings.TableCellSpacing;
import ru.dev.docx4j_wrapper.settings.TableIndent;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalAlignment;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalMerge;
import ru.dev.docx4j_wrapper.settings.enums.RelativeVerticalPosition;
import ru.dev.docx4j_wrapper.settings.enums.RowHeightRule;
import ru.dev.docx4j_wrapper.settings.enums.TableAlignment;

@DisplayName("Docx4jTableApplier")
class Docx4jTableApplierTest {

    @Test
    @DisplayName("Таблица с одной строкой и двумя ячейками")
    void shouldConvertTableWithOneRowAndTwoCells() {
        ParagraphContent firstParagraph = new ParagraphBuilder()
                .text("First cell")
                .build();

        ParagraphContent secondParagraph = new ParagraphBuilder()
                .text("Second cell")
                .build();

        TableCellContent firstCell = new TableCellBuilder()
                .add(firstParagraph)
                .build();

        TableCellContent secondCell = new TableCellBuilder()
                .add(secondParagraph)
                .build();

        TableRowContent row = new TableRowBuilder()
                .add(firstCell)
                .add(secondCell)
                .build();

        TableContent tableContent = new TableBuilder()
                .add(row)
                .build();

        Tbl table = new Docx4jTableApplier().apply(tableContent);

        assertNotNull(table);
        assertEquals(1, table.getContent().size());

        Tr resultRow = (Tr) table.getContent().get(0);
        assertEquals(2, resultRow.getContent().size());

        Tc resultFirstCell = (Tc) resultRow.getContent().get(0);
        Tc resultSecondCell = (Tc) resultRow.getContent().get(1);

        assertEquals(1, resultFirstCell.getContent().size());
        assertEquals(1, resultSecondCell.getContent().size());

        assertInstanceOf(P.class, resultFirstCell.getContent().get(0));
        assertInstanceOf(P.class, resultSecondCell.getContent().get(0));
    }

    @Test
    @DisplayName("Пустая таблица без лишних OOXML-элементов")
    void shouldCreateEmptyTable() {
        TableContent content = new TableBuilder().build();

        Tbl table = new Docx4jTableApplier().apply(content);

        assertNotNull(table);
        assertNotNull(table.getContent());
        assertTrue(table.getContent().isEmpty());
        assertNull(table.getTblGrid());
    }

    @Test
    @DisplayName("Пустая строка без лишних OOXML-элементов")
    void shouldCreateEmptyRow() {
        TableRowContent rowContent = new TableRowBuilder().build();

        Tr row = new Docx4jTableApplier().apply(rowContent);

        assertNotNull(row);
        assertNotNull(row.getContent());
        assertTrue(row.getContent().isEmpty());
    }

    @Test
    void shouldAddEmptyParagraphToEmptyCell() {
        TableCellContent cellContent = new TableCellBuilder().build();

        Tc cell = new Docx4jTableApplier().apply(cellContent);

        assertNotNull(cell);
        assertEquals(1, cell.getContent().size());
        assertInstanceOf(P.class, cell.getContent().get(0));
    }

    @Test
    void shouldApplyTableWidth() {
        TableContent tableContent = new TableBuilder()
                .width(80.0)
                .build();

        Tbl table = new Docx4jTableApplier().apply(tableContent);

        assertNotNull(table.getTblPr());
        assertNotNull(table.getTblPr().getTblW());

        TblWidth width = table.getTblPr().getTblW();

        assertEquals("pct", width.getType());
        assertEquals(BigInteger.valueOf(4000), width.getW());
    }

    @Test
    void shouldApplyAbsoluteTableWidthInCmAsDxa() {
        TableContent tableContent = new TableBuilder()
                .widthCm(2.54)
                .build();

        Tbl table = new Docx4jTableApplier().apply(tableContent);

        assertNotNull(table.getTblPr());
        assertNotNull(table.getTblPr().getTblW());

        TblWidth width = table.getTblPr().getTblW();

        assertEquals(TblWidth.TYPE_DXA, width.getType());
        assertEquals(BigInteger.valueOf(1440), width.getW());
    }

    @Test
    void shouldApplyGridColumnsInDxaWhenWidthCmSet() {
        TableContent tableContent = new TableBuilder()
                .widthCm(10.0)
                .column(25.0)
                .column(75.0)
                .build();

        Tbl table = new Docx4jTableApplier().apply(tableContent);

        assertNotNull(table.getTblGrid());
        assertEquals(2, table.getTblGrid().getGridCol().size());

        // 10 см = 5669 twips (округление 1440 * 10 / 2.54)
        // 25% → 1417, остаток (4252) → последней колонке
        assertEquals(BigInteger.valueOf(1417),
                table.getTblGrid().getGridCol().get(0).getW());
        assertEquals(BigInteger.valueOf(5669 - 1417),
                table.getTblGrid().getGridCol().get(1).getW());
    }

    @Test
    void shouldKeepPercentGridWhenWidthCmNotSet() {
        TableContent tableContent = new TableBuilder()
                .width(100.0)
                .column(30.0)
                .column(70.0)
                .build();

        Tbl table = new Docx4jTableApplier().apply(tableContent);

        assertEquals("pct", table.getTblPr().getTblW().getType());
        assertEquals(BigInteger.valueOf(3000),
                table.getTblGrid().getGridCol().get(0).getW());
        assertEquals(BigInteger.valueOf(7000),
                table.getTblGrid().getGridCol().get(1).getW());
    }

    @Test
    void shouldApplyLeftAlignment() {
        assertTableAlignment(TableAlignment.LEFT, JcEnumeration.LEFT);
    }

    @Test
    void shouldApplyCenterAlignment() {
        assertTableAlignment(TableAlignment.CENTER, JcEnumeration.CENTER);
    }

    @Test
    void shouldApplyRightAlignment() {
        assertTableAlignment(TableAlignment.RIGHT, JcEnumeration.RIGHT);
    }

    @Test
    void shouldApplyBordersWhenEnabled() {
        TableContent content = new TableBuilder()
            .borders(true)
            .build();

        Tbl table = new Docx4jTableApplier().apply(content);

        assertNotNull(table.getTblPr());
        assertNotNull(table.getTblPr().getTblBorders());

        TblBorders borders = table.getTblPr().getTblBorders();

        assertEquals(STBorder.SINGLE, borders.getTop().getVal());
        assertEquals(STBorder.SINGLE, borders.getBottom().getVal());
        assertEquals(STBorder.SINGLE, borders.getLeft().getVal());
        assertEquals(STBorder.SINGLE, borders.getRight().getVal());
        assertEquals(STBorder.SINGLE, borders.getInsideH().getVal());
        assertEquals(STBorder.SINGLE, borders.getInsideV().getVal());
    }
    
    @Test
    void shouldDisableBordersWhenFalse() {
        TableContent content = new TableBuilder()
                .borders(false)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);

        TblBorders borders = table.getTblPr().getTblBorders();

        assertNotNull(borders);
        assertEquals(STBorder.NONE, borders.getTop().getVal());
        assertEquals(STBorder.NONE, borders.getBottom().getVal());
        assertEquals(STBorder.NONE, borders.getLeft().getVal());
        assertEquals(STBorder.NONE, borders.getRight().getVal());
    }

    @Test
    void shouldCreateIndependentBorderObjects() {
        TableContent content = new TableBuilder()
                .borders(true)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);

        TblBorders borders = table.getTblPr().getTblBorders();

        List<CTBorder> all = List.of(
                borders.getTop(),
                borders.getBottom(),
                borders.getLeft(),
                borders.getRight(),
                borders.getInsideH(),
                borders.getInsideV());

        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                assertNotSame(all.get(i), all.get(j));
            }
        }
    }

    @Test
    @DisplayName("Индивидуальная граница переопределяет общую настройку")
    void shouldOverrideDefaultBorderWithIndividualFalse() {
        TableContent content = new TableBuilder()
                .borders(true)
                .tableBorders(new TableBorders(
                        false, null, null, null, null, null))
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);
        TblBorders borders = table.getTblPr().getTblBorders();

        assertEquals(STBorder.NONE, borders.getTop().getVal());
        assertEquals(STBorder.SINGLE, borders.getBottom().getVal());
    }

    @Test
    @DisplayName("Индивидуальная граница переопределяет общий false")
    void shouldOverrideDefaultFalseWithIndividualTrue() {
        TableContent content = new TableBuilder()
                .borders(false)
                .tableBorders(new TableBorders(
                        true, null, null, null, null, null))
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);
        TblBorders borders = table.getTblPr().getTblBorders();

        assertEquals(STBorder.SINGLE, borders.getTop().getVal());
        assertEquals(STBorder.NONE, borders.getBottom().getVal());
        assertEquals(STBorder.NONE, borders.getLeft().getVal());
        assertEquals(STBorder.NONE, borders.getRight().getVal());
        assertEquals(STBorder.NONE, borders.getInsideH().getVal());
        assertEquals(STBorder.NONE, borders.getInsideV().getVal());
    }

    @Test
    @DisplayName("Индивидуальные границы работают без общего значения")
    void shouldApplyIndividualBordersWithoutDefault() {
        TableContent content = new TableBuilder()
                .tableBorders(new TableBorders(
                        true, null, null, null, null, null))
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);
        TblBorders borders = table.getTblPr().getTblBorders();

        assertEquals(STBorder.SINGLE, borders.getTop().getVal());
        assertNull(borders.getBottom());
        assertNull(borders.getLeft());
        assertNull(borders.getRight());
        assertNull(borders.getInsideH());
        assertNull(borders.getInsideV());
    }

    @Test
    @DisplayName("Все шесть границ настраиваются независимо")
    void shouldApplyAllIndividualBorders() {
        TableContent content = new TableBuilder()
                .tableBorders(new TableBorders(
                        true, false, true, false, true, false))
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);
        TblBorders borders = table.getTblPr().getTblBorders();

        assertEquals(STBorder.SINGLE, borders.getTop().getVal());
        assertEquals(STBorder.NONE, borders.getBottom().getVal());
        assertEquals(STBorder.SINGLE, borders.getLeft().getVal());
        assertEquals(STBorder.NONE, borders.getRight().getVal());
        assertEquals(STBorder.SINGLE, borders.getInsideH().getVal());
        assertEquals(STBorder.NONE, borders.getInsideV().getVal());
    }

    @Test
    @DisplayName("При отсутствии настроек границ TblPr не создаётся")
    void shouldNotCreateTblPrWhenAllBordersAreNull() {
        TableContent content = new TableBuilder()
                .tableBorders(new TableBorders(
                        null, null, null, null, null, null))
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);

        assertNull(table.getTblPr());
    }

    @Test
    @DisplayName("Пользовательская толщина границ применяется к sz")
    void shouldApplyCustomBorderSize() {
        BorderSize borderSize = new BorderSize(
                1.0, 1.0, 1.0, 1.0, 1.0, 1.0);

        TableContent content = new TableBuilder()
                .borders(true)
                .borderSize(borderSize)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);
        TblBorders borders = table.getTblPr().getTblBorders();

        assertEquals(BigInteger.valueOf(8), borders.getTop().getSz());
        assertEquals(BigInteger.valueOf(8), borders.getBottom().getSz());
        assertEquals(BigInteger.valueOf(8), borders.getLeft().getSz());
        assertEquals(BigInteger.valueOf(8), borders.getRight().getSz());
        assertEquals(BigInteger.valueOf(8), borders.getInsideH().getSz());
        assertEquals(BigInteger.valueOf(8), borders.getInsideV().getSz());
    }

    @Test
    @DisplayName("Разная толщина для каждой стороны границ")
    void shouldApplyDifferentBorderSizesPerSide() {
        BorderSize borderSize = new BorderSize(
                1.0, 2.0, 3.0, 4.0, 5.0, 6.0);

        TableContent content = new TableBuilder()
                .borders(true)
                .borderSize(borderSize)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);
        TblBorders borders = table.getTblPr().getTblBorders();

        assertEquals(BigInteger.valueOf(8), borders.getTop().getSz());
        assertEquals(BigInteger.valueOf(16), borders.getBottom().getSz());
        assertEquals(BigInteger.valueOf(24), borders.getLeft().getSz());
        assertEquals(BigInteger.valueOf(32), borders.getRight().getSz());
        assertEquals(BigInteger.valueOf(40), borders.getInsideH().getSz());
        assertEquals(BigInteger.valueOf(48), borders.getInsideV().getSz());
    }

    @Test
    @DisplayName("Без пользовательской толщины sz остаётся по умолчанию (4)")
    void shouldUseDefaultBorderSizeWhenNull() {
        TableContent content = new TableBuilder()
                .borders(true)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);
        TblBorders borders = table.getTblPr().getTblBorders();

        assertEquals(BigInteger.valueOf(4), borders.getTop().getSz());
        assertEquals(BigInteger.valueOf(4), borders.getBottom().getSz());
        assertEquals(BigInteger.valueOf(4), borders.getLeft().getSz());
        assertEquals(BigInteger.valueOf(4), borders.getRight().getSz());
        assertEquals(BigInteger.valueOf(4), borders.getInsideH().getSz());
        assertEquals(BigInteger.valueOf(4), borders.getInsideV().getSz());
    }

    @Test
    @DisplayName("Каждая сторона границ получает собственный цвет")
    void shouldApplyIndividualBorderColors() {
        BorderColor borderColor = new BorderColor(
                "FF0000", "00FF00", "0000FF", "FFFF00", "FF00FF", "00FFFF");

        TableContent content = new TableBuilder()
                .borders(true)
                .borderColor(borderColor)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);
        TblBorders borders = table.getTblPr().getTblBorders();

        assertEquals("FF0000", borders.getTop().getColor());
        assertEquals("00FF00", borders.getBottom().getColor());
        assertEquals("0000FF", borders.getLeft().getColor());
        assertEquals("FFFF00", borders.getRight().getColor());
        assertEquals("FF00FF", borders.getInsideH().getColor());
        assertEquals("00FFFF", borders.getInsideV().getColor());
    }

    @Test
    @DisplayName("Без BorderColor включённые границы получают 000000")
    void shouldUseDefaultBlackColorWhenBorderColorIsNull() {
        TableContent content = new TableBuilder()
                .borders(true)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);
        TblBorders borders = table.getTblPr().getTblBorders();

        assertEquals("000000", borders.getTop().getColor());
        assertEquals("000000", borders.getBottom().getColor());
        assertEquals("000000", borders.getLeft().getColor());
        assertEquals("000000", borders.getRight().getColor());
        assertEquals("000000", borders.getInsideH().getColor());
        assertEquals("000000", borders.getInsideV().getColor());
    }

    @Test
    @DisplayName("Для отключённых границ (NONE) цвет не устанавливается")
    void shouldNotSetColorForDisabledBorders() {
        TableContent content = new TableBuilder()
                .borders(false)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);
        TblBorders borders = table.getTblPr().getTblBorders();

        assertNull(borders.getTop().getColor());
        assertNull(borders.getBottom().getColor());
        assertNull(borders.getLeft().getColor());
        assertNull(borders.getRight().getColor());
        assertNull(borders.getInsideH().getColor());
        assertNull(borders.getInsideV().getColor());
    }

    @Test
    @DisplayName("Цвет и толщина применяются одновременно")
    void shouldApplyBorderColorAndSizeTogether() {
        BorderSize borderSize = new BorderSize(
                2.0, 1.0, 1.0, 1.0, 1.0, 1.0);
        BorderColor borderColor = new BorderColor(
                "FF0000", "00FF00", "0000FF", "FFFF00", "FF00FF", "00FFFF");

        TableContent content = new TableBuilder()
                .borders(true)
                .borderSize(borderSize)
                .borderColor(borderColor)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);
        TblBorders borders = table.getTblPr().getTblBorders();

        // Верхняя граница: красная, sz=16 (2.0pt * 8).
        assertEquals("FF0000", borders.getTop().getColor());
        assertEquals(BigInteger.valueOf(16), borders.getTop().getSz());

        // Остальные стороны: свои цвета, sz=8 (1.0pt * 8).
        assertEquals("00FF00", borders.getBottom().getColor());
        assertEquals(BigInteger.valueOf(8), borders.getBottom().getSz());
        assertEquals("0000FF", borders.getLeft().getColor());
        assertEquals(BigInteger.valueOf(8), borders.getLeft().getSz());
    }

    @Test
    void shouldApplyAllTableSettingsTogether() {
        TableContent content = new TableBuilder()
            .width(80.0)
            .alignment(TableAlignment.CENTER)
            .borders(true)
            .build();

        Tbl table = new Docx4jTableApplier().apply(content);

        TblPr properties = table.getTblPr();

        // Ширина
        assertEquals("pct", properties.getTblW().getType());
        assertEquals(BigInteger.valueOf(4000), properties.getTblW().getW());

        // Выравнивание
        assertEquals(
                JcEnumeration.CENTER,
                properties.getJc().getVal()
        );

        // Границы
        TblBorders borders = properties.getTblBorders();

        assertEquals(STBorder.SINGLE, borders.getTop().getVal());
        assertEquals(STBorder.SINGLE, borders.getInsideH().getVal());
    }

    @Test
    @DisplayName("Отступ таблицы записывается в TblPr")
    void shouldApplyTableIndent() {
        TableContent content = new TableBuilder()
                .indent(new TableIndent(BigInteger.valueOf(720)))
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);

        TblWidth tblInd = table.getTblPr().getTblInd();

        assertNotNull(tblInd);
        assertEquals(BigInteger.valueOf(720), tblInd.getW());
        assertEquals(TblWidth.TYPE_DXA, tblInd.getType());
    }

    @Test
    @DisplayName("Интервал между ячейками записывается в TblPr")
    void shouldApplyCellSpacing() {
        TableContent content = new TableBuilder()
                .cellSpacing(new TableCellSpacing(BigInteger.valueOf(120)))
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);

        TblWidth spacing = table.getTblPr().getTblCellSpacing();

        assertNotNull(spacing);
        assertEquals(BigInteger.valueOf(120), spacing.getW());
        assertEquals(TblWidth.TYPE_DXA, spacing.getType());
    }

    @Test
    @DisplayName("Без интервала tblCellSpacing не записывается")
    void shouldNotWriteCellSpacingWhenNull() {
        TableContent content = new TableBuilder()
                .width(80)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);

        assertNotNull(table.getTblPr());
        assertNull(table.getTblPr().getTblCellSpacing());
    }

    @Test
    @DisplayName("Интервал сохраняется вместе с отступом таблицы")
    void shouldCoexistWithTableIndent() {
        TableContent content = new TableBuilder()
                .indent(new TableIndent(BigInteger.valueOf(720)))
                .cellSpacing(new TableCellSpacing(BigInteger.valueOf(120)))
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);
        TblPr tblPr = table.getTblPr();

        assertNotNull(tblPr);
        assertNotNull(tblPr.getTblInd());
        assertNotNull(tblPr.getTblCellSpacing());

        assertEquals(BigInteger.valueOf(720), tblPr.getTblInd().getW());
        assertEquals(TblWidth.TYPE_DXA, tblPr.getTblInd().getType());
        assertEquals(BigInteger.valueOf(120), tblPr.getTblCellSpacing().getW());
        assertEquals(TblWidth.TYPE_DXA, tblPr.getTblCellSpacing().getType());
    }

    @Test
    @DisplayName("Без отступа и других настроек TblPr не создаётся")
    void shouldNotCreateTblPrWhenIndentIsNull() {
        TableContent content = new TableBuilder().build();

        Tbl table = new Docx4jTableApplier().apply(content);

        assertNull(table.getTblPr());
    }

    @Test
    @DisplayName("Отступ сохраняется вместе с другими настройками таблицы")
    void shouldPreserveOtherTblPrPropertiesWhenApplyingIndent() {
        TableContent content = new TableBuilder()
                .width(80)
                .alignment(TableAlignment.CENTER)
                .borders(true)
                .indent(new TableIndent(BigInteger.valueOf(720)))
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);
        TblPr tblPr = table.getTblPr();

        assertNotNull(tblPr);
        assertNotNull(tblPr.getTblW());
        assertNotNull(tblPr.getJc());
        assertNotNull(tblPr.getTblBorders());
        assertNotNull(tblPr.getTblInd());

        assertEquals(BigInteger.valueOf(720), tblPr.getTblInd().getW());
        assertEquals(TblWidth.TYPE_DXA, tblPr.getTblInd().getType());
    }

    @Test
    void shouldApplyColumnsToTblGrid() {
        TableContent content = new TableBuilder()
                .column(30.0)
                .column(70.0)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);

        assertNotNull(table.getTblGrid());
        List<TblGridCol> gridCols = table.getTblGrid().getGridCol();
        assertEquals(2, gridCols.size());

        assertEquals(BigInteger.valueOf(3000), gridCols.get(0).getW());
        assertEquals(BigInteger.valueOf(7000), gridCols.get(1).getW());
    }

    @Test
    void shouldApplyCellWidthsFromColumns() {
        TableCellContent firstCell = new TableCellBuilder()
                .add(new ParagraphBuilder().text("First").build())
                .build();
        TableCellContent secondCell = new TableCellBuilder()
                .add(new ParagraphBuilder().text("Second").build())
                .build();

        TableRowContent row = new TableRowBuilder()
                .add(firstCell)
                .add(secondCell)
                .build();

        TableContent content = new TableBuilder()
                .add(row)
                .column(30.0)
                .column(70.0)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);

        Tr resultRow = (Tr) table.getContent().get(0);
        Tc firstResultCell = (Tc) resultRow.getContent().get(0);
        Tc secondResultCell = (Tc) resultRow.getContent().get(1);

        TblWidth firstWidth = firstResultCell.getTcPr().getTcW();
        assertEquals("pct", firstWidth.getType());
        assertEquals(BigInteger.valueOf(1500), firstWidth.getW());

        TblWidth secondWidth = secondResultCell.getTcPr().getTcW();
        assertEquals("pct", secondWidth.getType());
        assertEquals(BigInteger.valueOf(3500), secondWidth.getW());
    }

    @Test
    @DisplayName("Ширина ячейки с columnSpan равна сумме ширин колонок")
    void shouldApplyCellWidthAsSumOfSpannedColumns() {
        TableCellContent firstCell = new TableCellBuilder()
                .add(new ParagraphBuilder().text("First").build())
                .columnSpan(2)
                .build();
        TableCellContent secondCell = new TableCellBuilder()
                .add(new ParagraphBuilder().text("Second").build())
                .build();

        TableRowContent row = new TableRowBuilder()
                .add(firstCell)
                .add(secondCell)
                .build();

        TableContent content = new TableBuilder()
                .add(row)
                .column(30.0)
                .column(20.0)
                .column(50.0)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);

        Tr resultRow = (Tr) table.getContent().get(0);
        Tc firstResultCell = (Tc) resultRow.getContent().get(0);
        Tc secondResultCell = (Tc) resultRow.getContent().get(1);

        TblWidth firstWidth = firstResultCell.getTcPr().getTcW();
        assertEquals("pct", firstWidth.getType());
        assertEquals(BigInteger.valueOf(2500), firstWidth.getW());

        TblWidth secondWidth = secondResultCell.getTcPr().getTcW();
        assertEquals("pct", secondWidth.getType());
        assertEquals(BigInteger.valueOf(2500), secondWidth.getW());
    }

    @Test
    @DisplayName("Вертикальное выравнивание TOP")
    void shouldApplyTopVerticalAlignment() {
        TableCellContent content = new TableCellContent(
                List.of(),
                CellVerticalAlignment.TOP
        );

        Tc cell = new Docx4jTableApplier().apply(content);

        assertNotNull(cell.getTcPr());
        assertNotNull(cell.getTcPr().getVAlign());
        assertEquals(
                STVerticalJc.TOP,
                cell.getTcPr().getVAlign().getVal()
        );
    }

    @Test
    @DisplayName("Вертикальное выравнивание CENTER")
    void shouldApplyCenterVerticalAlignment() {
        TableCellContent content = new TableCellContent(
                List.of(),
                CellVerticalAlignment.CENTER
        );

        Tc cell = new Docx4jTableApplier().apply(content);

        assertNotNull(cell.getTcPr());
        assertNotNull(cell.getTcPr().getVAlign());
        assertEquals(
                STVerticalJc.CENTER,
                cell.getTcPr().getVAlign().getVal()
        );
    }

    @Test
    @DisplayName("Вертикальное выравнивание BOTTOM")
    void shouldApplyBottomVerticalAlignment() {
        TableCellContent content = new TableCellContent(
                List.of(),
                CellVerticalAlignment.BOTTOM
        );

        Tc cell = new Docx4jTableApplier().apply(content);

        assertNotNull(cell.getTcPr());
        assertNotNull(cell.getTcPr().getVAlign());
        assertEquals(
                STVerticalJc.BOTTOM,
                cell.getTcPr().getVAlign().getVal()
        );
    }

    @Test
    @DisplayName("Ячейка без вертикального выравнивания")
    void shouldNotSetVAlignWhenVerticalAlignmentAbsent() {
        TableCellContent content = new TableCellContent(List.of());

        Tc cell = new Docx4jTableApplier().apply(content);

        if (cell.getTcPr() != null) {
            assertNull(cell.getTcPr().getVAlign());
        }
    }

    @Test
    @DisplayName("columnSpan 2")
    void shouldApplyColumnSpan() {
        TableCellContent content = new TableCellContent(
                List.of(),
                null,
                2
        );

        Tc cell = new Docx4jTableApplier().apply(content);

        assertNotNull(cell.getTcPr());
        assertNotNull(cell.getTcPr().getGridSpan());
        assertEquals(
                BigInteger.valueOf(2),
                cell.getTcPr().getGridSpan().getVal()
        );
    }

    @Test
    @DisplayName("vMerge RESTART")
    void shouldApplyVerticalMergeRestart() {
        TableCellContent content = new TableCellContent(
                List.of(),
                null,
                null,
                CellVerticalMerge.RESTART
        );

        Tc cell = new Docx4jTableApplier().apply(content);

        assertNotNull(cell.getTcPr());
        assertNotNull(cell.getTcPr().getVMerge());
        assertEquals(
                "restart",
                cell.getTcPr().getVMerge().getVal()
        );
    }

    @Test
    @DisplayName("vMerge CONTINUE")
    void shouldApplyVerticalMergeContinue() {
        TableCellContent content = new TableCellContent(
                List.of(),
                null,
                null,
                CellVerticalMerge.CONTINUE
        );

        Tc cell = new Docx4jTableApplier().apply(content);

        assertNotNull(cell.getTcPr());
        assertNotNull(cell.getTcPr().getVMerge());
        assertEquals(
                "continue",
                cell.getTcPr().getVMerge().getVal()
        );
    }

    @Test
    @DisplayName("vMerge не создаётся, когда verticalMerge == null")
    void shouldNotCreateVMergeWhenVerticalMergeAbsent() {
        TableCellContent content = new TableCellContent(
                List.of(),
                null,
                null,
                null
        );

        Tc cell = new Docx4jTableApplier().apply(content);

        if (cell.getTcPr() != null) {
            assertNull(cell.getTcPr().getVMerge());
        }
    }

    @Test
    @DisplayName("Отступы ячейки: все четыре стороны")
    void shouldApplyAllCellMargins() {
        CellMargins margins = new CellMargins(
                BigInteger.valueOf(100),
                BigInteger.valueOf(200),
                BigInteger.valueOf(300),
                BigInteger.valueOf(400));

        TableCellContent content = new TableCellContent(
                List.of(),
                null,
                null,
                null,
                margins);

        Tc cell = new Docx4jTableApplier().apply(content);

        assertNotNull(cell.getTcPr());
        TcMar tcMar = cell.getTcPr().getTcMar();
        assertNotNull(tcMar);

        assertEquals("dxa", tcMar.getTop().getType());
        assertEquals(BigInteger.valueOf(100), tcMar.getTop().getW());

        assertEquals("dxa", tcMar.getRight().getType());
        assertEquals(BigInteger.valueOf(200), tcMar.getRight().getW());

        assertEquals("dxa", tcMar.getBottom().getType());
        assertEquals(BigInteger.valueOf(300), tcMar.getBottom().getW());

        assertEquals("dxa", tcMar.getLeft().getType());
        assertEquals(BigInteger.valueOf(400), tcMar.getLeft().getW());
    }

    @Test
    @DisplayName("Отступы ячейки: задана только одна сторона")
    void shouldApplySingleCellMargin() {
        CellMargins margins = new CellMargins(
                BigInteger.valueOf(100),
                null,
                null,
                null);

        TableCellContent content = new TableCellContent(
                List.of(),
                null,
                null,
                null,
                margins);

        Tc cell = new Docx4jTableApplier().apply(content);

        TcMar tcMar = cell.getTcPr().getTcMar();
        assertNotNull(tcMar);

        assertEquals("dxa", tcMar.getTop().getType());
        assertEquals(BigInteger.valueOf(100), tcMar.getTop().getW());

        assertNull(tcMar.getRight());
        assertNull(tcMar.getBottom());
        assertNull(tcMar.getLeft());
    }

    @Test
    @DisplayName("TcMar не создаётся, когда margins == null")
    void shouldNotCreateTcMarWhenMarginsAbsent() {
        TableCellContent content = new TableCellContent(
                List.of(),
                null,
                null,
                null
        );

        Tc cell = new Docx4jTableApplier().apply(content);

        if (cell.getTcPr() != null) {
            assertNull(cell.getTcPr().getTcMar());
        }
    }

    @Test
    @DisplayName("Каждая сторона отступа создаёт отдельный TblWidth")
    void shouldCreateIndependentMarginWidthObjects() {
        CellMargins margins = new CellMargins(
                BigInteger.valueOf(100),
                BigInteger.valueOf(200),
                BigInteger.valueOf(300),
                BigInteger.valueOf(400));

        TableCellContent content = new TableCellContent(
                List.of(),
                null,
                null,
                null,
                margins);

        Tc cell = new Docx4jTableApplier().apply(content);

        TcMar tcMar = cell.getTcPr().getTcMar();

        List<TblWidth> all = List.of(
                tcMar.getTop(),
                tcMar.getRight(),
                tcMar.getBottom(),
                tcMar.getLeft());

        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                assertNotSame(all.get(i), all.get(j));
            }
        }
    }

    @Test
    @DisplayName("Цвет заливки ячейки записывается в TcPr/Shd/Fill")
    void shouldApplyCellBackgroundColor() {
        TableCellContent content = new TableCellContent(
                List.of(),
                null,
                null,
                null,
                null,
                "FF0000");

        Tc cell = new Docx4jTableApplier().apply(content);

        assertNotNull(cell.getTcPr());
        CTShd shd = cell.getTcPr().getShd();
        assertNotNull(shd);
        assertEquals("FF0000", shd.getFill());
    }

    @Test
    @DisplayName("TcPr не создаётся, когда backgroundColor == null и нет других настроек")
    void shouldNotCreateTcPrWhenBackgroundColorIsNull() {
        TableCellContent content = new TableCellContent(
                List.of(),
                null,
                null,
                null,
                null,
                null);

        Tc cell = new Docx4jTableApplier().apply(content);

        assertNull(cell.getTcPr());
    }

    @Test
    @DisplayName("Заливка не затирает GridSpan, выравнивание и другие свойства TcPr")
    void shouldPreserveOtherCellPropertiesWhenApplyingBackgroundColor() {
        CellMargins margins = new CellMargins(
                BigInteger.valueOf(100),
                BigInteger.valueOf(200),
                BigInteger.valueOf(300),
                BigInteger.valueOf(400));

        TableCellContent content = new TableCellContent(
                List.of(),
                CellVerticalAlignment.TOP,
                2,
                null,
                margins,
                "FF0000");

        Tc cell = new Docx4jTableApplier().apply(content);

        TcPr tcPr = cell.getTcPr();
        assertNotNull(tcPr);

        // Заливка применена.
        assertNotNull(tcPr.getShd());
        assertEquals("FF0000", tcPr.getShd().getFill());

        // GridSpan сохранён.
        assertNotNull(tcPr.getGridSpan());
        assertEquals(BigInteger.valueOf(2), tcPr.getGridSpan().getVal());

        // Вертикальное выравнивание сохранено.
        assertNotNull(tcPr.getVAlign());
        assertEquals(STVerticalJc.TOP, tcPr.getVAlign().getVal());

        // Отступы сохранены.
        assertNotNull(tcPr.getTcMar());
        assertEquals(BigInteger.valueOf(100), tcPr.getTcMar().getTop().getW());
    }

    @Test
    @DisplayName("Высота строки: правило AUTO")
    void shouldApplyRowHeightAuto() {
        assertRowHeight(RowHeightRule.AUTO, STHeightRule.AUTO);
    }

    @Test
    @DisplayName("Высота строки: правило AT_LEAST")
    void shouldApplyRowHeightAtLeast() {
        assertRowHeight(RowHeightRule.AT_LEAST, STHeightRule.AT_LEAST);
    }

    @Test
    @DisplayName("Высота строки: правило EXACT")
    void shouldApplyRowHeightExact() {
        assertRowHeight(RowHeightRule.EXACT, STHeightRule.EXACT);
    }

    @Test
    @DisplayName("TrPr не создаётся, когда RowHeight == null")
    void shouldNotCreateTrPrWhenHeightAbsent() {
        TableRowContent rowContent = new TableRowBuilder().build();

        Tr row = new Docx4jTableApplier().apply(rowContent);

        assertNull(row.getTrPr());
    }

    @Test
    @DisplayName("Существующий TrPr дополняется, а не заменяется")
    void shouldSupplementExistingTrPr() throws Exception {
        Docx4jTableApplier applier = new Docx4jTableApplier();
        org.docx4j.wml.ObjectFactory factory =
                org.docx4j.jaxb.Context.getWmlObjectFactory();

        Tr row = factory.createTr();

        // Предварительно заполняем TrPr чужим свойством строки (cantSplit).
        TrPr existingTrPr = factory.createTrPr();
        BooleanDefaultTrue cantSplit = factory.createBooleanDefaultTrue();
        existingTrPr.getCnfStyleOrDivIdOrGridBefore()
                .add(factory.createCTTrPrBaseCantSplit(cantSplit));
        row.setTrPr(existingTrPr);

        RowHeight height = new RowHeight(
                BigInteger.valueOf(600), RowHeightRule.EXACT);

        Method applyRowHeight = Docx4jTableApplier.class.getDeclaredMethod(
                "applyRowHeight", Tr.class, RowHeight.class);
        applyRowHeight.setAccessible(true);
        applyRowHeight.invoke(applier, row, height);

        // TrPr не заменён — тот же объект.
        assertSame(existingTrPr, row.getTrPr());

        // Чужое свойство сохранено, высота добавлена рядом.
        List<JAXBElement<?>> items = row.getTrPr().getCnfStyleOrDivIdOrGridBefore();
        assertEquals(2, items.size());
        assertEquals("cantSplit", items.get(0).getName().getLocalPart());
        assertEquals("trHeight", items.get(1).getName().getLocalPart());

        CTHeight applied = extractTrHeight(row.getTrPr());
        assertNotNull(applied);
        assertEquals(BigInteger.valueOf(600), applied.getVal());
        assertEquals(STHeightRule.EXACT, applied.getHRule());
    }

    @Test
    @DisplayName("Повтор заголовка: true")
    void shouldApplyRepeatHeaderTrue() {
        TableRowContent rowContent = new TableRowBuilder()
                .repeatHeader(true)
                .build();

        Tr row = new Docx4jTableApplier().apply(rowContent);

        assertNotNull(row.getTrPr());
        assertEquals(Boolean.TRUE, extractTblHeader(row.getTrPr()));
    }

    @Test
    @DisplayName("Повтор заголовка: false")
    void shouldApplyRepeatHeaderFalse() {
        TableRowContent rowContent = new TableRowBuilder()
                .repeatHeader(false)
                .build();

        Tr row = new Docx4jTableApplier().apply(rowContent);

        assertNotNull(row.getTrPr());
        assertEquals(Boolean.FALSE, extractTblHeader(row.getTrPr()));
    }

    @Test
    @DisplayName("TrPr не создаётся, когда repeatHeader == null")
    void shouldNotCreateTrPrWhenRepeatHeaderAbsent() {
        TableRowContent rowContent = new TableRowBuilder().build();

        Tr row = new Docx4jTableApplier().apply(rowContent);

        assertNull(row.getTrPr());
    }

    @Test
    @DisplayName("repeatHeader и высота сосуществуют в одном TrPr")
    void shouldCoexistWithRowHeight() {
        RowHeight height = new RowHeight(
                BigInteger.valueOf(500), RowHeightRule.EXACT);

        TableRowContent rowContent = new TableRowBuilder()
                .height(height)
                .repeatHeader(true)
                .build();

        Tr row = new Docx4jTableApplier().apply(rowContent);

        TrPr trPr = row.getTrPr();
        assertNotNull(trPr);

        CTHeight appliedHeight = extractTrHeight(trPr);
        assertNotNull(appliedHeight);
        assertEquals(BigInteger.valueOf(500), appliedHeight.getVal());
        assertEquals(STHeightRule.EXACT, appliedHeight.getHRule());

        assertEquals(Boolean.TRUE, extractTblHeader(trPr));
    }

    @Test
    @DisplayName("Запрет разрыва: true")
    void shouldApplyCantSplitTrue() {
        TableRowContent rowContent = new TableRowBuilder()
                .cantSplit(true)
                .build();

        Tr row = new Docx4jTableApplier().apply(rowContent);

        assertNotNull(row.getTrPr());
        assertEquals(Boolean.TRUE, extractCantSplit(row.getTrPr()));
    }

    @Test
    @DisplayName("Запрет разрыва: false")
    void shouldApplyCantSplitFalse() {
        TableRowContent rowContent = new TableRowBuilder()
                .cantSplit(false)
                .build();

        Tr row = new Docx4jTableApplier().apply(rowContent);

        assertNotNull(row.getTrPr());
        assertEquals(Boolean.FALSE, extractCantSplit(row.getTrPr()));
    }

    @Test
    @DisplayName("TrPr не создаётся, когда cantSplit == null")
    void shouldNotCreateTrPrWhenCantSplitAbsent() {
        TableRowContent rowContent = new TableRowBuilder().build();

        Tr row = new Docx4jTableApplier().apply(rowContent);

        assertNull(row.getTrPr());
    }

    @Test
    @DisplayName("cantSplit, repeatHeader и высота сосуществуют в одном TrPr")
    void shouldCoexistWithRepeatHeaderAndRowHeight() {
        RowHeight height = new RowHeight(
                BigInteger.valueOf(500), RowHeightRule.EXACT);

        TableRowContent rowContent = new TableRowBuilder()
                .height(height)
                .repeatHeader(true)
                .cantSplit(true)
                .build();

        Tr row = new Docx4jTableApplier().apply(rowContent);

        TrPr trPr = row.getTrPr();
        assertNotNull(trPr);

        // Все три свойства присутствуют и не затирают друг друга.
        CTHeight appliedHeight = extractTrHeight(trPr);
        assertNotNull(appliedHeight);
        assertEquals(BigInteger.valueOf(500), appliedHeight.getVal());
        assertEquals(STHeightRule.EXACT, appliedHeight.getHRule());

        assertEquals(Boolean.TRUE, extractTblHeader(trPr));
        assertEquals(Boolean.TRUE, extractCantSplit(trPr));

        // В choice-списке ровно три элемента.
        assertEquals(3, trPr.getCnfStyleOrDivIdOrGridBefore().size());
    }

    private Boolean extractCantSplit(TrPr trPr) {
        for (JAXBElement<?> element : trPr.getCnfStyleOrDivIdOrGridBefore()) {
            if ("cantSplit".equals(element.getName().getLocalPart())) {
                return ((BooleanDefaultTrue) element.getValue()).isVal();
            }
        }
        return null;
    }

    private Boolean extractTblHeader(TrPr trPr) {
        for (JAXBElement<?> element : trPr.getCnfStyleOrDivIdOrGridBefore()) {
            if ("tblHeader".equals(element.getName().getLocalPart())) {
                return ((BooleanDefaultTrue) element.getValue()).isVal();
            }
        }
        return null;
    }

    private void assertRowHeight(RowHeightRule rule, STHeightRule expected) {
        RowHeight height = new RowHeight(BigInteger.valueOf(500), rule);

        TableRowContent rowContent = new TableRowBuilder()
                .height(height)
                .build();

        Tr row = new Docx4jTableApplier().apply(rowContent);

        assertNotNull(row.getTrPr());
        CTHeight applied = extractTrHeight(row.getTrPr());
        assertNotNull(applied);
        assertEquals(BigInteger.valueOf(500), applied.getVal());
        assertEquals(expected, applied.getHRule());
    }

    private CTHeight extractTrHeight(TrPr trPr) {
        for (JAXBElement<?> element : trPr.getCnfStyleOrDivIdOrGridBefore()) {
            if ("trHeight".equals(element.getName().getLocalPart())) {
                return (CTHeight) element.getValue();
            }
        }
        return null;
    }

    private void assertTableAlignment(
            TableAlignment alignment,
            JcEnumeration expected) {
        TableContent content = new TableBuilder()
                .alignment(alignment)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);

        assertNotNull(table.getTblPr());
        assertNotNull(table.getTblPr().getJc());
        assertEquals(expected, table.getTblPr().getJc().getVal());
    }

    @Test
    @DisplayName("Позиция не задана — tblpPr отсутствует")
    void shouldNotCreateTblPPrWhenPositionNotSet() {
        TableContent content = new TableBuilder().build();

        Tbl table = new Docx4jTableApplier().apply(content);

        if (table.getTblPr() != null) {
            assertNull(table.getTblPr().getTblpPr());
        }
    }

    @Test
    @DisplayName("vertAnchor=page, 660 pt -> tblpY=13200")
    void shouldApplyVerticalPositionPage() {
        TableContent content = new TableBuilder()
                .verticalPositionPt(660, RelativeVerticalPosition.PAGE)
                .build();

        CTTblPPr tblpPr = applyAndGetTblPPr(content);

        assertEquals(BigInteger.valueOf(13200), tblpPr.getTblpY());
        assertEquals(STVAnchor.PAGE, tblpPr.getVertAnchor());
        assertNull(tblpPr.getTblpYSpec());
    }

    @Test
    @DisplayName("vertAnchor=margin, 0 pt -> tblpY=0")
    void shouldApplyVerticalPositionMarginZero() {
        TableContent content = new TableBuilder()
                .verticalPositionPt(0, RelativeVerticalPosition.MARGIN)
                .build();

        CTTblPPr tblpPr = applyAndGetTblPPr(content);

        assertEquals(BigInteger.valueOf(0), tblpPr.getTblpY());
        assertEquals(STVAnchor.MARGIN, tblpPr.getVertAnchor());
    }

    @Test
    @DisplayName("vertAnchor=text, -10 pt -> tblpY=-200")
    void shouldApplyVerticalPositionTextNegative() {
        TableContent content = new TableBuilder()
                .verticalPositionPt(-10, RelativeVerticalPosition.TEXT)
                .build();

        CTTblPPr tblpPr = applyAndGetTblPPr(content);

        assertEquals(BigInteger.valueOf(-200), tblpPr.getTblpY());
        assertEquals(STVAnchor.TEXT, tblpPr.getVertAnchor());
    }

    @Test
    @DisplayName("Существующие атрибуты tblpPr сохраняются")
    void shouldPreserveExistingTblPPrAttributes() {
        TableContent content = new TableBuilder()
                .verticalPositionPt(10, RelativeVerticalPosition.PAGE)
                .build();

        Tbl table = new Docx4jTableApplier().apply(content);
        assertNotNull(table.getTblPr());
        CTTblPPr tblpPr = table.getTblPr().getTblpPr();
        assertNotNull(tblpPr);

        tblpPr.setLeftFromText(BigInteger.valueOf(50));

        // Повторное применение не должно затирать левосторонний отступ.
        new Docx4jTableApplier().apply(content);
        assertEquals(BigInteger.valueOf(50), tblpPr.getLeftFromText());
    }

    private CTTblPPr applyAndGetTblPPr(TableContent content) {
        Tbl table = new Docx4jTableApplier().apply(content);

        assertNotNull(table.getTblPr());
        assertNotNull(table.getTblPr().getTblpPr());
        return table.getTblPr().getTblpPr();
    }
}
