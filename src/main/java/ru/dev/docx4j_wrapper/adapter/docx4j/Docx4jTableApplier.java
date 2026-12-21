package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.math.BigInteger;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.content.ContentBlock;
import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;
import ru.dev.docx4j_wrapper.settings.BorderColor;
import ru.dev.docx4j_wrapper.settings.BorderSize;
import ru.dev.docx4j_wrapper.settings.CellMargins;
import ru.dev.docx4j_wrapper.settings.RowHeight;
import ru.dev.docx4j_wrapper.settings.TableCellSpacing;
import ru.dev.docx4j_wrapper.settings.TableColumnSettings;
import ru.dev.docx4j_wrapper.settings.TableIndent;
import ru.dev.docx4j_wrapper.settings.TablePosition;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalAlignment;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalMerge;
import ru.dev.docx4j_wrapper.settings.enums.RowHeightRule;
import ru.dev.docx4j_wrapper.settings.enums.TableAlignment;

import org.docx4j.jaxb.Context;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.CTBorder;
import org.docx4j.wml.CTHeight;
import org.docx4j.wml.CTShd;
import org.docx4j.wml.CTTblPPr;
import org.docx4j.wml.CTVerticalJc;
import org.docx4j.wml.Jc;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.STBorder;
import org.docx4j.wml.STHeightRule;
import org.docx4j.wml.STShd;
import org.docx4j.wml.STVAnchor;
import org.docx4j.wml.STVerticalJc;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.TblBorders;
import org.docx4j.wml.TblGrid;
import org.docx4j.wml.TblGridCol;
import org.docx4j.wml.TblPr;
import org.docx4j.wml.TblWidth;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Tr;
import org.docx4j.wml.TrPr;
import org.docx4j.wml.TcMar;
import org.docx4j.wml.TcPr;
import org.docx4j.wml.TcPrInner;

/**
 * Применяет таблицу модели ({@code TableContent}) к wml ({@code w:tbl}).
 *
 * <p>Границы, ширины, объединения, высота строки, отступы ячеек,
 * заливки. Передаёт {@code this} в {@link Docx4jContentApplier} для
 * вложенных таблиц (иначе бесконечная рекурсия).</p>
 */
public final class Docx4jTableApplier {

    private final Docx4jContentApplier contentApplier;

    public Docx4jTableApplier() {
        // Передаём this, чтобы вложенные таблицы обрабатывал тот же applier,
        // а не новый (иначе no-arg конструкторы уходят в бесконечную рекурсию).
        this.contentApplier = new Docx4jContentApplier(
            new Docx4jParagraphApplier(), this);
    }

    /**
     * Создаёт applier таблиц, в котором абзацы ячеек знают реестр
     * стилей документа (тот же {@code paragraphApplier}, что и у
     * внешних абзацев).
     */
    public Docx4jTableApplier(Docx4jParagraphApplier paragraphApplier) {
        Objects.requireNonNull(
            paragraphApplier,
            "ParagraphApplier must not be null");
        // Передаём this — вложенные таблицы обрабатывает этот же applier.
        this.contentApplier = new Docx4jContentApplier(
            paragraphApplier, this);
    }

    public Docx4jTableApplier(Docx4jContentApplier contentApplier) {
        this.contentApplier = Objects.requireNonNull(
            contentApplier,
            "ContentApplier must not be null");
    }

    public Tc apply(TableCellContent cellContent) {
        Objects.requireNonNull(cellContent, "TableCellContent must not be null");

        ObjectFactory factory = Context.getWmlObjectFactory();
        Tc cell = factory.createTc();

        applyVerticalAlignment(cell, cellContent.getVerticalAlignment());

        Integer columnSpan = cellContent.getColumnSpan();

        if (columnSpan != null && columnSpan > 1) {
            TcPr tcPr = cell.getTcPr();
            if (tcPr == null) {
                tcPr = factory.createTcPr();
                cell.setTcPr(tcPr);
            }

            TcPrInner.GridSpan gridSpan = factory.createTcPrInnerGridSpan();
            gridSpan.setVal(BigInteger.valueOf(columnSpan));
            tcPr.setGridSpan(gridSpan);
        }

        applyVerticalMerge(cell, cellContent.getVerticalMerge());

        applyCellMargins(cell, cellContent.getMargins());

        applyBackgroundColor(cell, cellContent.getBackgroundColor());

        for (ContentBlock block : cellContent.getContent()) {
            cell.getContent().add(contentApplier.apply(block));
        }

        // Ячейка Word должна содержать хотя бы один абзац.
        if (cell.getContent().isEmpty()) {
            cell.getContent().add(factory.createP());
        }

        return cell;
    }

    public Tr apply(TableRowContent rowContent) {
        Objects.requireNonNull(rowContent, "TableRowContent must not be null");

        ObjectFactory factory = Context.getWmlObjectFactory();
        Tr row = factory.createTr();

        for (TableCellContent cellContent : rowContent.getCells()) {
            row.getContent().add(apply(cellContent));
        }

        applyRowHeight(row, rowContent.getHeight());
        applyRepeatHeader(row, rowContent.getRepeatHeader());
        applyCantSplit(row, rowContent.getCantSplit());

        return row;
    }

    public Tbl apply(TableContent tableContent) {
        Objects.requireNonNull(tableContent, "TableContent must not be null");

        ObjectFactory factory = Context.getWmlObjectFactory();
        Tbl table = factory.createTbl();

        if (tableContent.getSettings() != null) {
            if (tableContent.getSettings().getWidthCm() != null) {
                applyWidthCm(table, tableContent.getSettings().getWidthCm());
            } else {
                applyWidth(table, tableContent.getSettings().getWidth());
            }
            applyAlignment(table, tableContent.getSettings().getAlignment());
            applyBorders(
                    table,
                    tableContent.getSettings().getBorders(),
                    tableContent.getSettings().getTableBorders(),
                    tableContent.getSettings().getBorderSize(),
                    tableContent.getSettings().getBorderColor()
            );
            applyTableIndent(table, tableContent.getSettings().getIndent());
            applyCellSpacing(table, tableContent.getSettings().getCellSpacing());
            applyTablePosition(table, tableContent.getSettings().getPosition());
        }
        
        applyColumns(table, tableContent.getColumns(),
                tableContent.getSettings() == null
                        ? null
                        : tableContent.getSettings().getWidthCm());

        for (TableRowContent rowContent : tableContent.getRows()) {
            if (tableContent.getColumns().isEmpty()) {
                table.getContent().add(apply(rowContent));
            } else {
                table.getContent().add(
                    apply(rowContent, tableContent.getColumns()));
            }
        }

        return table;
    }

    private void applyWidth(Tbl table, Double width) {
        if (width == null) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        TblPr tblPr = table.getTblPr();
        if (tblPr == null) {
            tblPr = factory.createTblPr();
            table.setTblPr(tblPr);
        }

        TblWidth tblWidth = factory.createTblWidth();
        tblWidth.setType("pct");
        tblWidth.setW(BigInteger.valueOf(Math.round(width * 50)));

        tblPr.setTblW(tblWidth);
    }

    private void applyWidthCm(Tbl table, Double widthCm) {
        if (widthCm == null) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        TblPr tblPr = table.getTblPr();
        if (tblPr == null) {
            tblPr = factory.createTblPr();
            table.setTblPr(tblPr);
        }

        TblWidth tblWidth = factory.createTblWidth();
        tblWidth.setType(TblWidth.TYPE_DXA);
        tblWidth.setW(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(widthCm)));

        tblPr.setTblW(tblWidth);
    }

    private void applyAlignment(Tbl table, TableAlignment alignment) {
        if (alignment == null) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        TblPr tblPr = table.getTblPr();
        if (tblPr == null) {
            tblPr = factory.createTblPr();
            table.setTblPr(tblPr);
        }

        Jc jc = factory.createJc();

        switch (alignment) {
            case LEFT:
                jc.setVal(JcEnumeration.LEFT);
                break;
            case CENTER:
                jc.setVal(JcEnumeration.CENTER);
                break;
            case RIGHT:
                jc.setVal(JcEnumeration.RIGHT);
                break;
            default:
                throw new IllegalArgumentException(
                        "Unsupported table alignment: " + alignment);
        }

        tblPr.setJc(jc);
    }

    private void applyBorders(
            Tbl table,
            Boolean defaultBorders,
            ru.dev.docx4j_wrapper.settings.TableBorders individualBorders,
            BorderSize borderSize,
            BorderColor borderColor) {

        Boolean topEffective = effectiveBorder(
                individualBorders != null ? individualBorders.getTop() : null,
                defaultBorders);
        Boolean bottomEffective = effectiveBorder(
                individualBorders != null ? individualBorders.getBottom() : null,
                defaultBorders);
        Boolean leftEffective = effectiveBorder(
                individualBorders != null ? individualBorders.getLeft() : null,
                defaultBorders);
        Boolean rightEffective = effectiveBorder(
                individualBorders != null ? individualBorders.getRight() : null,
                defaultBorders);
        Boolean insideHEffective = effectiveBorder(
                individualBorders != null ? individualBorders.getInsideH() : null,
                defaultBorders);
        Boolean insideVEffective = effectiveBorder(
                individualBorders != null ? individualBorders.getInsideV() : null,
                defaultBorders);

        if (topEffective == null && bottomEffective == null && leftEffective == null
                && rightEffective == null && insideHEffective == null
                && insideVEffective == null) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        TblPr tblPr = table.getTblPr();
        if (tblPr == null) {
            tblPr = factory.createTblPr();
            table.setTblPr(tblPr);
        }

        TblBorders tblBorders = factory.createTblBorders();

        if (topEffective != null) {
            tblBorders.setTop(createBorder(
                    factory,
                    topEffective,
                    borderSize != null ? borderSize.getTop() : null,
                    borderColor != null ? borderColor.getTop() : null
            ));
        }
        if (bottomEffective != null) {
            tblBorders.setBottom(createBorder(
                    factory,
                    bottomEffective,
                    borderSize != null ? borderSize.getBottom() : null,
                    borderColor != null ? borderColor.getBottom() : null
            ));
        }
        if (leftEffective != null) {
            tblBorders.setLeft(createBorder(
                    factory,
                    leftEffective,
                    borderSize != null ? borderSize.getLeft() : null,
                    borderColor != null ? borderColor.getLeft() : null
            ));
        }
        if (rightEffective != null) {
            tblBorders.setRight(createBorder(
                    factory,
                    rightEffective,
                    borderSize != null ? borderSize.getRight() : null,
                    borderColor != null ? borderColor.getRight() : null
            ));
        }
        if (insideHEffective != null) {
            tblBorders.setInsideH(createBorder(
                    factory,
                    insideHEffective,
                    borderSize != null ? borderSize.getInsideH() : null,
                    borderColor != null ? borderColor.getInsideH() : null
            ));
        }
        if (insideVEffective != null) {
            tblBorders.setInsideV(createBorder(
                    factory,
                    insideVEffective,
                    borderSize != null ? borderSize.getInsideV() : null,
                    borderColor != null ? borderColor.getInsideV() : null
            ));
        }

        tblPr.setTblBorders(tblBorders);
    }

    private Boolean effectiveBorder(Boolean individual, Boolean defaultBorders) {
        return individual != null ? individual : defaultBorders;
    }

    private void applyTableIndent(Tbl table, TableIndent indent) {
        if (indent == null) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        TblPr tblPr = table.getTblPr();
        if (tblPr == null) {
            tblPr = factory.createTblPr();
            table.setTblPr(tblPr);
        }

        TblWidth tblInd = factory.createTblWidth();
        tblInd.setW(indent.getValue());
        tblInd.setType(TblWidth.TYPE_DXA);

        tblPr.setTblInd(tblInd);
    }

    /**
     * Применяет вертикальное позиционирование плавающей таблицы (w:tblpPr).
     *
     * <p>Вертикальная координата переводится из пунктов в twips.
     * Существующие атрибуты CTTblPPr сохраняются.</p>
     */
    private void applyTablePosition(Tbl table, TablePosition position) {
        if (position == null) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        TblPr tblPr = table.getTblPr();
        if (tblPr == null) {
            tblPr = factory.createTblPr();
            table.setTblPr(tblPr);
        }

        CTTblPPr tblpPr = tblPr.getTblpPr();
        if (tblpPr == null) {
            tblpPr = factory.createCTTblPPr();
            tblPr.setTblpPr(tblpPr);
        }

        long verticalPositionDxa =
                Docx4jUnitConverter.ptToDxa(position.getVerticalPositionPt());

        tblpPr.setTblpY(BigInteger.valueOf(verticalPositionDxa));

        STVAnchor anchor = switch (position.getRelativeVerticalPosition()) {
            case PAGE -> STVAnchor.PAGE;
            case MARGIN -> STVAnchor.MARGIN;
            case TEXT -> STVAnchor.TEXT;
        };

        tblpPr.setVertAnchor(anchor);

        // Числовая координата tblpY и позиция tblpYSpec взаимоисключающие.
        tblpPr.setTblpYSpec(null);
    }

    private void applyCellSpacing(Tbl table, TableCellSpacing cellSpacing) {
        if (cellSpacing == null) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        TblPr tblPr = table.getTblPr();
        if (tblPr == null) {
            tblPr = factory.createTblPr();
            table.setTblPr(tblPr);
        }

        TblWidth tblCellSpacing = factory.createTblWidth();
        tblCellSpacing.setW(cellSpacing.getValue());
        tblCellSpacing.setType(TblWidth.TYPE_DXA);

        tblPr.setTblCellSpacing(tblCellSpacing);
    }

    private CTBorder createBorder(
            ObjectFactory factory,
            boolean enabled,
            Double sizePt,
            String color) {

        CTBorder border = factory.createCTBorder();

        if (enabled) {
            border.setVal(STBorder.SINGLE);

            long size = sizePt != null
                    ? Docx4jUnitConverter.ptToBorderSize(sizePt)
                    : 4L;

            border.setSz(BigInteger.valueOf(size));
            border.setColor(color != null ? color : "000000");
        } else {
            border.setVal(STBorder.NONE);
        }

        return border;
    }
    
    private void applyColumns(
            Tbl table,
            List<TableColumnSettings> columns,
            Double widthCm) {

        if (columns == null || columns.isEmpty()) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();
        TblGrid grid = factory.createTblGrid();

        if (widthCm != null) {
            // Абсолютная ширина таблицы: сетка в dxa, последняя колонка
            // получает остаток, чтобы сумма была точной.
            long total = Docx4jUnitConverter.cmToDxa(widthCm);
            long assigned = 0;

            for (int i = 0; i < columns.size(); i++) {
                long columnWidth;

                if (i == columns.size() - 1) {
                    columnWidth = total - assigned;
                } else {
                    columnWidth = Math.round(
                            columns.get(i).getWidth() / 100.0 * total);
                    assigned += columnWidth;
                }

                TblGridCol gridCol = factory.createTblGridCol();
                gridCol.setW(BigInteger.valueOf(columnWidth));

                grid.getGridCol().add(gridCol);
            }
        } else {
            for (TableColumnSettings column : columns) {
                TblGridCol gridCol = factory.createTblGridCol();

                long width = Math.round(column.getWidth() * 100);
                gridCol.setW(BigInteger.valueOf(width));

                grid.getGridCol().add(gridCol);
            }
        }

        table.setTblGrid(grid);
    }

    private void applyCellWidth(Tc cell, Double width) {
        if (width == null) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        TcPr tcPr = cell.getTcPr();
        if (tcPr == null) {
            tcPr = factory.createTcPr();
            cell.setTcPr(tcPr);
        }

        TblWidth tcWidth = factory.createTblWidth();
        tcWidth.setType("pct");
        tcWidth.setW(BigInteger.valueOf(Math.round(width * 50)));

        tcPr.setTcW(tcWidth);
    }

    private Tr apply(
            TableRowContent rowContent,
            List<TableColumnSettings> columns) {

        Objects.requireNonNull(rowContent, "TableRowContent must not be null");

        ObjectFactory factory = Context.getWmlObjectFactory();
        Tr row = factory.createTr();

        List<TableCellContent> cells = rowContent.getCells();

        int columnIndex = 0;

        for (TableCellContent cellContent : cells) {
            Tc cell = apply(cellContent);

            int span = cellContent.getColumnSpan() == null
                    ? 1
                    : cellContent.getColumnSpan();

            if (columnIndex < columns.size()) {
                double totalWidth = 0;
                for (int i = columnIndex;
                        i < columnIndex + span && i < columns.size();
                        i++) {
                    totalWidth += columns.get(i).getWidth();
                }

                applyCellWidth(cell, totalWidth);
            }

            columnIndex += span;

            row.getContent().add(cell);
        }

        applyRowHeight(row, rowContent.getHeight());
        applyRepeatHeader(row, rowContent.getRepeatHeader());
        applyCantSplit(row, rowContent.getCantSplit());

        return row;
    }

    private void applyVerticalMerge(Tc cell, CellVerticalMerge verticalMerge) {
        if (verticalMerge == null) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        TcPr tcPr = cell.getTcPr();
        if (tcPr == null) {
            tcPr = factory.createTcPr();
            cell.setTcPr(tcPr);
        }

        TcPrInner.VMerge vMerge = factory.createTcPrInnerVMerge();

        if (verticalMerge == CellVerticalMerge.RESTART) {
            vMerge.setVal("restart");
        } else {
            vMerge.setVal("continue");
        }

        tcPr.setVMerge(vMerge);
    }

    private void applyCellMargins(Tc cell, CellMargins margins) {
        if (margins == null) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        TcPr tcPr = cell.getTcPr();
        if (tcPr == null) {
            tcPr = factory.createTcPr();
            cell.setTcPr(tcPr);
        }

        TcMar tcMar = tcPr.getTcMar();
        if (tcMar == null) {
            tcMar = factory.createTcMar();
            tcPr.setTcMar(tcMar);
        }

        if (margins.getTop() != null) {
            tcMar.setTop(createMarginWidth(factory, margins.getTop()));
        }
        if (margins.getRight() != null) {
            tcMar.setRight(createMarginWidth(factory, margins.getRight()));
        }
        if (margins.getBottom() != null) {
            tcMar.setBottom(createMarginWidth(factory, margins.getBottom()));
        }
        if (margins.getLeft() != null) {
            tcMar.setLeft(createMarginWidth(factory, margins.getLeft()));
        }
    }

    private void applyBackgroundColor(Tc cell, String backgroundColor) {
        if (backgroundColor == null) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        TcPr tcPr = cell.getTcPr();
        if (tcPr == null) {
            tcPr = factory.createTcPr();
            cell.setTcPr(tcPr);
        }

        CTShd shd = factory.createCTShd();
        shd.setVal(STShd.CLEAR);
        shd.setColor("auto");
        shd.setFill(backgroundColor);

        tcPr.setShd(shd);
    }

    private TblWidth createMarginWidth(ObjectFactory factory, BigInteger value) {
        TblWidth width = factory.createTblWidth();
        width.setType(TblWidth.TYPE_DXA);
        width.setW(value);
        return width;
    }

    private void applyRowHeight(Tr row, RowHeight height) {
        if (height == null) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        TrPr trPr = row.getTrPr();
        if (trPr == null) {
            trPr = factory.createTrPr();
            row.setTrPr(trPr);
        }

        CTHeight ctHeight = factory.createCTHeight();
        ctHeight.setVal(height.getValue());
        ctHeight.setHRule(toStHeightRule(height.getRule()));

        trPr.getCnfStyleOrDivIdOrGridBefore()
                .add(factory.createCTTrPrBaseTrHeight(ctHeight));
    }

    private void applyRepeatHeader(Tr row, Boolean repeatHeader) {
        if (repeatHeader == null) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        TrPr trPr = row.getTrPr();
        if (trPr == null) {
            trPr = factory.createTrPr();
            row.setTrPr(trPr);
        }

        BooleanDefaultTrue tblHeader = factory.createBooleanDefaultTrue();
        tblHeader.setVal(repeatHeader);

        trPr.getCnfStyleOrDivIdOrGridBefore()
                .add(factory.createCTTrPrBaseTblHeader(tblHeader));
    }

    private void applyCantSplit(Tr row, Boolean cantSplit) {
        if (cantSplit == null) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        TrPr trPr = row.getTrPr();
        if (trPr == null) {
            trPr = factory.createTrPr();
            row.setTrPr(trPr);
        }

        BooleanDefaultTrue cantSplitElement = factory.createBooleanDefaultTrue();
        cantSplitElement.setVal(cantSplit);

        trPr.getCnfStyleOrDivIdOrGridBefore()
                .add(factory.createCTTrPrBaseCantSplit(cantSplitElement));
    }

    private STHeightRule toStHeightRule(RowHeightRule rule) {
        if (rule == null) {
            return STHeightRule.AUTO;
        }
        switch (rule) {
            case AT_LEAST:
                return STHeightRule.AT_LEAST;
            case EXACT:
                return STHeightRule.EXACT;
            case AUTO:
            default:
                return STHeightRule.AUTO;
        }
    }

    private void applyVerticalAlignment(Tc cell, CellVerticalAlignment alignment) {

        if (alignment == null) {
            return;
        }

        TcPr tcPr = cell.getTcPr();
        if (tcPr == null) {
            tcPr = new TcPr();
            cell.setTcPr(tcPr);
        }

        CTVerticalJc verticalJc = new CTVerticalJc();

        switch (alignment) {
            case TOP:
                verticalJc.setVal(STVerticalJc.TOP);
                break;
            case CENTER:
                verticalJc.setVal(STVerticalJc.CENTER);
                break;
            case BOTTOM:
                verticalJc.setVal(STVerticalJc.BOTTOM);
                break;
            default:
                throw new IllegalArgumentException("Unsupported vertical alignment: " + alignment);
        }

        tcPr.setVAlign(verticalJc);
    }
}
