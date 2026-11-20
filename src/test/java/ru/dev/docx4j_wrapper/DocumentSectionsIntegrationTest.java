package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.OutputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.Body;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.SectPr;
import org.docx4j.wml.STBorder;
import org.docx4j.wml.STPageOrientation;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jUnitConverter;
import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.BorderSettings;
import ru.dev.docx4j_wrapper.settings.MarginSettings;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.SectionSettings;
import ru.dev.docx4j_wrapper.settings.enums.BorderDisplay;
import ru.dev.docx4j_wrapper.settings.enums.BorderStyle;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.SectionBreak;

/**
 * Интеграционные тесты полного сценария:
 * создание документа -> секции с разными настройками страниц ->
 * сохранение DOCX -> повторное открытие и проверка структуры секций.
 */
class DocumentSectionsIntegrationTest {

    /**
     * Каталог для DOCX-файлов, сохраняемых тестами.
     * Файлы остаются после прогона для визуального контроля в Word.
     */
    private static final Path OUTPUT_DIR = Path.of("target", "test-docs");

    // =====================================================================
    // 1. Основной сценарий: две секции, сохранение, повторное открытие
    // =====================================================================

    @Test
    void fullScenario_twoSections_saveAndReload() throws Exception {

        // -----------------------------------------------------------------
        // 1. Создание документа
        // -----------------------------------------------------------------
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        // -----------------------------------------------------------------
        // 2. Первая секция: A4, Portrait, поля 2 см
        // -----------------------------------------------------------------
        builder.section()
                .id("section-1")
                .name("Титульная часть")
                .pageSettings(pageSettings(
                        Orientation.PORTRAIT, 21.0, 29.7,
                        2.0, 2.0, 2.0, 2.0))
                .apply();

        // -----------------------------------------------------------------
        // 3. Вторая секция: A4, Landscape, поля 1 см, разрыв на новой странице
        // -----------------------------------------------------------------
        builder.section()
                .id("section-2")
                .name("Основная часть")
                .sectionBreak(SectionBreak.NEXT_PAGE)
                .pageSettings(pageSettings(
                        Orientation.LANDSCAPE, 29.7, 21.0,
                        1.0, 1.0, 1.0, 1.0))
                .apply();

        // Проверка состояния билдера
        assertEquals(2, builder.getSections().size());
        assertEquals("section-1", builder.getSections().get(0).getId());
        assertEquals(1, builder.getSections().get(0).getOrder());
        assertEquals("section-2", builder.getSections().get(1).getId());
        assertEquals(2, builder.getSections().get(1).getOrder());

        // -----------------------------------------------------------------
        // 4. Сохранение DOCX (в target/test-docs для визуального контроля)
        // -----------------------------------------------------------------
        Path docxFile = saveDocument(context, "two-sections.docx");
        assertTrue(Files.exists(docxFile),
                "DOCX file should be created");

        // -----------------------------------------------------------------
        // 5. Повторное открытие файла
        // -----------------------------------------------------------------
        Body body = reload(docxFile);

        // -----------------------------------------------------------------
        // 6. Проверка структуры секций
        // -----------------------------------------------------------------

        // 6.1. Разрыв секции: последний элемент body — абзац с PPr/SectPr
        List<Object> content = body.getContent();
        assertTrue(!content.isEmpty(), "Body content should not be empty");

        Object last = content.get(content.size() - 1);
        assertTrue(last instanceof P,
                "Last body element should be the section-break paragraph");

        SectPr firstSectionSectPr =
                getSectPrFromParagraph((P) last);
        assertNotNull(firstSectionSectPr,
                "PPr should contain the first section's SectPr");

        SectPr secondSectionSectPr = body.getSectPr();
        assertNotNull(secondSectionSectPr,
                "Body should contain the last section's SectPr");

        // 6.2. Первая секция: A4 Portrait, поля 2 см, разрыв nextPage
        assertNotNull(firstSectionSectPr.getPgSz(),
                "First section should have page size");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(21.0)),
                firstSectionSectPr.getPgSz().getW(),
                "First section width should be 21cm (A4 portrait)");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(29.7)),
                firstSectionSectPr.getPgSz().getH(),
                "First section height should be 29.7cm (A4 portrait)");
        assertEquals(STPageOrientation.PORTRAIT,
                firstSectionSectPr.getPgSz().getOrient(),
                "First section should be PORTRAIT");

        assertNotNull(firstSectionSectPr.getPgMar(),
                "First section should have margins");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                firstSectionSectPr.getPgMar().getTop(),
                "First section top margin should be 2cm");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                firstSectionSectPr.getPgMar().getBottom(),
                "First section bottom margin should be 2cm");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                firstSectionSectPr.getPgMar().getLeft(),
                "First section left margin should be 2cm");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                firstSectionSectPr.getPgMar().getRight(),
                "First section right margin should be 2cm");

        assertNotNull(firstSectionSectPr.getType(),
                "First section should have a section break type");
        assertEquals("nextPage", firstSectionSectPr.getType().getVal(),
                "Section break should be 'nextPage'");

        // 6.3. Вторая секция: A4 Landscape, поля 1 см
        assertNotNull(secondSectionSectPr.getPgSz(),
                "Second section should have page size");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(29.7)),
                secondSectionSectPr.getPgSz().getW(),
                "Second section width should be 29.7cm (A4 landscape)");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(21.0)),
                secondSectionSectPr.getPgSz().getH(),
                "Second section height should be 21cm (A4 landscape)");
        assertEquals(STPageOrientation.LANDSCAPE,
                secondSectionSectPr.getPgSz().getOrient(),
                "Second section should be LANDSCAPE");

        assertNotNull(secondSectionSectPr.getPgMar(),
                "Second section should have margins");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.0)),
                secondSectionSectPr.getPgMar().getTop(),
                "Second section top margin should be 1cm");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.0)),
                secondSectionSectPr.getPgMar().getBottom(),
                "Second section bottom margin should be 1cm");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.0)),
                secondSectionSectPr.getPgMar().getLeft(),
                "Second section left margin should be 1cm");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.0)),
                secondSectionSectPr.getPgMar().getRight(),
                "Second section right margin should be 1cm");

        // 6.4. Настройки секций не должны совпадать (разные страницы)
        assertTrue(!firstSectionSectPr.getPgSz().getW()
                        .equals(secondSectionSectPr.getPgSz().getW()),
                "Sections should have different page widths");
    }

    // =====================================================================
    // 2. Три секции: повторное добавление и правильное расположение SectPr
    // =====================================================================

    @Test
    void threeSections_sectPrPlacementCorrect() throws Exception {

        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        // Секция 1: A4 Portrait, поля 2 см
        builder.section()
                .id("section-1")
                .name("Титул")
                .pageSettings(pageSettings(
                        Orientation.PORTRAIT, 21.0, 29.7,
                        2.0, 2.0, 2.0, 2.0))
                .apply();

        // Секция 2: A4 Landscape, поля 1 см
        builder.section()
                .id("section-2")
                .name("Основная часть")
                .sectionBreak(SectionBreak.NEXT_PAGE)
                .pageSettings(pageSettings(
                        Orientation.LANDSCAPE, 29.7, 21.0,
                        1.0, 1.0, 1.0, 1.0))
                .apply();

        // Секция 3: A5 Portrait, поля 3 см
        builder.section()
                .id("section-3")
                .name("Приложение")
                .sectionBreak(SectionBreak.NEXT_PAGE)
                .pageSettings(pageSettings(
                        PageFormat.A5,
                        Orientation.PORTRAIT, 14.8, 21.0,
                        3.0, 3.0, 3.0, 3.0,
                        null)) // без рамки
                .apply();

        assertEquals(3, builder.getSections().size());

        Body body = reload(saveDocument(context, "three-sections.docx"));

        // -----------------------------------------------------------------
        // Структура body: [P(sectPr1), P(sectPr2)] + body.SectPr(секция 3)
        // -----------------------------------------------------------------
        List<Object> content = body.getContent();
        assertEquals(2, content.size(),
                "Body should contain exactly 2 section-break paragraphs");

        // Абзац 1 — SectPr первой секции
        assertTrue(content.get(0) instanceof P,
                "First body element should be a section-break paragraph");
        SectPr firstSectPr = getSectPrFromParagraph((P) content.get(0));
        assertNotNull(firstSectPr, "First paragraph should contain SectPr");
        assertEquals(STPageOrientation.PORTRAIT,
                firstSectPr.getPgSz().getOrient(),
                "Section 1 should be PORTRAIT");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(21.0)),
                firstSectPr.getPgSz().getW(),
                "Section 1 width should be 21cm (A4)");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                firstSectPr.getPgMar().getTop(),
                "Section 1 top margin should be 2cm");
        assertEquals("nextPage", firstSectPr.getType().getVal(),
                "Section 1 break should be 'nextPage'");

        // Абзац 2 — SectPr второй секции
        assertTrue(content.get(1) instanceof P,
                "Second body element should be a section-break paragraph");
        SectPr secondSectPr = getSectPrFromParagraph((P) content.get(1));
        assertNotNull(secondSectPr, "Second paragraph should contain SectPr");
        assertEquals(STPageOrientation.LANDSCAPE,
                secondSectPr.getPgSz().getOrient(),
                "Section 2 should be LANDSCAPE");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(29.7)),
                secondSectPr.getPgSz().getW(),
                "Section 2 width should be 29.7cm (A4 landscape)");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.0)),
                secondSectPr.getPgMar().getTop(),
                "Section 2 top margin should be 1cm");
        assertEquals("nextPage", secondSectPr.getType().getVal(),
                "Section 2 break should be 'nextPage'");

        // body.SectPr — SectPr третьей (последней) секции
        SectPr thirdSectPr = body.getSectPr();
        assertNotNull(thirdSectPr, "Body should contain the last SectPr");
        assertEquals(STPageOrientation.PORTRAIT,
                thirdSectPr.getPgSz().getOrient(),
                "Section 3 should be PORTRAIT");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(14.8)),
                thirdSectPr.getPgSz().getW(),
                "Section 3 width should be 14.8cm (A5)");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(21.0)),
                thirdSectPr.getPgSz().getH(),
                "Section 3 height should be 21cm (A5)");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(3.0)),
                thirdSectPr.getPgMar().getTop(),
                "Section 3 top margin should be 3cm");
    }

    // =====================================================================
    // 3. Типы разрыва секций
    // =====================================================================

    @Test
    void continuousBreak_storedInPreviousSection() throws Exception {
        assertBreakTypeStored(
                SectionBreak.CONTINUOUS, "continuous", "continuous-break.docx");
    }

    @Test
    void evenPageBreak_storedInPreviousSection() throws Exception {
        assertBreakTypeStored(
                SectionBreak.EVEN_PAGE, "evenPage", "even-page-break.docx");
    }

    @Test
    void oddPageBreak_storedInPreviousSection() throws Exception {
        assertBreakTypeStored(
                SectionBreak.ODD_PAGE, "oddPage", "odd-page-break.docx");
    }

    private void assertBreakTypeStored(
            SectionBreak breakType,
            String expectedXmlValue,
            String fileName) throws Exception {

        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.section()
                .id("section-1")
                .name("First")
                .pageSettings(pageSettings(
                        Orientation.PORTRAIT, 21.0, 29.7,
                        2.0, 2.0, 2.0, 2.0))
                .apply();

        builder.section()
                .id("section-2")
                .name("Second")
                .sectionBreak(breakType)
                .pageSettings(pageSettings(
                        Orientation.LANDSCAPE, 29.7, 21.0,
                        1.0, 1.0, 1.0, 1.0))
                .apply();

        // Тип разрыва хранится в SectPr предыдущей (завершающейся) секции
        Body body = context.getMainDocumentPart().getJaxbElement().getBody();
        SectPr previousSectPr = getSectPrFromParagraph(
                (P) body.getContent().get(body.getContent().size() - 1));

        assertNotNull(previousSectPr.getType(),
                "Previous section should have a break type");
        assertEquals(expectedXmlValue, previousSectPr.getType().getVal(),
                "Break type should be '" + expectedXmlValue + "'");

        // Проверка после сохранения и повторного открытия
        Body reloadedBody = reload(saveDocument(context, fileName));
        SectPr reloadedSectPr = getSectPrFromParagraph(
                (P) reloadedBody.getContent()
                        .get(reloadedBody.getContent().size() - 1));

        assertNotNull(reloadedSectPr.getType(),
                "Break type should survive save/reload");
        assertEquals(expectedXmlValue, reloadedSectPr.getType().getVal(),
                "Break type should be preserved after save/reload");
    }

    // =====================================================================
    // 4. Разные рамки: независимые настройки рамок секций
    // =====================================================================

    @Test
    void differentBorders_areIndependentPerSection() throws Exception {

        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        // Секция 1: красная рамка SINGLE
        builder.section()
                .id("section-1")
                .name("First")
                .pageSettings(pageSettings(
                        Orientation.PORTRAIT, 21.0, 29.7,
                        2.0, 2.0, 2.0, 2.0,
                        border(true, BorderStyle.SINGLE, "FF0000")))
                .apply();

        // Секция 2: синяя рамка DASHED
        builder.section()
                .id("section-2")
                .name("Second")
                .sectionBreak(SectionBreak.NEXT_PAGE)
                .pageSettings(pageSettings(
                        Orientation.LANDSCAPE, 29.7, 21.0,
                        1.0, 1.0, 1.0, 1.0,
                        border(true, BorderStyle.DASHED, "0000FF")))
                .apply();

        Body body = reload(saveDocument(context, "different-borders.docx"));

        // Рамка первой секции (в PPr последнего абзаца)
        SectPr firstSectPr = getSectPrFromParagraph(
                (P) body.getContent().get(body.getContent().size() - 1));
        assertNotNull(firstSectPr.getPgBorders(),
                "First section should have borders");
        assertEquals("FF0000", firstSectPr.getPgBorders().getTop().getColor(),
                "First section border color should be FF0000");
        assertEquals(STBorder.SINGLE,
                firstSectPr.getPgBorders().getTop().getVal(),
                "First section border style should be SINGLE");

        // Рамка второй секции (body.SectPr)
        SectPr secondSectPr = body.getSectPr();
        assertNotNull(secondSectPr.getPgBorders(),
                "Second section should have borders");
        assertEquals("0000FF", secondSectPr.getPgBorders().getTop().getColor(),
                "Second section border color should be 0000FF");
        assertEquals(STBorder.DASHED,
                secondSectPr.getPgBorders().getTop().getVal(),
                "Second section border style should be DASHED");
    }

    // =====================================================================
    // 5. Дублирование ID: DocumentBuilder отклоняет повторный ID
    // =====================================================================

    @Test
    void duplicateSectionId_isRejected() throws Exception {

        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.section()
                .id("section-1")
                .name("First")
                .pageSettings(pageSettings(
                        Orientation.PORTRAIT, 21.0, 29.7,
                        2.0, 2.0, 2.0, 2.0))
                .apply();

        assertThrows(IllegalArgumentException.class,
                () -> builder.section()
                        .id("section-1")
                        .name("Duplicate")
                        .pageSettings(pageSettings(
                                Orientation.PORTRAIT, 21.0, 29.7,
                                2.0, 2.0, 2.0, 2.0))
                        .apply(),
                "DocumentBuilder should reject a duplicate section id");

        assertEquals(1, builder.getSections().size(),
                "Rejected section should not be added to the builder");
    }

    // =====================================================================
    // 6. Неверный порядок: билдер не принимает некорректный order
    // =====================================================================

    @Test
    void invalidSectionOrder_isRejected() throws Exception {

        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.section()
                .id("section-1")
                .name("First")
                .pageSettings(pageSettings(
                        Orientation.PORTRAIT, 21.0, 29.7,
                        2.0, 2.0, 2.0, 2.0))
                .apply();

        // SectionBuilder всегда вычисляет order автоматически,
        // поэтому для проверки валидации вызываем package-private
        // addSection напрямую с некорректным order (ожидается 2, задано 5).
        SectionSettings badOrder = new SectionSettings(
                "section-2",
                "Second",
                SectionBreak.NEXT_PAGE,
                5,
                pageSettings(Orientation.PORTRAIT, 21.0, 29.7,
                        2.0, 2.0, 2.0, 2.0));

        assertThrows(IllegalArgumentException.class,
                () -> invokeAddSection(builder, badOrder),
                "DocumentBuilder should reject a section with invalid order");

        assertEquals(1, builder.getSections().size(),
                "Rejected section should not be added to the builder");
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private PageSettings pageSettings(
            Orientation orientation,
            double widthCm,
            double heightCm,
            double topCm,
            double bottomCm,
            double leftCm,
            double rightCm) {

        return pageSettings(
                PageFormat.A4, orientation,
                widthCm, heightCm,
                topCm, bottomCm, leftCm, rightCm,
                null);
    }

    private PageSettings pageSettings(
            Orientation orientation,
            double widthCm,
            double heightCm,
            double topCm,
            double bottomCm,
            double leftCm,
            double rightCm,
            BorderSettings border) {

        return pageSettings(
                PageFormat.A4, orientation,
                widthCm, heightCm,
                topCm, bottomCm, leftCm, rightCm,
                border);
    }

    private PageSettings pageSettings(
            PageFormat format,
            Orientation orientation,
            double widthCm,
            double heightCm,
            double topCm,
            double bottomCm,
            double leftCm,
            double rightCm,
            BorderSettings border) {

        return new PageSettings(
                format,
                orientation,
                new PageSizeSettings(format, widthCm, heightCm),
                new MarginSettings(topCm, bottomCm, leftCm, rightCm, false),
                null, // gutter
                null, // headerFooter
                border,
                null  // verticalAlignment
        );
    }

    private BorderSettings border(
            boolean enabled,
            BorderStyle style,
            String color) {

        return new BorderSettings(
                enabled,
                12,
                color,
                style,
                24,
                BorderDisplay.ALL_PAGES,
                true, true, true, true
        );
    }

    /**
     * Сохраняет документ в target/test-docs и печатает путь в лог.
     */
    private Path saveDocument(DocumentContext context, String fileName)
            throws Exception {

        Files.createDirectories(OUTPUT_DIR);
        Path docxFile = OUTPUT_DIR.resolve(fileName);
        try (OutputStream out = Files.newOutputStream(docxFile)) {
            context.getWordPackage().save(out);
        }
        System.out.println("[DOCX saved] " + docxFile.toAbsolutePath());
        return docxFile;
    }

    /**
     * Повторно открывает DOCX-файл и возвращает body.
     */
    private Body reload(Path docxFile) throws Exception {

        WordprocessingMLPackage reloadedPackage =
                WordprocessingMLPackage.load(docxFile.toFile());
        return DocumentFactory.from(reloadedPackage)
                .getMainDocumentPart()
                .getJaxbElement()
                .getBody();
    }

    /**
     * Возвращает SectPr из PPr абзаца-разрыва секции.
     */
    private SectPr getSectPrFromParagraph(P paragraph) {

        PPr pPr = paragraph.getPPr();
        assertNotNull(pPr, "Section-break paragraph should have PPr");
        return pPr.getSectPr();
    }

    /**
     * Вызывает package-private DocumentBuilder.addSection
     * (недоступен из этого пакета напрямую).
     */
    private void invokeAddSection(
            DocumentBuilder builder,
            SectionSettings settings) {

        try {
            Method method = DocumentBuilder.class
                    .getDeclaredMethod("addSection", SectionSettings.class);
            method.setAccessible(true);
            method.invoke(builder, settings);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException(cause);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "Failed to invoke DocumentBuilder.addSection", e);
        }
    }
}
