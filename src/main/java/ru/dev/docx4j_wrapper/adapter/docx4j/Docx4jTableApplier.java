package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.Objects;

import ru.dev.docx4j_wrapper.content.ContentBlock;
import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;

import org.docx4j.jaxb.Context;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Tr;

public final class Docx4jTableApplier {

    private final Docx4jContentApplier contentApplier;

    public Docx4jTableApplier() {
        // Передаём this, чтобы вложенные таблицы обрабатывал тот же applier,
        // а не новый (иначе no-arg конструкторы уходят в бесконечную рекурсию).
        this.contentApplier = new Docx4jContentApplier(
            new Docx4jParagraphApplier(), this);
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

        return row;
    }

    public Tbl apply(TableContent tableContent) {
        Objects.requireNonNull(tableContent, "TableContent must not be null");

        ObjectFactory factory = Context.getWmlObjectFactory();
        Tbl table = factory.createTbl();

        for (TableRowContent rowContent : tableContent.getRows()) {
            table.getContent().add(apply(rowContent));
        }

        return table;
    }
}
