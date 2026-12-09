package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import jakarta.xml.bind.JAXBElement;

import org.docx4j.XmlUtils;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.relationships.Relationship;
import org.docx4j.wml.Body;
import org.docx4j.wml.FooterReference;
import org.docx4j.wml.HdrFtrRef;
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
import ru.dev.docx4j_wrapper.settings.enums.SectionBreak;

/**
 * Интеграционные тесты нумерации страниц с FIRST/EVEN-вариантами
 * в документе с несколькими секциями.
 *
 * <p>Проверяется:</p>
 * <ul>
 *   <li>независимость частей между секциями: каждая секция имеет
 *       собственные DEFAULT/FIRST/EVEN-части;</li>
 *   <li>синхронизация PAGE во второй секции не изменяет части первой;</li>
 *   <li>наследование: секция без собственных ссылок не затрагивает
 *       части предыдущей секции;</li>
 *   <li>разные позиции нумерации в разных секциях;</li>
 *   <li>все конфигурации сохраняются после save/reload.</li>
 * </ul>
 */
@DisplayName("Нумерация страниц FIRST/EVEN в документе с несколькими секциями")
class FirstEvenPageNumberMultiSectionTest {

    // ===================================================================
    // 1. Независимость частей между секциями
    // ===================================================================

    /**
     * Две секции, обе с FIRST/EVEN-подвалами и нумерацией FOOTER_CENTER.
     * Каждая секция имеет собственные DEFAULT/FIRST/EVEN-ссылки,
     * части различаются, выравнивание в каждой — CENTER.
     */
    @Test
    @DisplayName("Две секции с FIRST/EVEN: части независимы, выравнивание CENTER")
    void twoSections_firstEvenFooters_partsAreIndependent() {
        DocumentContext context = buildTwoSectionFirstEvenDocument(
                PageNumberPosition.FOOTER_CENTER,
                PageNumberPosition.FOOTER_CENTER);
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();
        List<SectPr> sectPrs = allSectionSectPrs(context);

        assertEquals(2, sectPrs.size(), "Ожидается 2 секции");

        // Секция 1: DEFAULT/FIRST/EVEN ссылки
        FooterReference s1Default = findFooterReference(sectPrs.get(0), HdrFtrRef.DEFAULT);
        FooterReference s1First = findFooterReference(sectPrs.get(0), HdrFtrRef.FIRST);
        FooterReference s1Even = findFooterReference(sectPrs.get(0), HdrFtrRef.EVEN);
        assertNotNull(s1Default, "Секция 1: DEFAULT-ссылка должна быть");
        assertNotNull(s1First, "Секция 1: FIRST-ссылка должна быть");
        assertNotNull(s1Even, "Секция 1: EVEN-ссылка должна быть");

        // Секция 2: DEFAULT/FIRST/EVEN ссылки
        FooterReference s2Default = findFooterReference(sectPrs.get(1), HdrFtrRef.DEFAULT);
        FooterReference s2First = findFooterReference(sectPrs.get(1), HdrFtrRef.FIRST);
        FooterReference s2Even = findFooterReference(sectPrs.get(1), HdrFtrRef.EVEN);
        assertNotNull(s2Default, "Секция 2: DEFAULT-ссылка должна быть");
        assertNotNull(s2First, "Секция 2: FIRST-ссылка должна быть");
        assertNotNull(s2Even, "Секция 2: EVEN-ссылка должна быть");

        // Части секций различаются
        Part s1DefaultPart = resolveReference(mainDocumentPart, s1Default.getId());
        Part s2DefaultPart = resolveReference(mainDocumentPart, s2Default.getId());
        assertNotEquals(s1DefaultPart.getPartName(), s2DefaultPart.getPartName(),
                "DEFAULT-подвалы секций 1 и 2 должны быть разными частями");

        Part s1FirstPart = resolveReference(mainDocumentPart, s1First.getId());
        Part s2FirstPart = resolveReference(mainDocumentPart, s2First.getId());
        assertNotEquals(s1FirstPart.getPartName(), s2FirstPart.getPartName(),
                "FIRST-подвалы секций 1 и 2 должны быть разными частями");

        Part s1EvenPart = resolveReference(mainDocumentPart, s1Even.getId());
        Part s2EvenPart = resolveReference(mainDocumentPart, s2Even.getId());
        assertNotEquals(s1EvenPart.getPartName(), s2EvenPart.getPartName(),
                "EVEN-подвалы секций 1 и 2 должны быть разными частями");

        // PAGE-поля в каждой части секции 1: CENTER
        assertPageFieldInPart(s1DefaultPart, JcEnumeration.CENTER, "S1-DEFAULT");
        assertPageFieldInPart(s1FirstPart, JcEnumeration.CENTER, "S1-FIRST");
        assertPageFieldInPart(s1EvenPart, JcEnumeration.CENTER, "S1-EVEN");

        // PAGE-поля в каждой части секции 2: CENTER
        assertPageFieldInPart(s2DefaultPart, JcEnumeration.CENTER, "S2-DEFAULT");
        assertPageFieldInPart(s2FirstPart, JcEnumeration.CENTER, "S2-FIRST");
        assertPageFieldInPart(s2EvenPart, JcEnumeration.CENTER, "S2-EVEN");
    }

    // ===================================================================
    // 2. Синхронизация во второй секции не изменяет части первой
    // ===================================================================

    /**
     * Секция 1: FIRST/EVEN-подвалы, FOOTER_CENTER.
     * Секция 2: FIRST/EVEN-подвалы, FOOTER_RIGHT.
     *
     * <p>После добавления секции 2 части секции 1 не изменяются:
     * тот же инстанс абзаца, выравнивание CENTER.</p>
     */
    @Test
    @DisplayName("Синхронизация в секции 2 не изменяет части секции 1")
    void syncInSection2_doesNotModifySection1Parts() throws Exception {
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        // Секция 1: FOOTER_CENTER
        builder.section()
                .id("section-1")
                .pageSettings(pageSettings(
                        new HeaderFooterSettings(1.27, 1.27, true, true),
                        pageNumber(1, PageNumberFormat.DECIMAL,
                                PageNumberPosition.FOOTER_CENTER)))
                .headerFooter(new HeaderFooterBuilder()
                        .defaultFooter(footer("S1 Default"))
                        .firstPageFooter(footer("S1 First"))
                        .evenFooter(footer("S1 Even"))
                        .build())
                .apply();

        // Запоминаем инстансы абзацев с PAGE в частях секции 1
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();
        List<SectPr> afterFirst = allSectionSectPrs(context);
        FooterReference s1Default = findFooterReference(afterFirst.get(0), HdrFtrRef.DEFAULT);
        FooterReference s1First = findFooterReference(afterFirst.get(0), HdrFtrRef.FIRST);
        FooterReference s1Even = findFooterReference(afterFirst.get(0), HdrFtrRef.EVEN);

        Part s1DefaultPart = resolveReference(mainDocumentPart, s1Default.getId());
        Part s1FirstPart = resolveReference(mainDocumentPart, s1First.getId());
        Part s1EvenPart = resolveReference(mainDocumentPart, s1Even.getId());

        P s1DefaultField = findPageFieldParagraph(s1DefaultPart);
        P s1FirstField = findPageFieldParagraph(s1FirstPart);
        P s1EvenField = findPageFieldParagraph(s1EvenPart);
        assertNotNull(s1DefaultField, "S1-DEFAULT: поле PAGE должно быть до секции 2");
        assertNotNull(s1FirstField, "S1-FIRST: поле PAGE должно быть до секции 2");
        assertNotNull(s1EvenField, "S1-EVEN: поле PAGE должно быть до секции 2");

        // Секция 2: FOOTER_RIGHT
        builder.section()
                .id("section-2")
                .sectionBreak(SectionBreak.NEXT_PAGE)
                .pageSettings(pageSettings(
                        new HeaderFooterSettings(1.27, 1.27, true, true),
                        pageNumber(1, PageNumberFormat.DECIMAL,
                                PageNumberPosition.FOOTER_RIGHT)))
                .headerFooter(new HeaderFooterBuilder()
                        .defaultFooter(footer("S2 Default"))
                        .firstPageFooter(footer("S2 First"))
                        .evenFooter(footer("S2 Even"))
                        .build())
                .apply();

        // Части секции 1: те же инстансы абзацев, выравнивание CENTER
        P s1DefaultFieldAfter = findPageFieldParagraph(s1DefaultPart);
        assertSame(s1DefaultField, s1DefaultFieldAfter,
                "S1-DEFAULT: абзац с PAGE не должен быть заменён");
        assertEquals(JcEnumeration.CENTER, getAlignment(s1DefaultFieldAfter),
                "S1-DEFAULT: выравнивание должно остаться CENTER");

        P s1FirstFieldAfter = findPageFieldParagraph(s1FirstPart);
        assertSame(s1FirstField, s1FirstFieldAfter,
                "S1-FIRST: абзац с PAGE не должен быть заменён");
        assertEquals(JcEnumeration.CENTER, getAlignment(s1FirstFieldAfter),
                "S1-FIRST: выравнивание должно остаться CENTER");

        P s1EvenFieldAfter = findPageFieldParagraph(s1EvenPart);
        assertSame(s1EvenField, s1EvenFieldAfter,
                "S1-EVEN: абзац с PAGE не должен быть заменён");
        assertEquals(JcEnumeration.CENTER, getAlignment(s1EvenFieldAfter),
                "S1-EVEN: выравнивание должно остаться CENTER");

        // Секция 2: собственные части, RIGHT
        List<SectPr> sectPrs = allSectionSectPrs(context);
        FooterReference s2Default = findFooterReference(sectPrs.get(1), HdrFtrRef.DEFAULT);
        FooterReference s2First = findFooterReference(sectPrs.get(1), HdrFtrRef.FIRST);
        FooterReference s2Even = findFooterReference(sectPrs.get(1), HdrFtrRef.EVEN);

        Part s2DefaultPart = resolveReference(mainDocumentPart, s2Default.getId());
        Part s2FirstPart = resolveReference(mainDocumentPart, s2First.getId());
        Part s2EvenPart = resolveReference(mainDocumentPart, s2Even.getId());

        assertPageFieldInPart(s2DefaultPart, JcEnumeration.RIGHT, "S2-DEFAULT");
        assertPageFieldInPart(s2FirstPart, JcEnumeration.RIGHT, "S2-FIRST");
        assertPageFieldInPart(s2EvenPart, JcEnumeration.RIGHT, "S2-EVEN");
    }

    // ===================================================================
    // 3. Наследование: секция без собственных ссылок
    // ===================================================================

    /**
     * Секция 1: FIRST/EVEN-подвалы, FOOTER_CENTER.
     * Секция 2: без собственных ссылок (наследует подвалы секции 1).
     *
     * <p>Части секции 1 не изменяются: PAGE-поля сохраняются,
     * выравнивание CENTER.</p>
     */
    @Test
    @DisplayName("Секция без ссылок наследует FIRST/EVEN-подвалы, части секции 1 нетронуты")
    void sectionWithoutReferences_inheritsFirstEvenParts() throws Exception {
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        // Секция 1: FIRST/EVEN-подвалы, FOOTER_CENTER
        builder.section()
                .id("section-1")
                .pageSettings(pageSettings(
                        new HeaderFooterSettings(1.27, 1.27, true, true),
                        pageNumber(1, PageNumberFormat.DECIMAL,
                                PageNumberPosition.FOOTER_CENTER)))
                .headerFooter(new HeaderFooterBuilder()
                        .defaultFooter(footer("S1 Default"))
                        .firstPageFooter(footer("S1 First"))
                        .evenFooter(footer("S1 Even"))
                        .build())
                .apply();

        // Секция 2: без headerFooter, без нумерации
        builder.section()
                .id("section-2")
                .sectionBreak(SectionBreak.NEXT_PAGE)
                .pageSettings(pageSettings(
                        new HeaderFooterSettings(1.27, 1.27, true, true),
                        null))
                .apply();

        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();
        List<SectPr> sectPrs = allSectionSectPrs(context);

        assertEquals(2, sectPrs.size(), "Ожидается 2 секции");

        // Секция 2 не имеет собственных ссылок
        assertNull(findFooterReference(sectPrs.get(1), HdrFtrRef.DEFAULT),
                "Секция 2 не должна иметь DEFAULT-ссылки");
        assertNull(findFooterReference(sectPrs.get(1), HdrFtrRef.FIRST),
                "Секция 2 не должна иметь FIRST-ссылки");
        assertNull(findFooterReference(sectPrs.get(1), HdrFtrRef.EVEN),
                "Секция 2 не должна иметь EVEN-ссылки");

        // Части секции 1: PAGE-поля сохранены, CENTER
        FooterReference s1Default = findFooterReference(sectPrs.get(0), HdrFtrRef.DEFAULT);
        FooterReference s1First = findFooterReference(sectPrs.get(0), HdrFtrRef.FIRST);
        FooterReference s1Even = findFooterReference(sectPrs.get(0), HdrFtrRef.EVEN);

        Part s1DefaultPart = resolveReference(mainDocumentPart, s1Default.getId());
        Part s1FirstPart = resolveReference(mainDocumentPart, s1First.getId());
        Part s1EvenPart = resolveReference(mainDocumentPart, s1Even.getId());

        assertPageFieldInPart(s1DefaultPart, JcEnumeration.CENTER, "S1-DEFAULT");
        assertPageFieldInPart(s1FirstPart, JcEnumeration.CENTER, "S1-FIRST");
        assertPageFieldInPart(s1EvenPart, JcEnumeration.CENTER, "S1-EVEN");
    }

    // ===================================================================
    // 4. Разные позиции в разных секциях
    // ===================================================================

    /**
     * Секция 1: FOOTER_LEFT, Секция 2: FOOTER_RIGHT, обе с FIRST/EVEN.
     * Выравнивание в каждой секции соответствует её позиции.
     */
    @Test
    @DisplayName("Разные позиции: секция 1 LEFT, секция 2 RIGHT")
    void twoSections_differentPositions_eachHasOwnAlignment() {
        DocumentContext context = buildTwoSectionFirstEvenDocument(
                PageNumberPosition.FOOTER_LEFT,
                PageNumberPosition.FOOTER_RIGHT);
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();
        List<SectPr> sectPrs = allSectionSectPrs(context);

        // Секция 1: LEFT
        assertAllFooterVariantsHaveAlignment(
                mainDocumentPart, sectPrs.get(0), JcEnumeration.LEFT, "S1");

        // Секция 2: RIGHT
        assertAllFooterVariantsHaveAlignment(
                mainDocumentPart, sectPrs.get(1), JcEnumeration.RIGHT, "S2");
    }

    // ===================================================================
    // 5. Round-trip: save/reload
    // ===================================================================

    /**
     * Две секции с FIRST/EVEN-подвалами сохраняются после save/reload:
     * ссылки, части, PAGE-поля и выравнивание.
     */
    @Test
    @DisplayName("Две секции с FIRST/EVEN сохраняются после save/reload")
    void twoSections_firstEven_preservedAfterReload(@TempDir Path tempDir)
            throws Exception {

        DocumentContext context = buildTwoSectionFirstEvenDocument(
                PageNumberPosition.FOOTER_CENTER,
                PageNumberPosition.FOOTER_RIGHT);

        File file = tempDir.resolve("first-even-multi-section.docx").toFile();
        context.getWordPackage().save(file);

        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainDocumentPart = reloaded.getMainDocumentPart();
        List<SectPr> sectPrs = allSectionSectPrs(
                mainDocumentPart.getJaxbElement().getBody());

        assertEquals(2, sectPrs.size(), "После reload ожидается 2 секции");

        // Секция 1: CENTER
        assertAllFooterVariantsHaveAlignment(
                mainDocumentPart, sectPrs.get(0), JcEnumeration.CENTER, "S1");

        // Секция 2: RIGHT
        assertAllFooterVariantsHaveAlignment(
                mainDocumentPart, sectPrs.get(1), JcEnumeration.RIGHT, "S2");

        // Части секций различаются
        FooterReference s1Default = findFooterReference(sectPrs.get(0), HdrFtrRef.DEFAULT);
        FooterReference s2Default = findFooterReference(sectPrs.get(1), HdrFtrRef.DEFAULT);
        Part s1Part = resolveReference(mainDocumentPart, s1Default.getId());
        Part s2Part = resolveReference(mainDocumentPart, s2Default.getId());
        assertNotEquals(s1Part.getPartName(), s2Part.getPartName(),
                "После reload DEFAULT-подвалы должны быть разными частями");
    }

    // ===================================================================
    // Helpers: построение
    // ===================================================================

    /**
     * Строит документ с двумя секциями, обе с FIRST/EVEN-подвалами.
     */
    private DocumentContext buildTwoSectionFirstEvenDocument(
            PageNumberPosition position1,
            PageNumberPosition position2) {
        try {
            DocumentContext context = DocumentFactory.create();
            DocumentBuilder builder = new DocumentBuilder(context);

            builder.section()
                    .id("section-1")
                    .pageSettings(pageSettings(
                            new HeaderFooterSettings(1.27, 1.27, true, true),
                            pageNumber(1, PageNumberFormat.DECIMAL, position1)))
                    .headerFooter(new HeaderFooterBuilder()
                            .defaultFooter(footer("S1 Default"))
                            .firstPageFooter(footer("S1 First"))
                            .evenFooter(footer("S1 Even"))
                            .build())
                    .apply();

            builder.section()
                    .id("section-2")
                    .sectionBreak(SectionBreak.NEXT_PAGE)
                    .pageSettings(pageSettings(
                            new HeaderFooterSettings(1.27, 1.27, true, true),
                            pageNumber(1, PageNumberFormat.DECIMAL, position2)))
                    .headerFooter(new HeaderFooterBuilder()
                            .defaultFooter(footer("S2 Default"))
                            .firstPageFooter(footer("S2 First"))
                            .evenFooter(footer("S2 Even"))
                            .build())
                    .apply();

            return context;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to build document", e);
        }
    }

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
                pageNumber);
    }

    private PageNumberSettings pageNumber(
            int startFrom,
            PageNumberFormat format,
            PageNumberPosition position) {
        return PageNumberBuilder.create()
                .enabled(true)
                .startFrom(startFrom)
                .format(format)
                .position(position)
                .build();
    }

    private ParagraphContent paragraph(String text) {
        return new ParagraphBuilder().text(text).build();
    }

    private ru.dev.docx4j_wrapper.content.FooterContent footer(String text) {
        return new FooterBuilder().add(paragraph(text)).build();
    }

    // ===================================================================
    // Helpers: инспекция
    // ===================================================================

    private List<SectPr> allSectionSectPrs(DocumentContext context) {
        return allSectionSectPrs(context.getMainDocumentPart()
                .getJaxbElement().getBody());
    }

    private List<SectPr> allSectionSectPrs(Body body) {
        List<SectPr> result = new ArrayList<>();
        for (Object element : body.getContent()) {
            if (element instanceof P p
                    && p.getPPr() != null
                    && p.getPPr().getSectPr() != null) {
                result.add(p.getPPr().getSectPr());
            }
        }
        if (body.getSectPr() != null) {
            result.add(body.getSectPr());
        }
        return result;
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
        assertNotNull(rel, "Relationship должен существовать для id: " + refId);
        try {
            java.net.URI base = mainDocumentPart.getPartName().getURI();
            java.net.URI target = base.resolve(rel.getTarget());
            PartName partName = new PartName(target, true);
            return mainDocumentPart.getPackage().getParts().get(partName);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Не удалось разрешить часть: " + rel.getTarget(), e);
        }
    }

    /**
     * Проверяет, что в части есть ровно одно PAGE-поле с ожидаемым выравниванием.
     */
    private void assertPageFieldInPart(
            Part part,
            JcEnumeration expectedJc,
            String label) {

        assertInstanceOf(FooterPart.class, part,
                label + ": часть должна быть FooterPart");
        P field = findPageFieldParagraph(part);
        assertNotNull(field, label + ": PAGE-поле должно быть");
        assertEquals(1, countPageFieldParagraphs(part),
                label + ": должно быть ровно 1 PAGE-поле");
        assertEquals(expectedJc, getAlignment(field),
                label + ": выравнивание должно быть " + expectedJc);
    }

    /**
     * Проверяет, что все три варианта подвала (DEFAULT/FIRST/EVEN)
     * имеют PAGE-поле с ожидаемым выравниванием.
     */
    private void assertAllFooterVariantsHaveAlignment(
            MainDocumentPart mainDocumentPart,
            SectPr sectPr,
            JcEnumeration expectedJc,
            String label) {

        for (HdrFtrRef type : List.of(HdrFtrRef.DEFAULT, HdrFtrRef.FIRST, HdrFtrRef.EVEN)) {
            FooterReference ref = findFooterReference(sectPr, type);
            assertNotNull(ref, label + ": " + type + "-ссылка должна быть");
            Part part = resolveReference(mainDocumentPart, ref.getId());
            assertPageFieldInPart(part, expectedJc, label + "-" + type);
        }
    }

    // ===================================================================
    // Helpers: поиск PAGE-поля
    // ===================================================================

    private P findPageFieldParagraph(Part part) {
        if (part instanceof FooterPart fp) {
            return fp.getJaxbElement().getContent().stream()
                    .filter(e -> e instanceof P)
                    .map(e -> (P) e)
                    .filter(this::hasPageField)
                    .findFirst()
                    .orElse(null);
        } else if (part instanceof HeaderPart hp) {
            return hp.getJaxbElement().getContent().stream()
                    .filter(e -> e instanceof P)
                    .map(e -> (P) e)
                    .filter(this::hasPageField)
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    private long countPageFieldParagraphs(Part part) {
        if (part instanceof FooterPart fp) {
            return fp.getJaxbElement().getContent().stream()
                    .filter(e -> e instanceof P)
                    .map(e -> (P) e)
                    .filter(this::hasPageField)
                    .count();
        } else if (part instanceof HeaderPart hp) {
            return hp.getJaxbElement().getContent().stream()
                    .filter(e -> e instanceof P)
                    .map(e -> (P) e)
                    .filter(this::hasPageField)
                    .count();
        }
        return 0;
    }

    private boolean hasPageField(P paragraph) {
        for (Object element : paragraph.getContent()) {
            Object unwrapped = XmlUtils.unwrap(element);
            if (unwrapped instanceof R run && runHasPageFieldInstruction(run)) {
                return true;
            }
        }
        return false;
    }

    private boolean runHasPageFieldInstruction(R run) {
        for (Object element : run.getContent()) {
            if (element instanceof JAXBElement<?> jaxbElement
                    && jaxbElement.getName() != null
                    && "instrText".equals(jaxbElement.getName().getLocalPart())
                    && jaxbElement.getValue() instanceof Text text
                    && text.getValue() != null
                    && "PAGE".equals(text.getValue().trim())) {
                return true;
            }
        }
        return false;
    }

    private JcEnumeration getAlignment(P paragraph) {
        PPr pPr = paragraph.getPPr();
        assertNotNull(pPr, "Абзац должен иметь PPr");
        assertNotNull(pPr.getJc(), "Абзац должен иметь выравнивание");
        return pPr.getJc().getVal();
    }
}
