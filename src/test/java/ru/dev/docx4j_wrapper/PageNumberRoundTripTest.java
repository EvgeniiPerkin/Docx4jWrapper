package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.File;
import java.math.BigInteger;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

import org.docx4j.XmlUtils;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.relationships.Relationship;
import org.docx4j.wml.CTPageNumber;
import org.docx4j.wml.FldChar;
import org.docx4j.wml.FooterReference;
import org.docx4j.wml.HdrFtrRef;
import org.docx4j.wml.Jc;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.NumberFormat;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.R;
import org.docx4j.wml.SectPr;
import org.docx4j.wml.STFldCharType;
import org.docx4j.wml.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.PageNumberBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.MarginSettings;
import ru.dev.docx4j_wrapper.settings.PageNumberSettings;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberPosition;

/**
 * Round-trip тест: полный цикл «создать → сохранить → загрузить»
 * для нумерации страниц.
 *
 * <p>Проверяется, что DOCX-файл после сохранения действительно содержит
 * {@code w:pgNumType} и поле PAGE в подвале, а не только корректную
 * внутреннюю структуру docx4j.</p>
 */
@DisplayName("Round-trip: нумерация страниц")
class PageNumberRoundTripTest {

    @Test
    @DisplayName("Нумерация страниц (FOOTER_CENTER, UPPER_ROMAN, startFrom=5) сохраняется после save/reload")
    void shouldPreservePageNumberingAfterReload(@TempDir Path tempDir)
            throws Exception {

        // 1. Создаём документ через публичный API
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        PageNumberSettings pageNumber = PageNumberBuilder.create()
                .enabled(true)
                .startFrom(5)
                .format(PageNumberFormat.UPPER_ROMAN)
                .position(PageNumberPosition.FOOTER_CENTER)
                .build();

        builder.section()
                .id("section-1")
                .pageSettings(pageSettingsWithPageNumber(pageNumber))
                .apply();

        // 2. Сохраняем DOCX
        File file = tempDir.resolve("page-number.docx").toFile();
        context.getWordPackage().save(file);

        // Копия в target/test-docs для визуального просмотра
        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Files.copy(
                file.toPath(),
                targetDir.resolve("page-number.docx"),
                StandardCopyOption.REPLACE_EXISTING);

        // 3. Загружаем DOCX заново
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();
        SectPr sectPr = mainPart.getJaxbElement().getBody().getSectPr();

        // 4. Проверяем pgNumType
        CTPageNumber pgNumType = sectPr.getPgNumType();
        assertNotNull(pgNumType, "pgNumType should be present after reload");
        assertEquals(NumberFormat.UPPER_ROMAN, pgNumType.getFmt(),
                "pgNumType fmt should be upperRoman");
        assertEquals(BigInteger.valueOf(5), pgNumType.getStart(),
                "pgNumType start should be 5");

        // 5. Проверяем DEFAULT FooterReference
        FooterReference footerRef = findFooterReference(sectPr, HdrFtrRef.DEFAULT);
        assertNotNull(footerRef,
                "DEFAULT FooterReference should be present after reload");

        // 6. Разрешаем ссылку в FooterPart
        Part footerPart = resolveReference(mainPart, footerRef.getId());
        assertInstanceOf(FooterPart.class, footerPart,
                "FooterReference should resolve to FooterPart");

        // 7. Находим абзац с полем PAGE
        P fieldParagraph = findPageFieldParagraph((FooterPart) footerPart);
        assertNotNull(fieldParagraph,
                "PAGE field paragraph should be present in FooterPart after reload");

        // 8. Проверяем выравнивание CENTER
        PPr pPr = fieldParagraph.getPPr();
        assertNotNull(pPr, "PPr should be present on PAGE field paragraph");
        Jc jc = pPr.getJc();
        assertNotNull(jc, "Jc should be present on PAGE field paragraph");
        assertEquals(JcEnumeration.CENTER, jc.getVal(),
                "PAGE field paragraph should have CENTER alignment");

        // 9. Проверяем структуру поля PAGE: 5 элементов
        R fieldRun = findPageFieldRun(fieldParagraph);
        assertNotNull(fieldRun, "PAGE field run should be present");

        List<Object> runContent = fieldRun.getContent();
        assertEquals(5, runContent.size(),
                "PAGE field run should have exactly 5 elements");

        // Элемент 0: FldChar BEGIN
        Object elem0 = XmlUtils.unwrap(runContent.get(0));
        assertInstanceOf(FldChar.class, elem0,
                "Element 0 should be FldChar");
        assertEquals(STFldCharType.BEGIN, ((FldChar) elem0).getFldCharType(),
                "Element 0 should be FldChar BEGIN");

        // Элемент 1: instrText " PAGE "
        Object elem1 = XmlUtils.unwrap(runContent.get(1));
        assertInstanceOf(Text.class, elem1,
                "Element 1 should be Text (instrText)");
        assertEquals(" PAGE ", ((Text) elem1).getValue(),
                "Element 1 should be instrText ' PAGE '");

        // Элемент 2: FldChar SEPARATE
        Object elem2 = XmlUtils.unwrap(runContent.get(2));
        assertInstanceOf(FldChar.class, elem2,
                "Element 2 should be FldChar");
        assertEquals(STFldCharType.SEPARATE, ((FldChar) elem2).getFldCharType(),
                "Element 2 should be FldChar SEPARATE");

        // Элемент 3: кэшированный результат "1"
        Object elem3 = XmlUtils.unwrap(runContent.get(3));
        assertInstanceOf(Text.class, elem3,
                "Element 3 should be Text (cached result)");
        assertEquals("1", ((Text) elem3).getValue(),
                "Element 3 should be cached result '1'");

        // Элемент 4: FldChar END
        Object elem4 = XmlUtils.unwrap(runContent.get(4));
        assertInstanceOf(FldChar.class, elem4,
                "Element 4 should be FldChar");
        assertEquals(STFldCharType.END, ((FldChar) elem4).getFldCharType(),
                "Element 4 should be FldChar END");
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private PageSettings pageSettingsWithPageNumber(PageNumberSettings pageNumber) {
        return new PageSettings(
                PageFormat.A4,
                Orientation.PORTRAIT,
                new PageSizeSettings(PageFormat.A4, 21.0, 29.7),
                new MarginSettings(2.0, 2.0, 2.0, 2.0, false),
                null, // gutter
                null, // headerFooter
                null, // border
                null, // verticalAlignment
                pageNumber
        );
    }

    private FooterReference findFooterReference(SectPr sectPr, HdrFtrRef type) {
        return sectPr.getEGHdrFtrReferences().stream()
                .filter(r -> r instanceof FooterReference)
                .map(r -> (FooterReference) r)
                .filter(r -> r.getType() == type)
                .findFirst()
                .orElse(null);
    }

    private Part resolveReference(MainDocumentPart mainDocumentPart, String refId) {
        Relationship rel = mainDocumentPart.getRelationshipsPart()
                .getRelationshipByID(refId);
        assertNotNull(rel, "Relationship should exist for id: " + refId);

        try {
            URI base = mainDocumentPart.getPartName().getURI();
            URI target = base.resolve(rel.getTarget());
            PartName partName = new PartName(target, true);
            return mainDocumentPart.getPackage().getParts().get(partName);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to resolve part: " + rel.getTarget(), e);
        }
    }

    /**
     * Находит абзац с полем PAGE в FooterPart.
     */
    private P findPageFieldParagraph(FooterPart footerPart) {
        return footerPart.getJaxbElement().getContent().stream()
                .map(XmlUtils::unwrap)
                .filter(e -> e instanceof P)
                .map(e -> (P) e)
                .filter(this::hasPageField)
                .findFirst()
                .orElse(null);
    }

    private boolean hasPageField(P paragraph) {
        return paragraph.getContent().stream()
                .map(XmlUtils::unwrap)
                .anyMatch(e -> e instanceof R r && hasFldChar(r));
    }

    private boolean hasFldChar(R run) {
        return run.getContent().stream()
                .map(XmlUtils::unwrap)
                .anyMatch(e -> e instanceof FldChar);
    }

    /**
     * Находит run с полем PAGE в абзаце.
     */
    private R findPageFieldRun(P paragraph) {
        return paragraph.getContent().stream()
                .map(XmlUtils::unwrap)
                .filter(e -> e instanceof R)
                .map(e -> (R) e)
                .filter(this::hasFldChar)
                .findFirst()
                .orElse(null);
    }
}
