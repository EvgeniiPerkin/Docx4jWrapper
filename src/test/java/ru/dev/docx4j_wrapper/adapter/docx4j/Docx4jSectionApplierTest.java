package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.docx4j.jaxb.Context;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.relationships.Relationship;
import org.docx4j.wml.Body;
import org.docx4j.wml.CTPageNumber;
import org.docx4j.wml.CTRel;
import org.docx4j.wml.FldChar;
import org.docx4j.wml.FooterReference;
import org.docx4j.wml.HdrFtrRef;
import org.docx4j.wml.HeaderReference;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.R;
import org.docx4j.wml.SectPr;
import org.docx4j.wml.STPageOrientation;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Tr;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.FooterBuilder;
import ru.dev.docx4j_wrapper.builder.HeaderBuilder;
import ru.dev.docx4j_wrapper.builder.HeaderFooterBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.content.FooterContent;
import ru.dev.docx4j_wrapper.content.HeaderContent;
import ru.dev.docx4j_wrapper.content.HeaderFooterContent;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.BorderSettings;
import ru.dev.docx4j_wrapper.settings.PageNumberSettings;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.SectionSettings;
import ru.dev.docx4j_wrapper.settings.enums.BorderDisplay;
import ru.dev.docx4j_wrapper.settings.enums.BorderStyle;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberPosition;
import ru.dev.docx4j_wrapper.settings.enums.SectionBreak;

class Docx4jSectionApplierTest {

    private Docx4jSectionApplier applier;

    @BeforeEach
    void setUp() throws Exception {
        DocumentContext context = DocumentFactory.create();
        Docx4jDocumentWiring wiring = new Docx4jDocumentWiring(context, Set.of());
        applier = wiring.sectionApplier();
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private DocumentContext createContext() {
        try {
            return DocumentFactory.create();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create empty context", e);
        }
    }

    private Body getBody(DocumentContext context) {
        return context.getMainDocumentPart().getJaxbElement().getBody();
    }

    private SectPr getBodySectPr(DocumentContext context) {
        return getBody(context).getSectPr();
    }

    /**
     * Возвращает SectPr, перенесённый в PPr последнего абзаца body.
     * Это SectPr предыдущей секции после вызова addSection.
     */
    private SectPr getPreviousSectionSectPr(DocumentContext context) {
        List<Object> content = getBody(context).getContent();
        assertTrue(!content.isEmpty(), "Body content should not be empty");

        Object last = content.get(content.size() - 1);
        assertTrue(last instanceof P,
                "Last body element should be a paragraph, but was: " + last.getClass().getSimpleName());

        P paragraph = (P) last;
        PPr pPr = paragraph.getPPr();
        assertNotNull(pPr, "Last paragraph should have PPr");

        SectPr sectPr = pPr.getSectPr();
        assertNotNull(sectPr, "PPr should contain SectPr (section break)");

        return sectPr;
    }

    private PageSettings pageSettings(
            Orientation orientation,
            double widthCm,
            double heightCm,
            BorderSettings border) {

        return new PageSettings(
                PageFormat.A4,
                orientation,
                new PageSizeSettings(PageFormat.A4, widthCm, heightCm),
                new ru.dev.docx4j_wrapper.settings.MarginSettings(2.0, 2.0, 2.0, 2.0, false),
                null, // gutter
                null, // headerFooter
                border,
                null  // verticalAlignment
        );
    }

    private SectionSettings sectionSettings(
            String id,
            SectionBreak sectionBreak,
            int order,
            PageSettings pageSettings) {

        return new SectionSettings(id, "section-" + id, sectionBreak, order, pageSettings);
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
     * Создаёт минимальную таблицу 1x1 и добавляет её в body.
     */
    private Tbl addTableToBody(DocumentContext context) {
        ObjectFactory factory = Context.getWmlObjectFactory();

        Tbl tbl = factory.createTbl();
        Tr tr = factory.createTr();
        Tc tc = factory.createTc();
        tc.getContent().add(factory.createP());
        tr.getContent().add(tc);
        tbl.getContent().add(tr);

        getBody(context).getContent().add(tbl);
        return tbl;
    }

    // ---------------------------------------------------------------------
    // 1. Первая секция — настройки применяются к body.SectPr
    // ---------------------------------------------------------------------

    @Test
    void applyFirstSection_appliesToBodySectPr() {
        DocumentContext context = createContext();

        PageSettings settings = pageSettings(
                Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, settings), context);

        SectPr sectPr = getBodySectPr(context);
        assertNotNull(sectPr, "body.SectPr should exist after applyFirstSection");

        // Размер страницы: A4 portrait = 21cm x 29.7cm
        assertNotNull(sectPr.getPgSz(), "PgSz should be set");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(21.0)),
                sectPr.getPgSz().getW(), "Page width should be 21cm in dxa");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(29.7)),
                sectPr.getPgSz().getH(), "Page height should be 29.7cm in dxa");
        assertEquals(STPageOrientation.PORTRAIT, sectPr.getPgSz().getOrient());

        // Поля: 2cm = 1134 dxa
        assertNotNull(sectPr.getPgMar(), "PgMar should be set");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                sectPr.getPgMar().getTop());
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                sectPr.getPgMar().getBottom());
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                sectPr.getPgMar().getLeft());
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                sectPr.getPgMar().getRight());
    }

    @Test
    void applyFirstSection_withBorder_appliesToBodySectPr() {
        DocumentContext context = createContext();

        PageSettings settings = pageSettings(
                Orientation.PORTRAIT, 21.0, 29.7,
                border(true, BorderStyle.SINGLE, "FF0000"));
        applier.applyFirstSection(
                sectionSettings("1", null, 1, settings), context);

        SectPr sectPr = getBodySectPr(context);
        assertNotNull(sectPr.getPgBorders(), "PgBorders should be set");
        assertNotNull(sectPr.getPgBorders().getTop());
        assertNotNull(sectPr.getPgBorders().getBottom());
        assertNotNull(sectPr.getPgBorders().getLeft());
        assertNotNull(sectPr.getPgBorders().getRight());
    }

    // ---------------------------------------------------------------------
    // 2. Две секции — старый SectPr переходит в PPr
    // ---------------------------------------------------------------------

    @Test
    void addSection_movesOldSectPrToParagraph() {
        DocumentContext context = createContext();

        PageSettings first = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, first), context);

        PageSettings second = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.addSection(
                sectionSettings("2", SectionBreak.NEXT_PAGE, 2, second), context);

        // Тело должно содержать абзац-разрыв секции
        List<Object> content = getBody(context).getContent();
        assertTrue(!content.isEmpty(), "Body content should not be empty");

        Object last = content.get(content.size() - 1);
        assertTrue(last instanceof P,
                "Last body element should be the section-break paragraph");

        P sectionBreakParagraph = (P) last;
        PPr pPr = sectionBreakParagraph.getPPr();
        assertNotNull(pPr, "Section-break paragraph should have PPr");

        SectPr previousSectPr = pPr.getSectPr();
        assertNotNull(previousSectPr, "PPr should contain the previous section's SectPr");

        // Новый body.SectPr — это свойства последней секции
        SectPr bodySectPr = getBodySectPr(context);
        assertNotNull(bodySectPr, "body.SectPr should exist for the new section");

        // Они должны быть разными объектами
        assertTrue(previousSectPr != bodySectPr,
                "Previous and new SectPr should be different objects");
    }

    @Test
    void addSection_oldSectPrRetainsPageSettings() {
        DocumentContext context = createContext();

        PageSettings first = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, first), context);

        PageSettings second = pageSettings(Orientation.LANDSCAPE, 29.7, 21.0, null);
        applier.addSection(
                sectionSettings("2", SectionBreak.NEXT_PAGE, 2, second), context);

        // Старый SectPr (в PPr) должен сохранить настройки первой секции
        SectPr oldSectPr = getPreviousSectionSectPr(context);
        assertEquals(STPageOrientation.PORTRAIT, oldSectPr.getPgSz().getOrient(),
                "Old section should retain PORTRAIT orientation");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(21.0)),
                oldSectPr.getPgSz().getW(),
                "Old section should retain 21cm width");

        // Новый body.SectPr должен иметь настройки второй секции
        SectPr newSectPr = getBodySectPr(context);
        assertEquals(STPageOrientation.LANDSCAPE, newSectPr.getPgSz().getOrient(),
                "New section should have LANDSCAPE orientation");
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(29.7)),
                newSectPr.getPgSz().getW(),
                "New section should have 29.7cm width");
    }

    // ---------------------------------------------------------------------
    // 3. Разные ориентации — первая Portrait, вторая Landscape
    // ---------------------------------------------------------------------

    @Test
    void addSection_differentOrientations_firstPortraitSecondLandscape() {
        DocumentContext context = createContext();

        // Первая секция — Portrait
        PageSettings portrait = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, portrait), context);

        // Вторая секция — Landscape
        PageSettings landscape = pageSettings(Orientation.LANDSCAPE, 29.7, 21.0, null);
        applier.addSection(
                sectionSettings("2", SectionBreak.NEXT_PAGE, 2, landscape), context);

        // Первая секция (в PPr) — Portrait
        SectPr firstSectPr = getPreviousSectionSectPr(context);
        assertEquals(STPageOrientation.PORTRAIT, firstSectPr.getPgSz().getOrient());
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(21.0)),
                firstSectPr.getPgSz().getW());
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(29.7)),
                firstSectPr.getPgSz().getH());

        // Вторая секция (body.SectPr) — Landscape
        SectPr secondSectPr = getBodySectPr(context);
        assertEquals(STPageOrientation.LANDSCAPE, secondSectPr.getPgSz().getOrient());
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(29.7)),
                secondSectPr.getPgSz().getW());
        assertEquals(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(21.0)),
                secondSectPr.getPgSz().getH());
    }

    // ---------------------------------------------------------------------
    // 4. NEXT_PAGE — новая секция начинается с новой страницы
    // ---------------------------------------------------------------------

    @Test
    void addSection_nextPage_setsBreakType() {
        DocumentContext context = createContext();

        PageSettings first = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, first), context);

        PageSettings second = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.addSection(
                sectionSettings("2", SectionBreak.NEXT_PAGE, 2, second), context);

        SectPr oldSectPr = getPreviousSectionSectPr(context);
        assertNotNull(oldSectPr.getType(),
                "Old SectPr should have a section break type");
        assertEquals("nextPage", oldSectPr.getType().getVal(),
                "Break type should be 'nextPage'");
    }

    // ---------------------------------------------------------------------
    // 5. CONTINUOUS — новая секция без принудительного перехода
    // ---------------------------------------------------------------------

    @Test
    void addSection_continuous_setsBreakType() {
        DocumentContext context = createContext();

        PageSettings first = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, first), context);

        PageSettings second = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.addSection(
                sectionSettings("2", SectionBreak.CONTINUOUS, 2, second), context);

        SectPr oldSectPr = getPreviousSectionSectPr(context);
        assertNotNull(oldSectPr.getType(),
                "Old SectPr should have a section break type");
        assertEquals("continuous", oldSectPr.getType().getVal(),
                "Break type should be 'continuous'");
    }

    // ---------------------------------------------------------------------
    // 6. Разные рамки — настройки рамок независимы
    // ---------------------------------------------------------------------

    @Test
    void addSection_differentBorders_areIndependent() {
        DocumentContext context = createContext();

        // Первая секция — красная рамка SINGLE
        BorderSettings border1 = border(true, BorderStyle.SINGLE, "FF0000");
        PageSettings first = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, border1);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, first), context);

        // Вторая секция — синяя рамка DASHED
        BorderSettings border2 = border(true, BorderStyle.DASHED, "0000FF");
        PageSettings second = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, border2);
        applier.addSection(
                sectionSettings("2", SectionBreak.NEXT_PAGE, 2, second), context);

        // Первая секция (в PPr) — красная SINGLE
        SectPr firstSectPr = getPreviousSectionSectPr(context);
        assertNotNull(firstSectPr.getPgBorders(), "First section should have borders");
        assertEquals("FF0000", firstSectPr.getPgBorders().getTop().getColor(),
                "First section border color should be FF0000");
        assertEquals(org.docx4j.wml.STBorder.SINGLE,
                firstSectPr.getPgBorders().getTop().getVal(),
                "First section border style should be SINGLE");

        // Вторая секция (body.SectPr) — синяя DASHED
        SectPr secondSectPr = getBodySectPr(context);
        assertNotNull(secondSectPr.getPgBorders(), "Second section should have borders");
        assertEquals("0000FF", secondSectPr.getPgBorders().getTop().getColor(),
                "Second section border color should be 0000FF");
        assertEquals(org.docx4j.wml.STBorder.DASHED,
                secondSectPr.getPgBorders().getTop().getVal(),
                "Second section border style should be DASHED");
    }

    // ---------------------------------------------------------------------
    // 7. Отключение рамки — рамка не наследуется случайно
    // ---------------------------------------------------------------------

    @Test
    void addSection_noBorderInSecondSection_borderNotInherited() {
        DocumentContext context = createContext();

        // Первая секция — с рамкой
        BorderSettings border1 = border(true, BorderStyle.SINGLE, "FF0000");
        PageSettings first = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, border1);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, first), context);

        // Вторая секция — без рамки (border = null)
        PageSettings second = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.addSection(
                sectionSettings("2", SectionBreak.NEXT_PAGE, 2, second), context);

        // Вторая секция (body.SectPr) не должна иметь рамку
        SectPr secondSectPr = getBodySectPr(context);
        assertNull(secondSectPr.getPgBorders(),
                "Second section should NOT have borders (not inherited)");

        // Первая секция (в PPr) должна сохранить свою рамку
        SectPr firstSectPr = getPreviousSectionSectPr(context);
        assertNotNull(firstSectPr.getPgBorders(),
                "First section should retain its borders");
    }

    @Test
    void addSection_borderDisabledInSecondSection_borderNotInherited() {
        DocumentContext context = createContext();

        // Первая секция — с рамкой
        BorderSettings border1 = border(true, BorderStyle.SINGLE, "FF0000");
        PageSettings first = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, border1);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, first), context);

        // Вторая секция — рамка отключена (enabled = false)
        BorderSettings border2 = border(false, BorderStyle.SINGLE, "000000");
        PageSettings second = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, border2);
        applier.addSection(
                sectionSettings("2", SectionBreak.NEXT_PAGE, 2, second), context);

        // Вторая секция (body.SectPr) не должна иметь рамку
        SectPr secondSectPr = getBodySectPr(context);
        assertNull(secondSectPr.getPgBorders(),
                "Second section should NOT have borders when disabled");
    }

    // ---------------------------------------------------------------------
    // 8. Последний элемент — таблица, секция корректно завершается
    // ---------------------------------------------------------------------

    @Test
    void addSection_afterTable_sectionBreakPlacedAfterTable() {
        DocumentContext context = createContext();

        // Добавляем таблицу в body
        Tbl table = addTableToBody(context);

        // Применяем первую секцию
        PageSettings first = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, first), context);

        // Добавляем вторую секцию
        PageSettings second = pageSettings(Orientation.LANDSCAPE, 29.7, 21.0, null);
        applier.addSection(
                sectionSettings("2", SectionBreak.NEXT_PAGE, 2, second), context);

        // Проверяем структуру body:
        // [Tbl, P(section-break)]
        List<Object> content = getBody(context).getContent();
        assertEquals(2, content.size(),
                "Body should contain exactly 2 elements: table + section-break paragraph");

        // Первый элемент — таблица
        assertTrue(content.get(0) instanceof Tbl,
                "First body element should be the table");
        assertSame(table, content.get(0),
                "First body element should be the same table object");

        // Второй элемент — абзац разрыва секции
        assertTrue(content.get(1) instanceof P,
                "Second body element should be the section-break paragraph");

        P sectionBreakParagraph = (P) content.get(1);
        assertNotNull(sectionBreakParagraph.getPPr(),
                "Section-break paragraph should have PPr");
        assertNotNull(sectionBreakParagraph.getPPr().getSectPr(),
                "Section-break paragraph PPr should contain SectPr");

        // body.SectPr — свойства второй секции
        SectPr bodySectPr = getBodySectPr(context);
        assertNotNull(bodySectPr, "body.SectPr should exist");
        assertEquals(STPageOrientation.LANDSCAPE, bodySectPr.getPgSz().getOrient());
    }

    @Test
    void addSection_afterTable_tableRetainsContent() {
        DocumentContext context = createContext();

        addTableToBody(context);

        PageSettings first = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, first), context);

        PageSettings second = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.addSection(
                sectionSettings("2", SectionBreak.NEXT_PAGE, 2, second), context);

        // Таблица должна сохранить своё содержимое
        Tbl retainedTable = (Tbl) getBody(context).getContent().get(0);
        assertNotNull(retainedTable.getContent(), "Table content should not be null");
        assertEquals(1, retainedTable.getContent().size(),
                "Table should have 1 row");

        Tr row = (Tr) retainedTable.getContent().get(0);
        assertNotNull(row.getContent(), "Row content should not be null");
        assertEquals(1, row.getContent().size(),
                "Row should have 1 cell");
    }

    // ---------------------------------------------------------------------
    // 9. Колонтитулы — через Docx4jSectionApplier
    // ---------------------------------------------------------------------

    private ParagraphContent paragraph(String text) {
        return new ParagraphBuilder().text(text).build();
    }

    private HeaderContent header(String text) {
        return new HeaderBuilder().add(paragraph(text)).build();
    }

    private FooterContent footer(String text) {
        return new FooterBuilder().add(paragraph(text)).build();
    }

    private SectionSettings sectionWithHeaderFooter(
            String id,
            SectionBreak sectionBreak,
            int order,
            PageSettings pageSettings,
            HeaderFooterContent headerFooterContent) {

        return new SectionSettings(
                id, "section-" + id, sectionBreak, order,
                pageSettings, headerFooterContent);
    }

    private CTRel findReference(SectPr sectPr, HdrFtrRef type) {
        return sectPr.getEGHdrFtrReferences().stream()
                .filter(r -> referenceType(r) == type)
                .findFirst()
                .orElse(null);
    }

    private FooterReference findFooterReference(SectPr sectPr, HdrFtrRef type) {
        return sectPr.getEGHdrFtrReferences().stream()
                .filter(r -> r instanceof FooterReference)
                .map(r -> (FooterReference) r)
                .filter(r -> r.getType() == type)
                .findFirst()
                .orElse(null);
    }

    private HeaderReference findHeaderReference(SectPr sectPr, HdrFtrRef type) {
        return sectPr.getEGHdrFtrReferences().stream()
                .filter(r -> r instanceof HeaderReference)
                .map(r -> (HeaderReference) r)
                .filter(r -> r.getType() == type)
                .findFirst()
                .orElse(null);
    }

    private HdrFtrRef referenceType(CTRel rel) {
        if (rel instanceof HeaderReference hr) return hr.getType();
        if (rel instanceof FooterReference fr) return fr.getType();
        return null;
    }

    /**
     * Разрешает ссылку колонтитула в часть пакета через relationship:
     * refId → Relationship → target → Part.
     *
     * <p>Цель relationship может быть относительной (например,
     * {@code header1.xml}), поэтому она разрешается относительно
     * имени основной части ({@code /word/document.xml}).</p>
     */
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

    private Set<String> partNames(MainDocumentPart mainDocumentPart, String prefix) {
        return mainDocumentPart.getPackage()
                .getParts().getParts().keySet().stream()
                .filter(p -> p.getName().startsWith(prefix))
                .map(PartName::getName)
                .collect(Collectors.toSet());
    }

    @Test
    void applyFirstSection_withHeaderFooter_createsPartsAndReferences() {
        DocumentContext context = createContext();
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();

        HeaderFooterContent headerFooter = new HeaderFooterBuilder()
                .firstPageHeader(header("fh"))
                .firstPageFooter(footer("ff"))
                .defaultHeader(header("dh"))
                .defaultFooter(footer("df"))
                .evenHeader(header("eh"))
                .evenFooter(footer("ef"))
                .build();

        PageSettings settings = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.applyFirstSection(
                sectionWithHeaderFooter("1", null, 1, settings, headerFooter),
                context);

        SectPr sectPr = getBodySectPr(context);

        // Шесть ссылок: по одной на каждый тип
        assertEquals(6, sectPr.getEGHdrFtrReferences().size(),
                "SectPr should contain 6 references");
        for (HdrFtrRef type : HdrFtrRef.values()) {
            assertNotNull(findReference(sectPr, type),
                    "Reference of type " + type + " should be present");
        }

        // В пакете 3 части колонтитулов и 3 части подвалов
        assertEquals(3, partNames(mainDocumentPart, "/word/header").size(),
                "Should have 3 header parts");
        assertEquals(3, partNames(mainDocumentPart, "/word/footer").size(),
                "Should have 3 footer parts");

        // Каждая ссылка разрешается в часть правильного типа через relationship
        for (CTRel ref : sectPr.getEGHdrFtrReferences()) {
            String refId = ref.getId();
            assertNotNull(refId, "Reference should have an id");

            Part part = resolveReference(mainDocumentPart, refId);
            assertNotNull(part,
                    "Reference " + refId + " should resolve to a part");

            if (ref instanceof HeaderReference) {
                assertInstanceOf(HeaderPart.class, part,
                        "HeaderReference should resolve to HeaderPart");
            } else if (ref instanceof FooterReference) {
                assertInstanceOf(FooterPart.class, part,
                        "FooterReference should resolve to FooterPart");
            }
        }
    }

    @Test
    void addSection_secondSectionHasOwnHeaderFooter() {
        DocumentContext context = createContext();
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();

        // Первая секция — свои колонтитулы
        HeaderFooterContent firstHeaderFooter = new HeaderFooterBuilder()
                .defaultHeader(header("header-1"))
                .defaultFooter(footer("footer-1"))
                .build();
        PageSettings first = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.applyFirstSection(
                sectionWithHeaderFooter("1", null, 1, first, firstHeaderFooter),
                context);

        // Целевые части первой секции до добавления второй
        Set<String> firstTargets = headerFooterTargets(
                mainDocumentPart, getBodySectPr(context));
        assertEquals(2, firstTargets.size(),
                "First section should have 2 header/footer targets");

        // Вторая секция — другие колонтитулы
        HeaderFooterContent secondHeaderFooter = new HeaderFooterBuilder()
                .defaultHeader(header("header-2"))
                .defaultFooter(footer("footer-2"))
                .build();
        PageSettings second = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.addSection(
                sectionWithHeaderFooter(
                        "2", SectionBreak.NEXT_PAGE, 2, second, secondHeaderFooter),
                context);

        // В пакете 2 части колонтитулов и 2 части подвалов
        assertEquals(2, partNames(mainDocumentPart, "/word/header").size(),
                "Should have 2 header parts");
        assertEquals(2, partNames(mainDocumentPart, "/word/footer").size(),
                "Should have 2 footer parts");

        // Первая секция (в PPr) сохранила свои ссылки
        SectPr firstSectPr = getPreviousSectionSectPr(context);
        assertNotNull(findReference(firstSectPr, HdrFtrRef.DEFAULT),
                "First section should retain its DEFAULT references");

        // Вторая секция (body.SectPr) имеет собственные ссылки
        SectPr secondSectPr = getBodySectPr(context);
        assertNotNull(findReference(secondSectPr, HdrFtrRef.DEFAULT),
                "Second section should have its own DEFAULT references");

        // Ссылки второй секции разрешаются в другие части
        Set<String> secondTargets = headerFooterTargets(
                mainDocumentPart, secondSectPr);
        assertEquals(2, secondTargets.size(),
                "Second section should have 2 header/footer targets");
        assertTrue(secondTargets.stream().noneMatch(firstTargets::contains),
                "Second section references should resolve to different parts");

        // Колонтитулы первой секции остались на месте:
        // её ссылки по-прежнему разрешаются в те же части
        Set<String> firstTargetsAfter = headerFooterTargets(
                mainDocumentPart, firstSectPr);
        assertEquals(firstTargets, firstTargetsAfter,
                "First section references should still resolve to the same parts");
    }

    /**
     * Возвращает множество целевых имён частей, на которые указывают
     * ссылки колонтитулов/подвалов в SectPr (через relationships).
     */
    private Set<String> headerFooterTargets(
            MainDocumentPart mainDocumentPart, SectPr sectPr) {

        return sectPr.getEGHdrFtrReferences().stream()
                .map(ref -> {
                    Part part = resolveReference(mainDocumentPart, ref.getId());
                    assertNotNull(part,
                            "Reference " + ref.getId()
                                    + " should resolve to a part");
                    return part.getPartName().getName();
                })
                .collect(Collectors.toSet());
    }

    @Test
    void applyFirstSection_withoutHeaderFooter_noPartsNoReferences() {
        DocumentContext context = createContext();
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();

        PageSettings settings = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, settings), context);

        SectPr sectPr = getBodySectPr(context);
        assertTrue(sectPr.getEGHdrFtrReferences().isEmpty(),
                "SectPr should have no header/footer references");
        assertTrue(partNames(mainDocumentPart, "/word/header").isEmpty(),
                "Should have no header parts");
        assertTrue(partNames(mainDocumentPart, "/word/footer").isEmpty(),
                "Should have no footer parts");
    }

    @Test
    void addSection_withoutHeaderFooter_noPartsNoReferences() {
        DocumentContext context = createContext();
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();

        PageSettings first = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, first), context);

        PageSettings second = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.addSection(
                sectionSettings("2", SectionBreak.NEXT_PAGE, 2, second), context);

        // Ни в одной секции нет ссылок, в пакете нет частей
        assertTrue(getPreviousSectionSectPr(context)
                        .getEGHdrFtrReferences().isEmpty(),
                "First section should have no header/footer references");
        assertTrue(getBodySectPr(context)
                        .getEGHdrFtrReferences().isEmpty(),
                "Second section should have no header/footer references");
        assertTrue(partNames(mainDocumentPart, "/word/header").isEmpty(),
                "Should have no header parts");
        assertTrue(partNames(mainDocumentPart, "/word/footer").isEmpty(),
                "Should have no footer parts");
    }

    // ---------------------------------------------------------------------
    // Доп. проверки: ошибки и граничные случаи
    // ---------------------------------------------------------------------

    @Test
    void addSection_withoutFirstSection_throwsException() {
        DocumentContext context = createContext();

        // Не вызываем applyFirstSection — body.SectPr может быть null
        // или не содержать нужных свойств
        PageSettings settings = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);

        // Если body.SectPr == null, должно быть исключение
        // (зависит от того, создаёт ли DocumentFactory SectPr по умолчанию)
        if (getBodySectPr(context) == null) {
            assertThrows(IllegalStateException.class, () ->
                    applier.addSection(
                            sectionSettings("1", SectionBreak.NEXT_PAGE, 1, settings),
                            context),
                    "addSection should throw when body.SectPr is null");
        }
    }

    @Test
    void applyFirstSection_nullSettings_throwsException() {
        DocumentContext context = createContext();

        assertThrows(NullPointerException.class, () ->
                applier.applyFirstSection(null, context),
                "applyFirstSection should throw NPE for null settings");
    }

    @Test
    void addSection_nullSettings_throwsException() {
        DocumentContext context = createContext();

        assertThrows(NullPointerException.class, () ->
                applier.addSection(null, context),
                "addSection should throw NPE for null settings");
    }

    @Test
    void addSection_nullSectionBreak_throwsException() {
        DocumentContext context = createContext();

        PageSettings settings = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        SectionSettings sectionSettings = sectionSettings("1", null, 1, settings);

        // Сначала создаём первую секцию, чтобы body.SectPr существовал
        applier.applyFirstSection(sectionSettings, context);

        // Теперь addSection с null sectionBreak
        assertThrows(NullPointerException.class, () ->
                applier.addSection(sectionSettings, context),
                "addSection should throw NPE for null sectionBreak");
    }

    // ---------------------------------------------------------------------
    // 10. Нумерация страниц — интеграция через Docx4jSectionApplier
    // ---------------------------------------------------------------------

    private PageSettings pageSettingsWithPageNumber(
            Orientation orientation,
            double widthCm,
            double heightCm,
            BorderSettings border,
            PageNumberSettings pageNumber) {

        return new PageSettings(
                PageFormat.A4,
                orientation,
                new PageSizeSettings(PageFormat.A4, widthCm, heightCm),
                new ru.dev.docx4j_wrapper.settings.MarginSettings(2.0, 2.0, 2.0, 2.0, false),
                null, // gutter
                null, // headerFooter
                border,
                null,  // verticalAlignment
                pageNumber
        );
    }

    private PageNumberSettings pageNumber(
            boolean enabled,
            int startFrom,
            PageNumberFormat format,
            PageNumberPosition position) {
        return new PageNumberSettings(enabled, startFrom, format, position);
    }

    /**
     * Находит абзац с полем PAGE в части колонтитула/подвала.
     * Возвращает null, если абзац не найден.
     */
    private P findPageFieldParagraph(Part part) {
        if (part instanceof HeaderPart hp) {
            return hp.getJaxbElement().getContent().stream()
                    .filter(e -> e instanceof P)
                    .map(e -> (P) e)
                    .filter(p -> hasPageField(p))
                    .findFirst()
                    .orElse(null);
        } else if (part instanceof FooterPart fp) {
            return fp.getJaxbElement().getContent().stream()
                    .filter(e -> e instanceof P)
                    .map(e -> (P) e)
                    .filter(p -> hasPageField(p))
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    private boolean hasPageField(P paragraph) {
        return paragraph.getContent().stream()
                .anyMatch(e -> e instanceof R r && hasFldChar(r));
    }

    private boolean hasFldChar(R run) {
        return run.getContent().stream()
                .anyMatch(e -> e instanceof FldChar);
    }

    @Test
    void applyFirstSection_withPageNumber_appliesPgNumTypeAndField() {
        DocumentContext context = createContext();
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();

        PageNumberSettings pn = pageNumber(true, 1, PageNumberFormat.DECIMAL, PageNumberPosition.FOOTER_CENTER);
        PageSettings settings = pageSettingsWithPageNumber(
                Orientation.PORTRAIT, 21.0, 29.7, null, pn);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, settings), context);

        SectPr sectPr = getBodySectPr(context);

        // pgNumType присутствует
        CTPageNumber pgNumType = sectPr.getPgNumType();
        assertNotNull(pgNumType, "pgNumType should be present");
        assertEquals(BigInteger.ONE, pgNumType.getStart());

        // Поле PAGE присутствует в подвале
        FooterReference footerRef = findFooterReference(sectPr, HdrFtrRef.DEFAULT);
        assertNotNull(footerRef, "DEFAULT footer reference should be present");

        Part footerPart = resolveReference(mainDocumentPart, footerRef.getId());
        assertInstanceOf(FooterPart.class, footerPart);

        P fieldParagraph = findPageFieldParagraph(footerPart);
        assertNotNull(fieldParagraph, "PAGE field paragraph should be present in footer");
    }

    @Test
    void applyFirstSection_withoutPageNumber_noPageNumberElements() {
        DocumentContext context = createContext();
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();

        // pageNumber = null (используем старый конструктор без pageNumber)
        PageSettings settings = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, settings), context);

        SectPr sectPr = getBodySectPr(context);

        // pgNumType отсутствует
        assertNull(sectPr.getPgNumType(),
                "pgNumType should NOT be present when pageNumber is null");

        // Нет частей колонтитулов/подвалов
        assertTrue(partNames(mainDocumentPart, "/word/header").isEmpty(),
                "Should have no header parts");
        assertTrue(partNames(mainDocumentPart, "/word/footer").isEmpty(),
                "Should have no footer parts");
    }

    @Test
    void applyFirstSection_withHeaderFooterAndPageNumber_preservesHeaderFooterContent() {
        DocumentContext context = createContext();
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();

        HeaderFooterContent headerFooter = new HeaderFooterBuilder()
                .defaultHeader(header("My Header"))
                .defaultFooter(footer("My Footer"))
                .build();

        PageNumberSettings pn = pageNumber(true, 1, PageNumberFormat.DECIMAL, PageNumberPosition.FOOTER_CENTER);
        PageSettings settings = pageSettingsWithPageNumber(
                Orientation.PORTRAIT, 21.0, 29.7, null, pn);

        SectionSettings sectionSettings = new SectionSettings(
                "1", "section-1", null, 1, settings, headerFooter);
        applier.applyFirstSection(sectionSettings, context);

        SectPr sectPr = getBodySectPr(context);

        // pgNumType присутствует
        assertNotNull(sectPr.getPgNumType(), "pgNumType should be present");

        // Подвал содержит и исходный текст, и поле PAGE
        FooterReference footerRef = findFooterReference(sectPr, HdrFtrRef.DEFAULT);
        assertNotNull(footerRef, "DEFAULT footer reference should be present");

        FooterPart footerPart = (FooterPart) resolveReference(mainDocumentPart, footerRef.getId());
        List<Object> footerContent = footerPart.getJaxbElement().getContent();

        // Должно быть 2 абзаца: исходный + поле PAGE
        long paragraphCount = footerContent.stream()
                .filter(e -> e instanceof P)
                .count();
        assertEquals(2, paragraphCount,
                "Footer should have 2 paragraphs: original + PAGE field");

        // Первый абзац — исходный текст
        P firstParagraph = (P) footerContent.stream()
                .filter(e -> e instanceof P)
                .findFirst()
                .orElse(null);
        assertNotNull(firstParagraph, "First paragraph should exist");
        assertFalse(hasPageField(firstParagraph),
                "First paragraph should NOT contain PAGE field");

        // Второй абзац — поле PAGE
        P secondParagraph = (P) footerContent.stream()
                .filter(e -> e instanceof P)
                .skip(1)
                .findFirst()
                .orElse(null);
        assertNotNull(secondParagraph, "Second paragraph should exist");
        assertTrue(hasPageField(secondParagraph),
                "Second paragraph should contain PAGE field");
    }

    @Test
    void addSection_withPageNumber_appliesToNewSection() {
        DocumentContext context = createContext();
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();

        // Первая секция — без нумерации
        PageSettings first = pageSettings(Orientation.PORTRAIT, 21.0, 29.7, null);
        applier.applyFirstSection(
                sectionSettings("1", null, 1, first), context);

        // Вторая секция — с нумерацией
        PageNumberSettings pn = pageNumber(true, 5, PageNumberFormat.UPPER_ROMAN, PageNumberPosition.HEADER_RIGHT);
        PageSettings second = pageSettingsWithPageNumber(
                Orientation.PORTRAIT, 21.0, 29.7, null, pn);
        applier.addSection(
                sectionSettings("2", SectionBreak.NEXT_PAGE, 2, second), context);

        // Вторая секция (body.SectPr) имеет pgNumType
        SectPr secondSectPr = getBodySectPr(context);
        CTPageNumber pgNumType = secondSectPr.getPgNumType();
        assertNotNull(pgNumType, "Second section pgNumType should be present");
        assertEquals(BigInteger.valueOf(5), pgNumType.getStart());

        // Поле PAGE в колонтитуле
        HeaderReference headerRef = findHeaderReference(secondSectPr, HdrFtrRef.DEFAULT);
        assertNotNull(headerRef, "DEFAULT header reference should be present");

        Part headerPart = resolveReference(mainDocumentPart, headerRef.getId());
        assertInstanceOf(HeaderPart.class, headerPart);

        P fieldParagraph = findPageFieldParagraph(headerPart);
        assertNotNull(fieldParagraph, "PAGE field paragraph should be present in header");

        // Первая секция (в PPr) не имеет pgNumType
        SectPr firstSectPr = getPreviousSectionSectPr(context);
        assertNull(firstSectPr.getPgNumType(),
                "First section should NOT have pgNumType");
    }

    @Test
    void applyFirstSection_pageNumberAppliedTwice_doesNotCreateDuplicateField() {
        // Повторное применение нумерации к той же секции не создаёт
        // дублирующее поле PAGE: applier проверяет наличие существующего
        // поля перед добавлением.
        DocumentContext context = createContext();
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();

        PageNumberSettings pn = pageNumber(true, 1, PageNumberFormat.DECIMAL, PageNumberPosition.FOOTER_CENTER);
        PageSettings settings = pageSettingsWithPageNumber(
                Orientation.PORTRAIT, 21.0, 29.7, null, pn);

        // Первое применение
        applier.applyFirstSection(
                sectionSettings("1", null, 1, settings), context);

        // Второе применение к той же секции
        applier.applyFirstSection(
                sectionSettings("1", null, 1, settings), context);

        SectPr sectPr = getBodySectPr(context);
        FooterReference footerRef = findFooterReference(sectPr, HdrFtrRef.DEFAULT);
        assertNotNull(footerRef, "DEFAULT footer reference should be present");

        FooterPart footerPart = (FooterPart) resolveReference(mainDocumentPart, footerRef.getId());
        List<Object> footerContent = footerPart.getJaxbElement().getContent();

        // Должно остаться ровно 1 абзац с полем PAGE (без дубликата)
        long pageFieldCount = footerContent.stream()
                .filter(e -> e instanceof P)
                .map(e -> (P) e)
                .filter(this::hasPageField)
                .count();
        assertEquals(1, pageFieldCount,
                "Re-applying should NOT create a duplicate PAGE field");
    }
}
