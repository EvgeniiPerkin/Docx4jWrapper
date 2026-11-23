package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.docx4j.wml.P;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Tr;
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
    void shouldAddEmptyParagraphToEmptyCell() {
        TableCellContent cellContent = new TableCellBuilder().build();

        Tc cell = new Docx4jTableApplier().apply(cellContent);

        assertNotNull(cell);
        assertEquals(1, cell.getContent().size());
        assertInstanceOf(P.class, cell.getContent().get(0));
    }
}
