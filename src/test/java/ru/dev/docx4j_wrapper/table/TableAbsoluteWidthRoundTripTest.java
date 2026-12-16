package ru.dev.docx4j_wrapper.table;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.File;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

import org.docx4j.XmlUtils;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.wml.Body;
import org.docx4j.wml.CTHeight;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.TblGrid;
import org.docx4j.wml.TblGridCol;
import org.docx4j.wml.TblWidth;
import org.docx4j.wml.STHeightRule;
import org.docx4j.wml.Tr;
import org.docx4j.wml.TrPr;

import jakarta.xml.bind.JAXBElement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.TableBuilder;
import ru.dev.docx4j_wrapper.builder.TableCellBuilder;
import ru.dev.docx4j_wrapper.builder.TableRowBuilder;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.MarginSettings;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.RowHeightRule;

/**
 * Round-trip тест: полный цикл «создать → сохранить → загрузить»
 * для абсолютной ширины таблицы и колонок в сантиметрах
 * и высоты строки в сантиметрах.
 *
 * <p>Проверяется, что DOCX-файл после сохранения действительно содержит
 * {@code w:tblW type="dxa"}, {@code w:gridCol w="dxa"} и
 * {@code w:trHeight} в twips, а не только корректную внутреннюю
 * структуру docx4j.</p>
 */
@DisplayName("Round-trip: абсолютная ширина таблицы (см) и высота строки (см)")
class TableAbsoluteWidthRoundTripTest {

    @Test
    @DisplayName("tblW=dxa, gridCol в dxa и trHeight сохраняются после save/reload")
    void shouldPreserveAbsoluteWidthsAfterReload(@TempDir Path tempDir)
            throws Exception {

        // 1. Создаём таблицу с абсолютной шириной 5 см,
        // колонками 1.25 см + 3.75 см и строкой высотой 1 см
        TableContent table =
                new TableBuilder()
                        .widthCm(5.0)
                        .columnsCm(5.0, 1.25, 3.75)
                        .add(new TableRowBuilder()
                                .heightCm(1.0, RowHeightRule.AT_LEAST)
                                .add(new TableCellBuilder()
                                        .add(new ParagraphBuilder()
                                                .text("Колонка 1")
                                                .build())
                                        .build())
                                .add(new TableCellBuilder()
                                        .add(new ParagraphBuilder()
                                                .text("Колонка 2")
                                                .build())
                                        .build())
                                .build())
                        .build();

        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.section()
                .id("section-1")
                .pageSettings(pageSettings())
                .apply();

        builder.content().add(table);

        // 2. Сохраняем DOCX
        File file = tempDir.resolve("table-absolute-width.docx").toFile();
        context.getWordPackage().save(file);

        // Копия в target/test-docs для визуального просмотра
        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Files.copy(
                file.toPath(),
                targetDir.resolve("table-absolute-width.docx"),
                StandardCopyOption.REPLACE_EXISTING);

        // 3. Загружаем DOCX заново
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();
        Body body = mainPart.getJaxbElement().getBody();

        Tbl savedTable = body.getContent().stream()
                .map(XmlUtils::unwrap)
                .filter(Tbl.class::isInstance)
                .map(Tbl.class::cast)
                .findFirst()
                .orElse(null);

        assertNotNull(savedTable, "Таблица должна присутствовать в теле документа");

        // 4. Абсолютная ширина таблицы: w:tblW type="dxa"
        assertNotNull(savedTable.getTblPr(), "TblPr должен присутствовать");
        TblWidth tblWidth = savedTable.getTblPr().getTblW();
        assertNotNull(tblWidth, "TblW должен присутствовать");
        assertEquals(TblWidth.TYPE_DXA, tblWidth.getType());
        // 5 см = round(5 * 1440 / 2.54) = 2835 twips
        assertEquals(BigInteger.valueOf(2835), tblWidth.getW());

        // 5. Сетка колонок в dxa: 25% от 2835 = 709, остаток 2126
        TblGrid grid = savedTable.getTblGrid();
        assertNotNull(grid, "TblGrid должен присутствовать");
        List<TblGridCol> gridCols = grid.getGridCol();
        assertEquals(2, gridCols.size());
        assertEquals(BigInteger.valueOf(709), gridCols.get(0).getW());
        assertEquals(BigInteger.valueOf(2835 - 709), gridCols.get(1).getW());

        // 6. Высота строки: w:trHeight h="567" (1 см) rule="atLeast"
        assertEquals(1, savedTable.getContent().size());
        Tr savedRow = (Tr) savedTable.getContent().get(0);
        assertNotNull(savedRow.getTrPr(), "TrPr должен присутствовать");
        CTHeight trHeight = extractTrHeight(savedRow.getTrPr());
        assertNotNull(trHeight, "TrHeight должен присутствовать");
        assertEquals(BigInteger.valueOf(567), trHeight.getVal());
        assertEquals(STHeightRule.AT_LEAST, trHeight.getHRule());
    }

    private CTHeight extractTrHeight(TrPr trPr) {
        assertNotNull(trPr, "TrPr должен присутствовать");
        for (JAXBElement<?> element : trPr.getCnfStyleOrDivIdOrGridBefore()) {
            if ("trHeight".equals(element.getName().getLocalPart())) {
                return (CTHeight) element.getValue();
            }
        }
        return null;
    }

    private PageSettings pageSettings() {
        return new PageSettings(
                PageFormat.A4,
                Orientation.PORTRAIT,
                new PageSizeSettings(PageFormat.A4, 21.0, 29.7),
                new MarginSettings(2.0, 2.0, 2.0, 2.0, false),
                null, // gutter
                null, // headerFooter
                null, // border
                null, // verticalAlignment
                null  // pageNumber
        );
    }
}