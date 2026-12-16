package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;

import org.docx4j.jaxb.Context;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.CTSettings;
import org.docx4j.wml.CTRel;
import org.docx4j.wml.Ftr;
import org.docx4j.wml.FooterReference;
import org.docx4j.wml.Hdr;
import org.docx4j.wml.HdrFtrRef;
import org.docx4j.wml.HeaderReference;
import org.docx4j.wml.P;
import org.docx4j.wml.SectPr;
import org.docx4j.wml.Tbl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.FooterBuilder;
import ru.dev.docx4j_wrapper.builder.HeaderBuilder;
import ru.dev.docx4j_wrapper.builder.HeaderFooterBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.TableBuilder;
import ru.dev.docx4j_wrapper.builder.TableCellBuilder;
import ru.dev.docx4j_wrapper.builder.TableRowBuilder;
import ru.dev.docx4j_wrapper.content.FooterContent;
import ru.dev.docx4j_wrapper.content.HeaderContent;
import ru.dev.docx4j_wrapper.content.HeaderFooterContent;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;

@DisplayName("Docx4jHeaderFooterApplier")
class Docx4jHeaderFooterApplierTest {

    private Docx4jHeaderFooterApplier applier;

    @BeforeEach
    void setUp() throws Exception {
        DocumentContext context = DocumentFactory.create();
        Docx4jDocumentWiring wiring = new Docx4jDocumentWiring(context, Set.of());
        applier = new Docx4jHeaderFooterApplier(wiring.contentApplier());
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private PartName headerPartName() {
        try {
            return new PartName("/word/header1.xml");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create PartName", e);
        }
    }

    private PartName footerPartName() {
        try {
            return new PartName("/word/footer1.xml");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create PartName", e);
        }
    }

    private ParagraphContent paragraph(String text) {
        return new ParagraphBuilder().text(text).build();
    }

    private TableContent table() {
        return new TableBuilder()
                .add(new TableRowBuilder()
                        .add(new TableCellBuilder()
                                .add(paragraph("ячейка"))
                                .build())
                        .build())
                .build();
    }

    // ---------------------------------------------------------------------
    // 1. Создание HeaderPart
    // ---------------------------------------------------------------------

    @Nested
    @DisplayName("Создание HeaderPart")
    class CreateHeaderPart {

        @Test
        @DisplayName("Создаёт часть с заданным именем")
        void createHeaderPart_returnsPartWithGivenName() {
            PartName partName = headerPartName();
            HeaderContent content = new HeaderBuilder()
                    .add(paragraph("Текст"))
                    .build();

            HeaderPart part = applier.createHeaderPart(content, partName);

            assertNotNull(part, "HeaderPart should not be null");
            assertEquals(partName, part.getPartName(),
                    "Part should have the given part name");
        }

        @Test
        @DisplayName("Заполняет Hdr абзацами в порядке списка")
        void createHeaderPart_fillsHdrParagraphsInOrder() {
            PartName partName = headerPartName();
            HeaderContent content = new HeaderBuilder()
                    .add(paragraph("Первый"))
                    .add(paragraph("Второй"))
                    .build();

            HeaderPart part = applier.createHeaderPart(content, partName);

            Hdr hdr = part.getJaxbElement();
            assertNotNull(hdr, "Hdr element should not be null");
            assertEquals(2, hdr.getContent().size(),
                    "Hdr should contain 2 blocks");
            assertInstanceOf(P.class, hdr.getContent().get(0),
                    "First block should be a paragraph");
            assertInstanceOf(P.class, hdr.getContent().get(1),
                    "Second block should be a paragraph");
        }

        @Test
        @DisplayName("Поддерживает таблицы в колонтитуле")
        void createHeaderPart_supportsTableBlock() {
            PartName partName = headerPartName();
            HeaderContent content = new HeaderBuilder()
                    .add(paragraph("Заголовок"))
                    .add(table())
                    .build();

            HeaderPart part = applier.createHeaderPart(content, partName);

            Hdr hdr = part.getJaxbElement();
            assertEquals(2, hdr.getContent().size(),
                    "Hdr should contain 2 blocks");
            assertInstanceOf(P.class, hdr.getContent().get(0),
                    "First block should be a paragraph");
            assertInstanceOf(Tbl.class, hdr.getContent().get(1),
                    "Second block should be a table");
        }

        @Test
        @DisplayName("Пустое содержимое → пустой Hdr")
        void createHeaderPart_emptyContent_emptyHdr() {
            PartName partName = headerPartName();
            HeaderContent content = new HeaderBuilder().build();

            HeaderPart part = applier.createHeaderPart(content, partName);

            Hdr hdr = part.getJaxbElement();
            assertNotNull(hdr, "Hdr element should not be null");
            assertTrue(hdr.getContent().isEmpty(),
                    "Hdr should be empty for empty content");
        }
    }

    // ---------------------------------------------------------------------
    // 2. Создание FooterPart
    // ---------------------------------------------------------------------

    @Nested
    @DisplayName("Создание FooterPart")
    class CreateFooterPart {

        @Test
        @DisplayName("Создаёт часть с заданным именем")
        void createFooterPart_returnsPartWithGivenName() {
            PartName partName = footerPartName();
            FooterContent content = new FooterBuilder()
                    .add(paragraph("Подвал"))
                    .build();

            FooterPart part = applier.createFooterPart(content, partName);

            assertNotNull(part, "FooterPart should not be null");
            assertEquals(partName, part.getPartName(),
                    "Part should have the given part name");
        }

        @Test
        @DisplayName("Заполняет Ftr абзацами в порядке списка")
        void createFooterPart_fillsFtrParagraphsInOrder() {
            PartName partName = footerPartName();
            FooterContent content = new FooterBuilder()
                    .add(paragraph("Первый"))
                    .add(paragraph("Второй"))
                    .build();

            FooterPart part = applier.createFooterPart(content, partName);

            Ftr ftr = part.getJaxbElement();
            assertNotNull(ftr, "Ftr element should not be null");
            assertEquals(2, ftr.getContent().size(),
                    "Ftr should contain 2 blocks");
            assertInstanceOf(P.class, ftr.getContent().get(0),
                    "First block should be a paragraph");
            assertInstanceOf(P.class, ftr.getContent().get(1),
                    "Second block should be a paragraph");
        }

        @Test
        @DisplayName("Поддерживает таблицы в подвале")
        void createFooterPart_supportsTableBlock() {
            PartName partName = footerPartName();
            FooterContent content = new FooterBuilder()
                    .add(table())
                    .build();

            FooterPart part = applier.createFooterPart(content, partName);

            Ftr ftr = part.getJaxbElement();
            assertEquals(1, ftr.getContent().size(),
                    "Ftr should contain 1 block");
            assertInstanceOf(Tbl.class, ftr.getContent().get(0),
                    "Block should be a table");
        }
    }

    // ---------------------------------------------------------------------
    // 3. Оркестрация apply()
    // ---------------------------------------------------------------------

    @Nested
    @DisplayName("Оркестрация apply()")
    class ApplyOrchestration {

        private DocumentContext context;
        private MainDocumentPart mainDocumentPart;
        private SectPr sectPr;

        @BeforeEach
        void setUp() throws Exception {
            context = DocumentFactory.create();
            mainDocumentPart = context.getMainDocumentPart();
            sectPr = Context.getWmlObjectFactory().createSectPr();
        }

        // Helpers
        private HeaderContent header(String text) {
            return new HeaderBuilder().add(paragraph(text)).build();
        }

        private FooterContent footer(String text) {
            return new FooterBuilder().add(paragraph(text)).build();
        }

        private CTRel findReference(HdrFtrRef type) {
            return sectPr.getEGHdrFtrReferences().stream()
                    .filter(r -> referenceType(r) == type)
                    .findFirst()
                    .orElse(null);
        }

        private HdrFtrRef referenceType(CTRel rel) {
            if (rel instanceof HeaderReference hr) return hr.getType();
            if (rel instanceof FooterReference fr) return fr.getType();
            return null;
        }

        private Set<String> partNames(String prefix) {
            return mainDocumentPart.getPackage()
                    .getParts().getParts().keySet().stream()
                    .filter(p -> p.getName().startsWith(prefix))
                    .map(PartName::getName)
                    .collect(Collectors.toSet());
        }

        // -----------------------------------------------------------------
        // 3.1. Все шесть вариантов
        // -----------------------------------------------------------------

        @Test
        @DisplayName("Все шесть вариантов → шесть частей и шесть ссылок")
        void allSixVariants_createsSixPartsAndReferences() {
            HeaderFooterContent content = new HeaderFooterBuilder()
                    .firstPageHeader(header("fh"))
                    .firstPageFooter(footer("ff"))
                    .defaultHeader(header("dh"))
                    .defaultFooter(footer("df"))
                    .evenHeader(header("eh"))
                    .evenFooter(footer("ef"))
                    .build();

            applier.apply(content, mainDocumentPart, sectPr);

            assertEquals(6, sectPr.getEGHdrFtrReferences().size(),
                    "SectPr should contain 6 references");

            for (HdrFtrRef type : HdrFtrRef.values()) {
                assertNotNull(findReference(type),
                        "Reference of type " + type + " should be present");
            }

            assertEquals(3, partNames("/word/header").size(),
                    "Should have 3 header parts");
            assertEquals(3, partNames("/word/footer").size(),
                    "Should have 3 footer parts");
        }

        // -----------------------------------------------------------------
        // 3.2. Каждый тип ссылки по отдельности
        // -----------------------------------------------------------------

        @Test
        @DisplayName("FIRST header → HeaderReference(FIRST) с валидным relId")
        void firstPageHeader_createsFirstHeaderReference() {
            assertReferenceCreated(
                    b -> b.firstPageHeader(header("fh")),
                    HdrFtrRef.FIRST, HeaderReference.class);
        }

        @Test
        @DisplayName("FIRST footer → FooterReference(FIRST) с валидным relId")
        void firstPageFooter_createsFirstFooterReference() {
            assertReferenceCreated(
                    b -> b.firstPageFooter(footer("ff")),
                    HdrFtrRef.FIRST, FooterReference.class);
        }

        @Test
        @DisplayName("DEFAULT header → HeaderReference(DEFAULT) с валидным relId")
        void defaultHeader_createsDefaultHeaderReference() {
            assertReferenceCreated(
                    b -> b.defaultHeader(header("dh")),
                    HdrFtrRef.DEFAULT, HeaderReference.class);
        }

        @Test
        @DisplayName("DEFAULT footer → FooterReference(DEFAULT) с валидным relId")
        void defaultFooter_createsDefaultFooterReference() {
            assertReferenceCreated(
                    b -> b.defaultFooter(footer("df")),
                    HdrFtrRef.DEFAULT, FooterReference.class);
        }

        @Test
        @DisplayName("EVEN header → HeaderReference(EVEN) с валидным relId")
        void evenHeader_createsEvenHeaderReference() {
            assertReferenceCreated(
                    b -> b.evenHeader(header("eh")),
                    HdrFtrRef.EVEN, HeaderReference.class);
        }

        @Test
        @DisplayName("EVEN footer → FooterReference(EVEN) с валидным relId")
        void evenFooter_createsEvenFooterReference() {
            assertReferenceCreated(
                    b -> b.evenFooter(footer("ef")),
                    HdrFtrRef.EVEN, FooterReference.class);
        }

        @FunctionalInterface
        private interface BuilderAction {
            HeaderFooterBuilder apply(HeaderFooterBuilder builder);
        }

        private <T extends CTRel> void assertReferenceCreated(
                BuilderAction action,
                HdrFtrRef expectedType,
                Class<T> expectedClass) {

            HeaderFooterContent content = action.apply(
                    new HeaderFooterBuilder()).build();

            applier.apply(content, mainDocumentPart, sectPr);

            CTRel ref = findReference(expectedType);
            assertNotNull(ref,
                    "Reference of type " + expectedType + " should be present");
            assertInstanceOf(expectedClass, ref,
                    "Reference should be a " + expectedClass.getSimpleName());

            String id = ref.getId();
            assertNotNull(id, "Reference should have an id");
            assertTrue(!id.isEmpty(), "Reference id should not be empty");

            assertNotNull(mainDocumentPart.getRelationshipsPart()
                            .getRelationshipByID(id),
                    "Relationship should exist for the reference id");
        }

        // -----------------------------------------------------------------
        // 3.3. Null-варианты пропускаются
        // -----------------------------------------------------------------

        @Test
        @DisplayName("Null-варианты пропускаются — части не создаются")
        void nullVariants_areSkipped() {
            HeaderFooterContent content = new HeaderFooterBuilder()
                    .defaultHeader(header("dh"))
                    .build();

            applier.apply(content, mainDocumentPart, sectPr);

            assertEquals(1, sectPr.getEGHdrFtrReferences().size(),
                    "Only DEFAULT header reference should be present");
            assertNotNull(findReference(HdrFtrRef.DEFAULT));
            assertNull(findReference(HdrFtrRef.FIRST),
                    "FIRST reference should not be present");
            assertNull(findReference(HdrFtrRef.EVEN),
                    "EVEN reference should not be present");

            assertEquals(1, partNames("/word/header").size(),
                    "Should have exactly 1 header part");
            assertTrue(partNames("/word/footer").isEmpty(),
                    "Should have no footer parts");
        }

        // -----------------------------------------------------------------
        // 3.4. Все null → нет частей и ссылок
        // -----------------------------------------------------------------

        @Test
        @DisplayName("Все null → нет частей и ссылок")
        void allNull_noPartsNoReferences() {
            HeaderFooterContent content = new HeaderFooterBuilder().build();

            applier.apply(content, mainDocumentPart, sectPr);

            assertTrue(sectPr.getEGHdrFtrReferences().isEmpty(),
                    "SectPr should have no references");
            assertTrue(partNames("/word/header").isEmpty(),
                    "Should have no header parts");
            assertTrue(partNames("/word/footer").isEmpty(),
                    "Should have no footer parts");
        }

        // -----------------------------------------------------------------
        // 3.5. Уникальность имён частей
        // -----------------------------------------------------------------

        @Test
        @DisplayName("Имена частей уникальны и следуют шаблону")
        void partNames_areUniqueAndFollowPattern() {
            HeaderFooterContent content = new HeaderFooterBuilder()
                    .firstPageHeader(header("fh"))
                    .defaultHeader(header("dh"))
                    .evenHeader(header("eh"))
                    .firstPageFooter(footer("ff"))
                    .defaultFooter(footer("df"))
                    .evenFooter(footer("ef"))
                    .build();

            applier.apply(content, mainDocumentPart, sectPr);

            Set<String> headerNames = partNames("/word/header");
            Set<String> footerNames = partNames("/word/footer");

            assertEquals(3, headerNames.size(), "Should have 3 unique header names");
            assertEquals(3, footerNames.size(), "Should have 3 unique footer names");

            // Имена следуют шаблону /word/header{N}.xml и /word/footer{N}.xml
            for (String name : headerNames) {
                assertTrue(name.matches("/word/header\\d+\\.xml"),
                        "Header name should follow pattern: " + name);
            }
            for (String name : footerNames) {
                assertTrue(name.matches("/word/footer\\d+\\.xml"),
                        "Footer name should follow pattern: " + name);
            }
        }

        // -----------------------------------------------------------------
        // 3.6. Некорректные аргументы apply()
        // -----------------------------------------------------------------

        @Test
        @DisplayName("apply(null, ...) → NullPointerException")
        void apply_nullContent_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> applier.apply(null, mainDocumentPart, sectPr),
                    "apply(null, ...) should throw NullPointerException");
        }

        @Test
        @DisplayName("apply(..., null, ...) → NullPointerException")
        void apply_nullMainDocumentPart_throwsNPE() {
            HeaderFooterContent content = new HeaderFooterBuilder().build();
            assertThrows(NullPointerException.class,
                    () -> applier.apply(content, null, sectPr),
                    "apply(..., null, ...) should throw NullPointerException");
        }

        @Test
        @DisplayName("apply(..., ..., null) → NullPointerException")
        void apply_nullSectPr_throwsNPE() {
            HeaderFooterContent content = new HeaderFooterBuilder().build();
            assertThrows(NullPointerException.class,
                    () -> applier.apply(content, mainDocumentPart, null),
                    "apply(..., ..., null) should throw NullPointerException");
        }

        // -----------------------------------------------------------------
        // 3.7. titlePg
        // -----------------------------------------------------------------

        @Test
        @DisplayName("FIRST header задан → titlePg установлен")
        void firstPageHeader_setsTitlePg() {
            HeaderFooterContent content = new HeaderFooterBuilder()
                    .firstPageHeader(header("fh"))
                    .build();

            applier.apply(content, mainDocumentPart, sectPr);

            assertNotNull(sectPr.getTitlePg(),
                    "titlePg should be set when firstPageHeader is present");
            assertInstanceOf(BooleanDefaultTrue.class, sectPr.getTitlePg());
        }

        @Test
        @DisplayName("FIRST footer задан → titlePg установлен")
        void firstPageFooter_setsTitlePg() {
            HeaderFooterContent content = new HeaderFooterBuilder()
                    .firstPageFooter(footer("ff"))
                    .build();

            applier.apply(content, mainDocumentPart, sectPr);

            assertNotNull(sectPr.getTitlePg(),
                    "titlePg should be set when firstPageFooter is present");
        }

        @Test
        @DisplayName("FIRST header и footer заданы → titlePg установлен")
        void bothFirstVariants_setsTitlePg() {
            HeaderFooterContent content = new HeaderFooterBuilder()
                    .firstPageHeader(header("fh"))
                    .firstPageFooter(footer("ff"))
                    .build();

            applier.apply(content, mainDocumentPart, sectPr);

            assertNotNull(sectPr.getTitlePg(),
                    "titlePg should be set when both FIRST variants are present");
        }

        @Test
        @DisplayName("FIRST-варианты отсутствуют → titlePg не установлен")
        void noFirstVariants_titlePgNotSet() {
            HeaderFooterContent content = new HeaderFooterBuilder()
                    .defaultHeader(header("dh"))
                    .defaultFooter(footer("df"))
                    .evenHeader(header("eh"))
                    .evenFooter(footer("ef"))
                    .build();

            applier.apply(content, mainDocumentPart, sectPr);

            assertNull(sectPr.getTitlePg(),
                    "titlePg should not be set when no FIRST variants are present");
        }

        @Test
        @DisplayName("Все null → titlePg не установлен")
        void allNull_titlePgNotSet() {
            HeaderFooterContent content = new HeaderFooterBuilder().build();

            applier.apply(content, mainDocumentPart, sectPr);

            assertNull(sectPr.getTitlePg(),
                    "titlePg should not be set when all variants are null");
        }

        // -----------------------------------------------------------------
        // 3.8. evenAndOddHeaders
        // -----------------------------------------------------------------

        @Test
        @DisplayName("EVEN Header задан → evenAndOddHeaders установлен")
        void evenHeader_setsEvenAndOddHeaders() throws Exception {
            HeaderFooterContent content = new HeaderFooterBuilder()
                    .evenHeader(header("eh"))
                    .build();

            applier.apply(content, mainDocumentPart, sectPr);

            var settingsPart = mainDocumentPart.getDocumentSettingsPart();
            assertNotNull(settingsPart, "SettingsPart should exist");
            CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
            assertNotNull(settings.getEvenAndOddHeaders(),
                    "evenAndOddHeaders should be set when evenHeader is present");
        }

        @Test
        @DisplayName("EVEN Footer задан → evenAndOddHeaders установлен")
        void evenFooter_setsEvenAndOddHeaders() throws Exception {
            HeaderFooterContent content = new HeaderFooterBuilder()
                    .evenFooter(footer("ef"))
                    .build();

            applier.apply(content, mainDocumentPart, sectPr);

            var settingsPart = mainDocumentPart.getDocumentSettingsPart();
            assertNotNull(settingsPart, "SettingsPart should exist");
            CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
            assertNotNull(settings.getEvenAndOddHeaders(),
                    "evenAndOddHeaders should be set when evenFooter is present");
        }

        @Test
        @DisplayName("Оба EVEN-варианта заданы → evenAndOddHeaders установлен")
        void bothEvenVariants_setsEvenAndOddHeaders() throws Exception {
            HeaderFooterContent content = new HeaderFooterBuilder()
                    .evenHeader(header("eh"))
                    .evenFooter(footer("ef"))
                    .build();

            applier.apply(content, mainDocumentPart, sectPr);

            var settingsPart = mainDocumentPart.getDocumentSettingsPart();
            CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
            assertNotNull(settings.getEvenAndOddHeaders(),
                    "evenAndOddHeaders should be set when both EVEN variants are present");
        }

        @Test
        @DisplayName("Без EVEN-вариантов → evenAndOddHeaders не установлен")
        void noEvenVariants_evenAndOddHeadersNotSet() throws Exception {
            HeaderFooterContent content = new HeaderFooterBuilder()
                    .defaultHeader(header("dh"))
                    .defaultFooter(footer("df"))
                    .firstPageHeader(header("fh"))
                    .firstPageFooter(footer("ff"))
                    .build();

            applier.apply(content, mainDocumentPart, sectPr);

            var settingsPart = mainDocumentPart.getDocumentSettingsPart();
            if (settingsPart != null) {
                CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
                assertNull(settings.getEvenAndOddHeaders(),
                        "evenAndOddHeaders should not be set when no EVEN variants are present");
            }
        }

        @Test
        @DisplayName("Повторный вызов не создаёт дубликаты и не сбрасывает настройки")
        void repeatedApply_isIdempotent() throws Exception {
            HeaderFooterContent content = new HeaderFooterBuilder()
                    .evenHeader(header("eh"))
                    .evenFooter(footer("ef"))
                    .build();

            // Первый вызов
            applier.apply(content, mainDocumentPart, sectPr);

            var settingsPart1 = mainDocumentPart.getDocumentSettingsPart();
            assertNotNull(settingsPart1);
            CTSettings settings1 = (CTSettings) settingsPart1.getJaxbElement();
            assertNotNull(settings1.getEvenAndOddHeaders());

            // Второй вызов с тем же контентом
            applier.apply(content, mainDocumentPart, sectPr);

            var settingsPart2 = mainDocumentPart.getDocumentSettingsPart();
            assertNotNull(settingsPart2);
            // Тот же объект SettingsPart (не создан новый)
            assertSame(settingsPart1, settingsPart2,
                    "SettingsPart should not be recreated on repeated apply");
            CTSettings settings2 = (CTSettings) settingsPart2.getJaxbElement();
            assertNotNull(settings2.getEvenAndOddHeaders(),
                    "evenAndOddHeaders should still be set after repeated apply");
        }
    }

    // ---------------------------------------------------------------------
    // 4. Некорректные аргументы
    // ---------------------------------------------------------------------

    @Nested
    @DisplayName("Некорректные аргументы")
    class InvalidArguments {

        @Test
        @DisplayName("createHeaderPart(null, ...) → NullPointerException")
        void createHeaderPart_nullContent_throwsNPE() {
            PartName partName = headerPartName();

            assertThrows(NullPointerException.class,
                    () -> applier.createHeaderPart(null, partName),
                    "createHeaderPart(null, ...) should throw NullPointerException");
        }

        @Test
        @DisplayName("createHeaderPart(..., null) → NullPointerException")
        void createHeaderPart_nullPartName_throwsNPE() {
            HeaderContent content = new HeaderBuilder().build();

            assertThrows(NullPointerException.class,
                    () -> applier.createHeaderPart(content, null),
                    "createHeaderPart(..., null) should throw NullPointerException");
        }

        @Test
        @DisplayName("createFooterPart(null, ...) → NullPointerException")
        void createFooterPart_nullContent_throwsNPE() {
            PartName partName = footerPartName();

            assertThrows(NullPointerException.class,
                    () -> applier.createFooterPart(null, partName),
                    "createFooterPart(null, ...) should throw NullPointerException");
        }

        @Test
        @DisplayName("createFooterPart(..., null) → NullPointerException")
        void createFooterPart_nullPartName_throwsNPE() {
            FooterContent content = new FooterBuilder().build();

            assertThrows(NullPointerException.class,
                    () -> applier.createFooterPart(content, null),
                    "createFooterPart(..., null) should throw NullPointerException");
        }
    }
}
