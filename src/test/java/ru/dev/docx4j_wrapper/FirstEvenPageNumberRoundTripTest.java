package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;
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
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.relationships.Relationship;
import org.docx4j.wml.CTSettings;
import org.docx4j.wml.CTRel;
import org.docx4j.wml.FooterReference;
import org.docx4j.wml.Ftr;
import org.docx4j.wml.Hdr;
import org.docx4j.wml.HdrFtrRef;
import org.docx4j.wml.HeaderReference;
import org.docx4j.wml.Jc;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.R;
import org.docx4j.wml.SectPr;
import org.docx4j.wml.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.FooterBuilder;
import ru.dev.docx4j_wrapper.builder.HeaderBuilder;
import ru.dev.docx4j_wrapper.builder.HeaderFooterBuilder;
import ru.dev.docx4j_wrapper.builder.PageNumberBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.HeaderFooterSettings;
import ru.dev.docx4j_wrapper.settings.MarginSettings;
import ru.dev.docx4j_wrapper.settings.PageNumberSettings;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberPosition;

/**
 * Round-trip тесты: полный цикл «создать → сохранить → загрузить»
 * для нумерации страниц с FIRST/EVEN-вариантами.
 *
 * <p>Проверяется, что после save/reload в DOCX-файле сохраняются:</p>
 * <ul>
 *   <li>ссылки FIRST/EVEN в {@code SectPr};</li>
 *   <li>поля {@code PAGE} во всех вариантах (DEFAULT, FIRST, EVEN)
 *       целевой позиции;</li>
 *   <li>выравнивание полей {@code PAGE} во всех вариантах;</li>
 *   <li>флаги {@code titlePg} и {@code evenAndOddHeaders}.</li>
 * </ul>
 */
@DisplayName("Round-trip: нумерация страниц FIRST/EVEN")
class FirstEvenPageNumberRoundTripTest {

    @Test
    @DisplayName("PAGE-поля в DEFAULT/FIRST/EVEN подвалах сохраняются после save/reload")
    void pageFieldsPreservedInAllFooterVariants(@TempDir Path tempDir)
            throws Exception {

        // 1. Создаём документ: все три варианта подвала + нумерация FOOTER_CENTER
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        PageNumberSettings pageNumber = PageNumberBuilder.create()
                .enabled(true)
                .startFrom(1)
                .format(PageNumberFormat.DECIMAL)
                .position(PageNumberPosition.FOOTER_CENTER)
                .build();

        builder.section()
                .id("section-1")
                .pageSettings(pageSettings(
                        new HeaderFooterSettings(1.27, 1.27, true, true),
                        pageNumber))
                .headerFooter(new HeaderFooterBuilder()
                        .defaultFooter(footer("Default Footer"))
                        .firstPageFooter(footer("First Footer"))
                        .evenFooter(footer("Even Footer"))
                        .build())
                .apply();

        // 2. Сохраняем и перезагружаем
        File file = saveAndCopy(context, tempDir, "first-even-footer.docx");
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();
        SectPr sectPr = mainPart.getJaxbElement().getBody().getSectPr();

        // 3. Проверяем ссылки DEFAULT/FIRST/EVEN в SectPr
        FooterReference defaultRef =
                findReference(sectPr, HdrFtrRef.DEFAULT, FooterReference.class);
        FooterReference firstRef =
                findReference(sectPr, HdrFtrRef.FIRST, FooterReference.class);
        FooterReference evenRef =
                findReference(sectPr, HdrFtrRef.EVEN, FooterReference.class);
        assertNotNull(defaultRef, "DEFAULT FooterReference should be present");
        assertNotNull(firstRef, "FIRST FooterReference should be present");
        assertNotNull(evenRef, "EVEN FooterReference should be present");

        // 4. Проверяем PAGE-поле в каждом варианте
        assertPageFieldInFooterPart(
                mainPart, defaultRef, JcEnumeration.CENTER, "DEFAULT");
        assertPageFieldInFooterPart(
                mainPart, firstRef, JcEnumeration.CENTER, "FIRST");
        assertPageFieldInFooterPart(
                mainPart, evenRef, JcEnumeration.CENTER, "EVEN");

        // 5. Проверяем флаги
        assertNotNull(sectPr.getTitlePg(),
                "titlePg should be present after reload");
        assertEvenAndOddHeadersPresent(mainPart);
    }

    @Test
    @DisplayName("PAGE-поля в DEFAULT/FIRST/EVEN колонтитулах сохраняются после save/reload")
    void pageFieldsPreservedInAllHeaderVariants(@TempDir Path tempDir)
            throws Exception {

        // 1. Создаём документ: все три варианта колонтитула + нумерация HEADER_LEFT
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        PageNumberSettings pageNumber = PageNumberBuilder.create()
                .enabled(true)
                .startFrom(1)
                .format(PageNumberFormat.DECIMAL)
                .position(PageNumberPosition.HEADER_LEFT)
                .build();

        builder.section()
                .id("section-1")
                .pageSettings(pageSettings(
                        new HeaderFooterSettings(1.27, 1.27, true, true),
                        pageNumber))
                .headerFooter(new HeaderFooterBuilder()
                        .defaultHeader(header("Default Header"))
                        .firstPageHeader(header("First Header"))
                        .evenHeader(header("Even Header"))
                        .build())
                .apply();

        // 2. Сохраняем и перезагружаем
        File file = saveAndCopy(context, tempDir, "first-even-header.docx");
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();
        SectPr sectPr = mainPart.getJaxbElement().getBody().getSectPr();

        // 3. Проверяем ссылки DEFAULT/FIRST/EVEN в SectPr
        HeaderReference defaultRef =
                findReference(sectPr, HdrFtrRef.DEFAULT, HeaderReference.class);
        HeaderReference firstRef =
                findReference(sectPr, HdrFtrRef.FIRST, HeaderReference.class);
        HeaderReference evenRef =
                findReference(sectPr, HdrFtrRef.EVEN, HeaderReference.class);
        assertNotNull(defaultRef, "DEFAULT HeaderReference should be present");
        assertNotNull(firstRef, "FIRST HeaderReference should be present");
        assertNotNull(evenRef, "EVEN HeaderReference should be present");

        // 4. Проверяем PAGE-поле в каждом варианте
        assertPageFieldInHeaderPart(
                mainPart, defaultRef, JcEnumeration.LEFT, "DEFAULT");
        assertPageFieldInHeaderPart(
                mainPart, firstRef, JcEnumeration.LEFT, "FIRST");
        assertPageFieldInHeaderPart(
                mainPart, evenRef, JcEnumeration.LEFT, "EVEN");

        // 5. Проверяем флаги
        assertNotNull(sectPr.getTitlePg(),
                "titlePg should be present after reload");
        assertEvenAndOddHeadersPresent(mainPart);
    }

    @Test
    @DisplayName("titlePg и evenAndOddHeaders сохраняются после save/reload")
    void flagsPreservedAfterReload(@TempDir Path tempDir)
            throws Exception {

        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        PageNumberSettings pageNumber = PageNumberBuilder.create()
                .enabled(true)
                .startFrom(1)
                .format(PageNumberFormat.DECIMAL)
                .position(PageNumberPosition.FOOTER_RIGHT)
                .build();

        builder.section()
                .id("section-1")
                .pageSettings(pageSettings(
                        new HeaderFooterSettings(1.27, 1.27, true, true),
                        pageNumber))
                .headerFooter(new HeaderFooterBuilder()
                        .defaultFooter(footer("Default"))
                        .firstPageFooter(footer("First"))
                        .evenFooter(footer("Even"))
                        .build())
                .apply();

        File file = saveAndCopy(context, tempDir, "flags.docx");
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();
        SectPr sectPr = mainPart.getJaxbElement().getBody().getSectPr();

        // titlePg
        assertNotNull(sectPr.getTitlePg(),
                "titlePg should be present after reload");

        // evenAndOddHeaders
        assertEvenAndOddHeadersPresent(mainPart);
    }

    @Test
    @DisplayName("Отсутствующие FIRST/EVEN-части не создаются при save/reload")
    void missingFirstEvenPartsNotCreated(@TempDir Path tempDir)
            throws Exception {

        // Только DEFAULT подвал, без FIRST/EVEN
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        PageNumberSettings pageNumber = PageNumberBuilder.create()
                .enabled(true)
                .startFrom(1)
                .format(PageNumberFormat.DECIMAL)
                .position(PageNumberPosition.FOOTER_CENTER)
                .build();

        builder.section()
                .id("section-1")
                .pageSettings(pageSettings(
                        new HeaderFooterSettings(1.27, 1.27, false, false),
                        pageNumber))
                .headerFooter(new HeaderFooterBuilder()
                        .defaultFooter(footer("Default Footer"))
                        .build())
                .apply();

        File file = saveAndCopy(context, tempDir, "no-first-even.docx");
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();
        SectPr sectPr = mainPart.getJaxbElement().getBody().getSectPr();

        // DEFAULT ссылка есть
        FooterReference defaultRef =
                findReference(sectPr, HdrFtrRef.DEFAULT, FooterReference.class);
        assertNotNull(defaultRef, "DEFAULT FooterReference should be present");

        // FIRST/EVEN ссылки отсутствуют
        FooterReference firstRef =
                findReference(sectPr, HdrFtrRef.FIRST, FooterReference.class);
        assertNull(firstRef,
                "FIRST FooterReference should NOT be present");
        FooterReference evenRef =
                findReference(sectPr, HdrFtrRef.EVEN, FooterReference.class);
        assertNull(evenRef,
                "EVEN FooterReference should NOT be present");

        // titlePg отсутствует
        assertNull(sectPr.getTitlePg(),
                "titlePg should NOT be present when differentFirstPage=false");
    }

    @Test
    @DisplayName("PAGE-поле в DEFAULT подвале сохраняется, если FIRST/EVEN не заданы")
    void defaultFooterPageFieldPreservedWithoutFirstEven(@TempDir Path tempDir)
            throws Exception {

        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        PageNumberSettings pageNumber = PageNumberBuilder.create()
                .enabled(true)
                .startFrom(1)
                .format(PageNumberFormat.DECIMAL)
                .position(PageNumberPosition.FOOTER_RIGHT)
                .build();

        builder.section()
                .id("section-1")
                .pageSettings(pageSettings(
                        new HeaderFooterSettings(1.27, 1.27, false, false),
                        pageNumber))
                .headerFooter(new HeaderFooterBuilder()
                        .defaultFooter(footer("Default Footer"))
                        .build())
                .apply();

        File file = saveAndCopy(context, tempDir, "default-only.docx");
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();
        SectPr sectPr = mainPart.getJaxbElement().getBody().getSectPr();

        FooterReference defaultRef =
                findReference(sectPr, HdrFtrRef.DEFAULT, FooterReference.class);
        assertNotNull(defaultRef, "DEFAULT FooterReference should be present");

        assertPageFieldInFooterPart(
                mainPart, defaultRef, JcEnumeration.RIGHT, "DEFAULT");
    }

    // ---------------------------------------------------------------------
    // Helpers: построение
    // ---------------------------------------------------------------------

    private PageSettings pageSettings(
            HeaderFooterSettings headerFooter,
            PageNumberSettings pageNumber) {
        return new PageSettings(
                PageFormat.A4,
                Orientation.PORTRAIT,
                new PageSizeSettings(PageFormat.A4, 21.0, 29.7),
                new MarginSettings(2.0, 2.0, 2.0, 2.0, false),
                null, // gutter
                headerFooter,
                null, // border
                null, // verticalAlignment
                pageNumber
        );
    }

    private ParagraphContent paragraph(String text) {
        return new ParagraphBuilder().text(text).build();
    }

    private ru.dev.docx4j_wrapper.content.FooterContent footer(String text) {
        return new FooterBuilder().add(paragraph(text)).build();
    }

    private ru.dev.docx4j_wrapper.content.HeaderContent header(String text) {
        return new HeaderBuilder().add(paragraph(text)).build();
    }

    // ---------------------------------------------------------------------
    // Helpers: сохранение и загрузка
    // ---------------------------------------------------------------------

    private File saveAndCopy(
            DocumentContext context,
            Path tempDir,
            String fileName) throws Exception {

        File file = tempDir.resolve(fileName).toFile();
        context.getWordPackage().save(file);

        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Files.copy(
                file.toPath(),
                targetDir.resolve(fileName),
                StandardCopyOption.REPLACE_EXISTING);

        return file;
    }

    // ---------------------------------------------------------------------
    // Helpers: инспекция загруженного пакета
    // ---------------------------------------------------------------------

    private <T extends CTRel> T findReference(
            SectPr sectPr,
            HdrFtrRef type,
            Class<T> refClass) {

        return sectPr.getEGHdrFtrReferences().stream()
                .filter(refClass::isInstance)
                .map(refClass::cast)
                .filter(ref -> referenceType(ref) == type)
                .findFirst()
                .orElse(null);
    }

    private HdrFtrRef referenceType(CTRel rel) {
        if (rel instanceof HeaderReference hr) return hr.getType();
        if (rel instanceof FooterReference fr) return fr.getType();
        return null;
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
     * Проверяет, что в FooterPart есть PAGE-поле с ожидаемым выравниванием.
     */
    private void assertPageFieldInFooterPart(
            MainDocumentPart mainPart,
            FooterReference ref,
            JcEnumeration expectedJc,
            String variantName) {

        Part part = resolveReference(mainPart, ref.getId());
        assertInstanceOf(FooterPart.class, part,
                variantName + " FooterReference should resolve to FooterPart");

        Ftr ftr = ((FooterPart) part).getJaxbElement();
        P fieldParagraph = findPageFieldParagraph(ftr.getContent());
        assertNotNull(fieldParagraph,
                variantName + " FooterPart should contain a PAGE field paragraph");

        assertPageFieldAlignment(fieldParagraph, expectedJc, variantName);
    }

    /**
     * Проверяет, что в HeaderPart есть PAGE-поле с ожидаемым выравниванием.
     */
    private void assertPageFieldInHeaderPart(
            MainDocumentPart mainPart,
            HeaderReference ref,
            JcEnumeration expectedJc,
            String variantName) {

        Part part = resolveReference(mainPart, ref.getId());
        assertInstanceOf(HeaderPart.class, part,
                variantName + " HeaderReference should resolve to HeaderPart");

        Hdr hdr = ((HeaderPart) part).getJaxbElement();
        P fieldParagraph = findPageFieldParagraph(hdr.getContent());
        assertNotNull(fieldParagraph,
                variantName + " HeaderPart should contain a PAGE field paragraph");

        assertPageFieldAlignment(fieldParagraph, expectedJc, variantName);
    }

    /**
     * Проверяет выравнивание PAGE-абзаца.
     */
    private void assertPageFieldAlignment(
            P fieldParagraph,
            JcEnumeration expectedJc,
            String variantName) {

        PPr pPr = fieldParagraph.getPPr();
        assertNotNull(pPr,
                variantName + ": PPr should be present on PAGE field paragraph");
        Jc jc = pPr.getJc();
        assertNotNull(jc,
                variantName + ": Jc should be present on PAGE field paragraph");
        assertEquals(expectedJc, jc.getVal(),
                variantName + ": PAGE field paragraph should have "
                        + expectedJc + " alignment");
    }

    /**
     * Проверяет, что evenAndOddHeaders присутствует в SettingsPart.
     */
    private void assertEvenAndOddHeadersPresent(MainDocumentPart mainPart) {
        var settingsPart = mainPart.getDocumentSettingsPart();
        assertNotNull(settingsPart, "SettingsPart should exist");
        CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
        assertNotNull(settings.getEvenAndOddHeaders(),
                "evenAndOddHeaders should be present after reload");
    }

    // ---------------------------------------------------------------------
    // Helpers: поиск PAGE-поля
    // ---------------------------------------------------------------------

    private P findPageFieldParagraph(List<Object> content) {
        return content.stream()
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
                .anyMatch(e -> e instanceof R r && hasPageFieldInstruction(r));
    }

    private boolean hasPageFieldInstruction(R run) {
        return run.getContent().stream()
                .map(XmlUtils::unwrap)
                .anyMatch(e -> e instanceof Text t
                        && "PAGE".equals(t.getValue().trim()));
    }

}
