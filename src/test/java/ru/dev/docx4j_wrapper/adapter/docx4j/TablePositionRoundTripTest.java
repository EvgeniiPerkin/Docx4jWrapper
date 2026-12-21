package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.OutputStream;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;

import jakarta.xml.bind.JAXBElement;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.CTTblPPr;
import org.docx4j.wml.STVAnchor;
import org.docx4j.wml.Tbl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.TableBuilder;
import ru.dev.docx4j_wrapper.builder.TableCellBuilder;
import ru.dev.docx4j_wrapper.builder.TableRowBuilder;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.enums.RelativeVerticalPosition;

/**
 * Round-trip тест вертикального позиционирования плавающей таблицы:
 * сохранение w:tblpPr (w:tblpY, w:vertAnchor), перезагрузка DOCX
 * и проверка значений в JAXB-модели.
 */
@DisplayName("Round-trip: вертикальная позиция таблицы (w:tblpPr)")
class TablePositionRoundTripTest {

    @Test
    @DisplayName("tblpY=13200 и vertAnchor=page переживают сохранение и загрузку DOCX")
    void tablePosition_roundTrip() throws Exception {
        DocumentContext context = DocumentFactory.create();
        Docx4jDocumentWiring wiring =
                new Docx4jDocumentWiring(context, Set.of());

        TableContent content = new TableBuilder()
                .add(row("Positioned"))
                .widthCm(10.0)
                .verticalPositionPt(660, RelativeVerticalPosition.PAGE)
                .build();

        Object table = wiring.contentApplier().apply(content);
        context.getMainDocumentPart().getJaxbElement()
                .getBody().getContent().add(table);

        Path file = Paths.get("target", "test-docs",
                "table-position-roundtrip.docx");
        Files.createDirectories(file.getParent());
        Files.deleteIfExists(file);
        try (OutputStream out = Files.newOutputStream(file)) {
            context.getWordPackage().save(out);
        }

        WordprocessingMLPackage reloaded =
                WordprocessingMLPackage.load(file.toFile());

        Tbl tbl = firstTable(reloaded);
        assertNotNull(tbl.getTblPr(), "tblPr отсутствует после перезагрузки");
        CTTblPPr tblpPr = tbl.getTblPr().getTblpPr();
        assertNotNull(tblpPr, "tblpPr отсутствует после перезагрузки");

        assertEquals(BigInteger.valueOf(13200), tblpPr.getTblpY());
        assertEquals(STVAnchor.PAGE, tblpPr.getVertAnchor());
        assertNull(tblpPr.getTblpYSpec());
    }

    private static ru.dev.docx4j_wrapper.content.TableRowContent row(String text) {
        return new TableRowBuilder()
                .add(new TableCellBuilder()
                        .add(new ParagraphBuilder().text(text).build())
                        .build())
                .build();
    }

    private static Tbl firstTable(WordprocessingMLPackage reloaded) {
        for (Object object : reloaded.getMainDocumentPart()
                .getJaxbElement().getBody().getContent()) {
            if (object instanceof Tbl) {
                return (Tbl) object;
            }
            if (object instanceof JAXBElement
                    && ((JAXBElement<?>) object).getValue() instanceof Tbl) {
                return (Tbl) ((JAXBElement<?>) object).getValue();
            }
        }
        throw new AssertionError("Таблица не найдена в перезагруженном DOCX");
    }
}