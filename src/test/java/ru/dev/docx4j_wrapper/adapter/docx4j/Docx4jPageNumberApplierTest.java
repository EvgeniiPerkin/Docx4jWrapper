package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.xml.bind.JAXBElement;

import org.docx4j.jaxb.Context;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.relationships.Relationship;
import org.docx4j.wml.CTPageNumber;
import org.docx4j.wml.FldChar;
import org.docx4j.wml.Ftr;
import org.docx4j.wml.FooterReference;
import org.docx4j.wml.HdrFtrRef;
import org.docx4j.wml.HeaderReference;
import org.docx4j.wml.Jc;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.NumberFormat;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.R;
import org.docx4j.wml.SectPr;
import org.docx4j.wml.STFldCharType;
import org.docx4j.wml.Text;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.PageNumberSettings;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberPosition;

@DisplayName("Docx4jPageNumberApplier")
class Docx4jPageNumberApplierTest {

    private Docx4jPageNumberApplier applier;

    @BeforeEach
    void setUp() {
        applier = new Docx4jPageNumberApplier();
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private SectPr createSectPr() {
        return Context.getWmlObjectFactory().createSectPr();
    }

    private PageNumberSettings settings(
            boolean enabled,
            int startFrom,
            PageNumberFormat format) {

        return new PageNumberSettings(
                enabled,
                startFrom,
                format,
                PageNumberPosition.FOOTER_CENTER);
    }

    /**
     * Создаёт существующий w:pgNumType с заданными значениями
     * (имитация загруженного документа).
     */
    private CTPageNumber existingPgNumType(
            NumberFormat fmt,
            BigInteger start) {

        ObjectFactory factory = Context.getWmlObjectFactory();
        CTPageNumber pgNumType = factory.createCTPageNumber();
        pgNumType.setFmt(fmt);
        pgNumType.setStart(start);
        return pgNumType;
    }

    // =====================================================================
    // 1. Преобразование форматов
    // =====================================================================

    @Nested
    @DisplayName("Преобразование форматов")
    class FormatConversion {

        @ParameterizedTest
        @EnumSource(PageNumberFormat.class)
        @DisplayName("Каждый формат преобразуется в соответствующий NumberFormat")
        void shouldConvertEachFormat(PageNumberFormat format) {
            SectPr sectPr = createSectPr();

            applier.applyPgNumType(settings(true, 1, format), sectPr);

            CTPageNumber pgNumType = sectPr.getPgNumType();
            assertNotNull(pgNumType, "pgNumType should be set");
            assertEquals(
                    NumberFormat.fromValue(format.getValue()),
                    pgNumType.getFmt(),
                    "fmt should match the model format");
        }
    }

    // =====================================================================
    // 2. Начальный номер
    // =====================================================================

    @Nested
    @DisplayName("Начальный номер")
    class StartFrom {

        @Test
        @DisplayName("startFrom сохраняется в w:pgNumType/@w:start")
        void shouldPreserveStartFrom() {
            SectPr sectPr = createSectPr();

            applier.applyPgNumType(
                    settings(true, 5, PageNumberFormat.DECIMAL), sectPr);

            assertEquals(
                    BigInteger.valueOf(5),
                    sectPr.getPgNumType().getStart(),
                    "start should equal startFrom");
        }
    }

    // =====================================================================
    // 3. Отключённая нумерация
    // =====================================================================

    @Nested
    @DisplayName("Отключённая нумерация")
    class Disabled {

        @Test
        @DisplayName("enabled=false не создаёт w:pgNumType")
        void shouldNotCreatePgNumTypeWhenDisabled() {
            SectPr sectPr = createSectPr();

            applier.applyPgNumType(
                    settings(false, 1, PageNumberFormat.DECIMAL), sectPr);

            assertNull(
                    sectPr.getPgNumType(),
                    "pgNumType should be null when disabled");
        }
    }

    // =====================================================================
    // 4. Замена существующего pgNumType
    // =====================================================================

    @Nested
    @DisplayName("Замена существующего pgNumType")
    class ReplacingExisting {

        @Test
        @DisplayName("существующий w:pgNumType заменяется значениями модели")
        void shouldReplaceExistingPgNumType() {
            SectPr sectPr = createSectPr();
            CTPageNumber existing = existingPgNumType(
                    NumberFormat.UPPER_ROMAN, BigInteger.valueOf(100));
            sectPr.setPgNumType(existing);

            applier.applyPgNumType(
                    settings(true, 7, PageNumberFormat.DECIMAL), sectPr);

            CTPageNumber pgNumType = sectPr.getPgNumType();
            assertNotNull(pgNumType);
            assertNotSame(existing, pgNumType,
                    "pgNumType should be replaced with a new instance");
            assertEquals(NumberFormat.DECIMAL, pgNumType.getFmt());
            assertEquals(BigInteger.valueOf(7), pgNumType.getStart());
        }
    }

    // =====================================================================
    // 5. Сохранение остальных свойств SectPr
    // =====================================================================

    @Nested
    @DisplayName("Сохранение остальных свойств SectPr")
    class PreservingOtherProperties {

        @Test
        @DisplayName("остальные свойства SectPr сохраняются")
        void shouldPreserveOtherSectPrProperties() {
            ObjectFactory factory = Context.getWmlObjectFactory();
            SectPr sectPr = createSectPr();

            // Задаём другие свойства SectPr
            SectPr.PgSz pgSz = factory.createSectPrPgSz();
            pgSz.setW(BigInteger.valueOf(11906));
            pgSz.setH(BigInteger.valueOf(16838));
            sectPr.setPgSz(pgSz);

            SectPr.PgMar pgMar = factory.createSectPrPgMar();
            pgMar.setTop(BigInteger.valueOf(1134));
            pgMar.setBottom(BigInteger.valueOf(1134));
            pgMar.setLeft(BigInteger.valueOf(1134));
            pgMar.setRight(BigInteger.valueOf(1134));
            sectPr.setPgMar(pgMar);

            applier.applyPgNumType(
                    settings(true, 1, PageNumberFormat.DECIMAL), sectPr);

            // pgNumType применён
            assertNotNull(sectPr.getPgNumType());

            // Остальные свойства не изменены
            assertSame(pgSz, sectPr.getPgSz(), "PgSz should be preserved");
            assertEquals(BigInteger.valueOf(11906), sectPr.getPgSz().getW());
            assertEquals(BigInteger.valueOf(16838), sectPr.getPgSz().getH());
            assertSame(pgMar, sectPr.getPgMar(), "PgMar should be preserved");
            assertEquals(BigInteger.valueOf(1134), sectPr.getPgMar().getTop());
            assertEquals(BigInteger.valueOf(1134), sectPr.getPgMar().getBottom());
            assertEquals(BigInteger.valueOf(1134), sectPr.getPgMar().getLeft());
            assertEquals(BigInteger.valueOf(1134), sectPr.getPgMar().getRight());
        }
    }

    @Nested
    @DisplayName("applyPageNumberField")
    class ApplyPageNumberField {

        private MainDocumentPart mainDocumentPart;
        private SectPr sectPr;
        private Docx4jHeaderFooterPartFactory factory;

        @BeforeEach
        void setUp() throws Exception {
            DocumentContext context = DocumentFactory.create();
            mainDocumentPart = context.getMainDocumentPart();
            sectPr = Context.getWmlObjectFactory().createSectPr();
            factory = new Docx4jHeaderFooterPartFactory();
        }

        private PageNumberSettings settingsWithPosition(
                boolean enabled,
                PageNumberPosition position) {
            return new PageNumberSettings(
                    enabled, 1, PageNumberFormat.DECIMAL, position);
        }

        private Set<String> partNames(String prefix) {
            return mainDocumentPart.getPackage()
                    .getParts().getParts().keySet().stream()
                    .filter(p -> p.getName().startsWith(prefix))
                    .map(PartName::getName)
                    .collect(Collectors.toSet());
        }

        private HeaderReference findDefaultHeaderReference() {
            return sectPr.getEGHdrFtrReferences().stream()
                    .filter(r -> r instanceof HeaderReference hr
                            && hr.getType() == HdrFtrRef.DEFAULT)
                    .map(r -> (HeaderReference) r)
                    .findFirst()
                    .orElse(null);
        }

        private FooterReference findDefaultFooterReference() {
            return sectPr.getEGHdrFtrReferences().stream()
                    .filter(r -> r instanceof FooterReference fr
                            && fr.getType() == HdrFtrRef.DEFAULT)
                    .map(r -> (FooterReference) r)
                    .findFirst()
                    .orElse(null);
        }

        private Part resolveReference(String refId) {
            Relationship rel = mainDocumentPart.getRelationshipsPart()
                    .getRelationshipByID(refId);
            try {
                URI base = mainDocumentPart.getPartName().getURI();
                URI target = base.resolve(rel.getTarget());
                PartName partName = new PartName(target, true);
                return mainDocumentPart.getPackage().getParts().get(partName);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }

        private FooterPart findDefaultFooterPart() {
            FooterReference ref = findDefaultFooterReference();
            return ref == null ? null : (FooterPart) resolveReference(ref.getId());
        }

        @Test
        @DisplayName("HEADER_CENTER → создаётся новая HeaderPart с DEFAULT-ссылкой")
        void headerCenter_createsNewHeaderPart() {
            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.HEADER_CENTER),
                    mainDocumentPart, sectPr);

            assertEquals(1, partNames("/word/header").size(),
                    "Should have 1 header part");
            assertTrue(partNames("/word/footer").isEmpty(),
                    "Should have no footer parts");

            HeaderReference ref = findDefaultHeaderReference();
            assertNotNull(ref, "DEFAULT HeaderReference should be present");
            assertNotNull(ref.getId(), "Reference should have an id");
        }

        @Test
        @DisplayName("FOOTER_RIGHT → создаётся новая FooterPart с DEFAULT-ссылкой")
        void footerRight_createsNewFooterPart() {
            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.FOOTER_RIGHT),
                    mainDocumentPart, sectPr);

            assertEquals(1, partNames("/word/footer").size(),
                    "Should have 1 footer part");
            assertTrue(partNames("/word/header").isEmpty(),
                    "Should have no header parts");

            FooterReference ref = findDefaultFooterReference();
            assertNotNull(ref, "DEFAULT FooterReference should be present");
        }

        @Test
        @DisplayName("Поле PAGE имеет корректную структуру")
        void fieldHasCorrectStructure() {
            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.FOOTER_CENTER),
                    mainDocumentPart, sectPr);

            FooterPart part = findDefaultFooterPart();
            assertNotNull(part, "FooterPart should be created");
            Ftr ftr = part.getJaxbElement();
            assertEquals(1, ftr.getContent().size(), "Should have 1 paragraph");

            P paragraph = assertInstanceOf(P.class, ftr.getContent().get(0));
            assertEquals(1, paragraph.getContent().size(), "Should have 1 run");

            R run = assertInstanceOf(R.class, paragraph.getContent().get(0));
            assertEquals(5, run.getContent().size(), "Run should have 5 elements");

            FldChar begin = assertInstanceOf(FldChar.class, run.getContent().get(0));
            assertEquals(STFldCharType.BEGIN, begin.getFldCharType());

            Object instrTextElement = run.getContent().get(1);
            assertInstanceOf(JAXBElement.class, instrTextElement);
            Text instrText = (Text) ((JAXBElement<?>) instrTextElement).getValue();
            assertEquals(" PAGE ", instrText.getValue());

            FldChar separate = assertInstanceOf(FldChar.class, run.getContent().get(2));
            assertEquals(STFldCharType.SEPARATE, separate.getFldCharType());

            Object resultElement = run.getContent().get(3);
            assertInstanceOf(JAXBElement.class, resultElement);
            Text result = (Text) ((JAXBElement<?>) resultElement).getValue();
            assertEquals("1", result.getValue());

            FldChar end = assertInstanceOf(FldChar.class, run.getContent().get(4));
            assertEquals(STFldCharType.END, end.getFldCharType());
        }

        @Test
        @DisplayName("Существующая DEFAULT-часть переиспользуется")
        void existingDefaultPart_isReused() {
            PartName partName = factory.nextAvailableFooterPartName(mainDocumentPart);
            FooterPart existingPart = factory.createFooterPart(partName);
            P existingParagraph = Context.getWmlObjectFactory().createP();
            existingPart.getJaxbElement().getContent().add(existingParagraph);
            factory.addFooterPart(mainDocumentPart, existingPart, sectPr, HdrFtrRef.DEFAULT);

            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.FOOTER_CENTER),
                    mainDocumentPart, sectPr);

            assertEquals(1, partNames("/word/footer").size(),
                    "Should still have 1 footer part");

            Ftr ftr = existingPart.getJaxbElement();
            assertEquals(2, ftr.getContent().size(),
                    "Should have 2 paragraphs (existing + field)");
            assertSame(existingParagraph, ftr.getContent().get(0),
                    "Existing paragraph should be preserved");
        }

        @Test
        @DisplayName("enabled=false → ничего не создаётся")
        void disabled_noOp() {
            applier.applyPageNumberField(
                    settingsWithPosition(false, PageNumberPosition.FOOTER_CENTER),
                    mainDocumentPart, sectPr);

            assertTrue(partNames("/word/footer").isEmpty(),
                    "Should have no footer parts");
            assertTrue(partNames("/word/header").isEmpty(),
                    "Should have no header parts");
            assertTrue(sectPr.getEGHdrFtrReferences().isEmpty(),
                    "Should have no references");
        }

        @Test
        @DisplayName("applyPageNumberField(null, ...) → NullPointerException")
        void nullSettings_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> applier.applyPageNumberField(null, mainDocumentPart, sectPr));
        }

        @Test
        @DisplayName("applyPageNumberField(..., null, ...) → NullPointerException")
        void nullMainDocumentPart_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> applier.applyPageNumberField(
                            settingsWithPosition(true, PageNumberPosition.FOOTER_CENTER),
                            null, sectPr));
        }

        @Test
        @DisplayName("applyPageNumberField(..., ..., null) → NullPointerException")
        void nullSectPr_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> applier.applyPageNumberField(
                            settingsWithPosition(true, PageNumberPosition.FOOTER_CENTER),
                            mainDocumentPart, null));
        }

        @Test
        @DisplayName("position=null, enabled=true → NullPointerException")
        void nullPosition_throwsNPE() {
            PageNumberSettings settings = new PageNumberSettings(
                    true, 1, PageNumberFormat.DECIMAL, null);
            assertThrows(NullPointerException.class,
                    () -> applier.applyPageNumberField(settings, mainDocumentPart, sectPr));
        }

        @ParameterizedTest
        @EnumSource(PageNumberPosition.class)
        @DisplayName("Каждая позиция создаёт часть соответствующего типа")
        void eachPosition_createsCorrectPartType(PageNumberPosition position) {
            applier.applyPageNumberField(
                    settingsWithPosition(true, position),
                    mainDocumentPart, sectPr);

            boolean isHeader = position.name().startsWith("HEADER");
            if (isHeader) {
                assertEquals(1, partNames("/word/header").size());
                assertTrue(partNames("/word/footer").isEmpty());
            } else {
                assertEquals(1, partNames("/word/footer").size());
                assertTrue(partNames("/word/header").isEmpty());
            }
        }

        @ParameterizedTest
        @EnumSource(PageNumberPosition.class)
        @DisplayName("Выравнивание абзаца PAGE соответствует позиции")
        void alignmentMatchesPosition(PageNumberPosition position) {
            applier.applyPageNumberField(
                    settingsWithPosition(true, position),
                    mainDocumentPart, sectPr);

            P fieldParagraph = getFieldParagraph(position);
            assertNotNull(fieldParagraph, "Field paragraph should be present");

            PPr pPr = fieldParagraph.getPPr();
            assertNotNull(pPr, "PPr should be present");

            Jc jc = pPr.getJc();
            assertNotNull(jc, "Jc should be present");

            JcEnumeration expected = expectedJc(position);
            assertEquals(expected, jc.getVal(),
                    "Jc should match position " + position);
        }

        private P getFieldParagraph(PageNumberPosition position) {
            if (position.name().startsWith("HEADER")) {
                HeaderReference ref = findDefaultHeaderReference();
                if (ref == null) return null;
                return ((HeaderPart) resolveReference(ref.getId()))
                        .getJaxbElement().getContent().stream()
                        .filter(e -> e instanceof P)
                        .map(e -> (P) e)
                        .findFirst().orElse(null);
            } else {
                FooterReference ref = findDefaultFooterReference();
                if (ref == null) return null;
                return ((FooterPart) resolveReference(ref.getId()))
                        .getJaxbElement().getContent().stream()
                        .filter(e -> e instanceof P)
                        .map(e -> (P) e)
                        .findFirst().orElse(null);
            }
        }

        private JcEnumeration expectedJc(PageNumberPosition position) {
            return switch (position) {
                case FOOTER_LEFT, HEADER_LEFT -> JcEnumeration.LEFT;
                case FOOTER_CENTER, HEADER_CENTER -> JcEnumeration.CENTER;
                case FOOTER_RIGHT, HEADER_RIGHT -> JcEnumeration.RIGHT;
            };
        }
    }

    // =====================================================================
    // 7. Повторное применение (идемпотентность)
    // =====================================================================

    @Nested
    @DisplayName("Повторное применение (идемпотентность)")
    class Idempotency {

        private MainDocumentPart mainDocumentPart;
        private SectPr sectPr;
        private Docx4jHeaderFooterPartFactory factory;

        @BeforeEach
        void setUp() throws Exception {
            DocumentContext context = DocumentFactory.create();
            mainDocumentPart = context.getMainDocumentPart();
            sectPr = Context.getWmlObjectFactory().createSectPr();
            factory = new Docx4jHeaderFooterPartFactory();
        }

        @Test
        @DisplayName("Повторное применение не создаёт дублирующее поле PAGE")
        void reapplying_doesNotCreateDuplicate() {
            PageNumberSettings settings = settingsWithPosition(PageNumberPosition.FOOTER_CENTER);

            applier.applyPageNumberField(settings, mainDocumentPart, sectPr);
            applier.applyPageNumberField(settings, mainDocumentPart, sectPr);

            FooterPart part = findDefaultFooterPart();
            assertEquals(1, countPageFieldParagraphs(part.getJaxbElement().getContent()),
                    "Re-applying should not create a duplicate PAGE field");
        }

        @Test
        @DisplayName("Существующее поле PAGE сохраняется без изменений")
        void existingPageField_isPreservedUnchanged() {
            PageNumberSettings settings = settingsWithPosition(PageNumberPosition.FOOTER_CENTER);

            // Первое применение создаёт поле
            applier.applyPageNumberField(settings, mainDocumentPart, sectPr);
            FooterPart part = findDefaultFooterPart();
            P existingField = findPageFieldParagraph(part.getJaxbElement().getContent());
            assertNotNull(existingField, "Field should be created on first apply");

            // Второе применение
            applier.applyPageNumberField(settings, mainDocumentPart, sectPr);

            // То же самое поле (не заменено) и дубликата нет
            List<Object> content = part.getJaxbElement().getContent();
            assertSame(existingField, findPageFieldParagraph(content),
                    "Existing field paragraph should be preserved (same instance)");
            assertEquals(1, countPageFieldParagraphs(content),
                    "No duplicate should be added");
        }

        @Test
        @DisplayName("Обычный текст PAGE не считается полем")
        void plainTextPage_isNotTreatedAsField() {
            // Часть с абзацем, содержащим обычный текст "PAGE" (w:t), не полем
            FooterPart part = createFooterPartWithPlainText("PAGE");

            PageNumberSettings settings = settingsWithPosition(PageNumberPosition.FOOTER_CENTER);
            applier.applyPageNumberField(settings, mainDocumentPart, sectPr);

            List<Object> content = part.getJaxbElement().getContent();
            // Текст "PAGE" не является полем → реальное поле должно быть добавлено
            assertEquals(1, countPageFieldParagraphs(content),
                    "Plain text PAGE is not a field; a real field must be added");
            // Абзац с текстом сохранён
            assertTrue(content.stream().anyMatch(e -> e instanceof P p
                    && "PAGE".equals(paragraphText(p))),
                    "User paragraph with plain text PAGE should be preserved");
        }

        @Test
        @DisplayName("Пользовательское содержимое сохраняется")
        void userContent_isPreserved() {
            // Часть с пользовательским абзацем
            FooterPart part = createFooterPartWithPlainText("Мой подвал");

            PageNumberSettings settings = settingsWithPosition(PageNumberPosition.FOOTER_CENTER);
            applier.applyPageNumberField(settings, mainDocumentPart, sectPr);

            List<Object> content = part.getJaxbElement().getContent();
            // Пользовательский абзац сохранён
            assertTrue(content.stream().anyMatch(e -> e instanceof P p
                    && "Мой подвал".equals(paragraphText(p))),
                    "User paragraph should be preserved");
            // Поле добавлено
            assertEquals(1, countPageFieldParagraphs(content),
                    "PAGE field should be added");
        }

        // --- helpers ---

        private PageNumberSettings settingsWithPosition(PageNumberPosition position) {
            return new PageNumberSettings(true, 1, PageNumberFormat.DECIMAL, position);
        }

        private FooterPart findDefaultFooterPart() {
            FooterReference ref = findDefaultFooterReference();
            return ref == null ? null : (FooterPart) resolveReference(ref.getId());
        }

        private FooterReference findDefaultFooterReference() {
            return sectPr.getEGHdrFtrReferences().stream()
                    .filter(r -> r instanceof FooterReference fr
                            && fr.getType() == HdrFtrRef.DEFAULT)
                    .map(r -> (FooterReference) r)
                    .findFirst()
                    .orElse(null);
        }

        private Part resolveReference(String refId) {
            Relationship rel = mainDocumentPart.getRelationshipsPart()
                    .getRelationshipByID(refId);
            try {
                URI base = mainDocumentPart.getPartName().getURI();
                URI target = base.resolve(rel.getTarget());
                PartName partName = new PartName(target, true);
                return mainDocumentPart.getPackage().getParts().get(partName);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }

        /**
         * Создаёт FooterPart с абзацем, содержащим обычный текст (w:t),
         * регистрирует его в пакете и добавляет DEFAULT-ссылку в SectPr.
         */
        private FooterPart createFooterPartWithPlainText(String text) {
            ObjectFactory wmlFactory = Context.getWmlObjectFactory();

            P paragraph = wmlFactory.createP();
            R run = wmlFactory.createR();
            Text t = wmlFactory.createText();
            t.setValue(text);
            t.setSpace("preserve");
            run.getContent().add(wmlFactory.createRT(t));
            paragraph.getContent().add(run);

            FooterPart part = factory.createFooterPart(
                    factory.nextAvailableFooterPartName(mainDocumentPart));
            part.getJaxbElement().getContent().add(paragraph);
            factory.addFooterPart(mainDocumentPart, part, sectPr, HdrFtrRef.DEFAULT);
            return part;
        }

        private long countPageFieldParagraphs(List<Object> content) {
            return content.stream()
                    .filter(e -> e instanceof P p && hasPageField(p))
                    .count();
        }

        private P findPageFieldParagraph(List<Object> content) {
            return content.stream()
                    .filter(e -> e instanceof P)
                    .map(e -> (P) e)
                    .filter(this::hasPageField)
                    .findFirst()
                    .orElse(null);
        }

        private boolean hasPageField(P paragraph) {
            return paragraph.getContent().stream()
                    .filter(e -> e instanceof R)
                    .map(e -> (R) e)
                    .anyMatch(this::hasPageFieldInstruction);
        }

        private boolean hasPageFieldInstruction(R run) {
            return run.getContent().stream()
                    .anyMatch(e -> e instanceof JAXBElement<?> je
                            && je.getName() != null
                            && "instrText".equals(je.getName().getLocalPart())
                            && je.getValue() instanceof Text text
                            && text.getValue() != null
                            && "PAGE".equals(text.getValue().trim()));
        }

        private String paragraphText(P paragraph) {
            StringBuilder sb = new StringBuilder();
            for (Object element : paragraph.getContent()) {
                if (element instanceof R run) {
                    for (Object re : run.getContent()) {
                        if (re instanceof JAXBElement<?> je
                                && je.getName() != null
                                && "t".equals(je.getName().getLocalPart())
                                && je.getValue() instanceof Text text) {
                            sb.append(text.getValue());
                        }
                    }
                }
            }
            return sb.toString();
        }
    }

    // =====================================================================
    // 8. Повторное применение при изменении конфигурации (синхронизация)
    // =====================================================================

    @Nested
    @DisplayName("Повторное применение при изменении конфигурации")
    class SyncOnReapply {

        private MainDocumentPart mainDocumentPart;
        private SectPr sectPr;
        private Docx4jHeaderFooterPartFactory factory;

        @BeforeEach
        void setUp() throws Exception {
            DocumentContext context = DocumentFactory.create();
            mainDocumentPart = context.getMainDocumentPart();
            sectPr = Context.getWmlObjectFactory().createSectPr();
            factory = new Docx4jHeaderFooterPartFactory();
        }

        // --- Сценарий 1: смена части (FOOTER_CENTER → HEADER_RIGHT) ---

        @Test
        @DisplayName("FOOTER_CENTER → HEADER_RIGHT: поле переносится в колонтитул, из подвала удаляется")
        void footerCenter_toHeaderRight_fieldMovesToHeader() {
            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.FOOTER_CENTER),
                    mainDocumentPart, sectPr);

            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.HEADER_RIGHT),
                    mainDocumentPart, sectPr);

            FooterPart footer = findDefaultFooterPart();
            assertNotNull(footer, "Footer part should still exist");
            assertEquals(
                    0,
                    countPageFieldParagraphs(footer.getJaxbElement().getContent()),
                    "PAGE field should be removed from footer");

            HeaderPart header = findDefaultHeaderPart();
            assertNotNull(header, "Header part should exist");
            assertEquals(
                    1,
                    countPageFieldParagraphs(header.getJaxbElement().getContent()),
                    "PAGE field should be in header");

            P field = findPageFieldParagraph(header.getJaxbElement().getContent());
            assertNotNull(field, "Field paragraph should be present");
            assertEquals(
                    JcEnumeration.RIGHT,
                    field.getPPr().getJc().getVal(),
                    "Alignment should be RIGHT");
        }

        // --- Сценарий 2: смена выравнивания в той же части ---

        @Test
        @DisplayName("FOOTER_CENTER → FOOTER_RIGHT: выравнивание обновлено in-place, тот же инстанс")
        void footerCenter_toFooterRight_alignmentUpdatedInPlace() {
            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.FOOTER_CENTER),
                    mainDocumentPart, sectPr);

            FooterPart footer = findDefaultFooterPart();
            P existingField = findPageFieldParagraph(footer.getJaxbElement().getContent());
            assertNotNull(existingField, "Field should be created on first apply");

            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.FOOTER_RIGHT),
                    mainDocumentPart, sectPr);

            List<Object> content = footer.getJaxbElement().getContent();
            P field = findPageFieldParagraph(content);
            assertSame(existingField, field,
                    "Same paragraph instance should be preserved");
            assertEquals(1, countPageFieldParagraphs(content), "No duplicate");
            assertEquals(
                    JcEnumeration.RIGHT,
                    field.getPPr().getJc().getVal(),
                    "Alignment should be updated to RIGHT");
        }

        // --- Сценарий 3: повторное применение без изменений ---

        @Test
        @DisplayName("FOOTER_CENTER → FOOTER_CENTER: поле не тронуто, тот же инстанс")
        void footerCenter_toFooterCenter_unchanged() {
            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.FOOTER_CENTER),
                    mainDocumentPart, sectPr);

            FooterPart footer = findDefaultFooterPart();
            P existingField = findPageFieldParagraph(footer.getJaxbElement().getContent());
            assertNotNull(existingField, "Field should be created on first apply");

            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.FOOTER_CENTER),
                    mainDocumentPart, sectPr);

            List<Object> content = footer.getJaxbElement().getContent();
            P field = findPageFieldParagraph(content);
            assertSame(existingField, field,
                    "Same paragraph instance should be preserved");
            assertEquals(1, countPageFieldParagraphs(content), "No duplicate");
            assertEquals(
                    JcEnumeration.CENTER,
                    field.getPPr().getJc().getVal(),
                    "Alignment should remain CENTER");
        }

        // --- Отключение нумерации (enabled=false) ---

        @Test
        @DisplayName("enabled=false: существующее поле PAGE удаляется")
        void enabledFalse_removesExistingField() {
            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.FOOTER_CENTER),
                    mainDocumentPart, sectPr);

            applier.applyPageNumberField(
                    settingsWithPosition(false, PageNumberPosition.FOOTER_CENTER),
                    mainDocumentPart, sectPr);

            FooterPart footer = findDefaultFooterPart();
            assertNotNull(footer, "Footer part should still exist");
            assertEquals(
                    0,
                    countPageFieldParagraphs(footer.getJaxbElement().getContent()),
                    "PAGE field should be removed when disabled");
        }

        @Test
        @DisplayName("enabled=false: поле удаляется из обеих DEFAULT-частей")
        void enabledFalse_removesFieldFromBothParts() {
            // Ручная подготовка: поле в подвале и в колонтитуле
            createFooterPartWithField(JcEnumeration.CENTER);
            createHeaderPartWithField(JcEnumeration.LEFT);

            applier.applyPageNumberField(
                    settingsWithPosition(false, PageNumberPosition.FOOTER_CENTER),
                    mainDocumentPart, sectPr);

            FooterPart footer = findDefaultFooterPart();
            HeaderPart header = findDefaultHeaderPart();
            assertNotNull(footer, "Footer part should exist");
            assertNotNull(header, "Header part should exist");
            assertEquals(
                    0,
                    countPageFieldParagraphs(footer.getJaxbElement().getContent()),
                    "PAGE field should be removed from footer");
            assertEquals(
                    0,
                    countPageFieldParagraphs(header.getJaxbElement().getContent()),
                    "PAGE field should be removed from header");
        }

        // --- Несколько полей PAGE в целевой части ---

        @Test
        @DisplayName("Несколько полей PAGE: сохраняется первое, остальные удаляются")
        void multipleFields_keepFirstRemoveRest() {
            // Ручная подготовка: два поля PAGE + пользовательский абзац
            FooterPart footer = createFooterPartWithFields(2, "Мой подвал");

            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.FOOTER_CENTER),
                    mainDocumentPart, sectPr);

            List<Object> content = footer.getJaxbElement().getContent();
            assertEquals(
                    1,
                    countPageFieldParagraphs(content),
                    "Exactly one PAGE field should remain");
            // Пользовательский абзац сохранён
            assertTrue(content.stream().anyMatch(e -> e instanceof P p
                            && "Мой подвал".equals(paragraphText(p))),
                    "User paragraph should be preserved");
        }

        // --- helpers ---

        private PageNumberSettings settingsWithPosition(
                boolean enabled,
                PageNumberPosition position) {
            return new PageNumberSettings(
                    enabled, 1, PageNumberFormat.DECIMAL, position);
        }

        private HeaderReference findDefaultHeaderReference() {
            return sectPr.getEGHdrFtrReferences().stream()
                    .filter(r -> r instanceof HeaderReference hr
                            && hr.getType() == HdrFtrRef.DEFAULT)
                    .map(r -> (HeaderReference) r)
                    .findFirst()
                    .orElse(null);
        }

        private FooterReference findDefaultFooterReference() {
            return sectPr.getEGHdrFtrReferences().stream()
                    .filter(r -> r instanceof FooterReference fr
                            && fr.getType() == HdrFtrRef.DEFAULT)
                    .map(r -> (FooterReference) r)
                    .findFirst()
                    .orElse(null);
        }

        private Part resolveReference(String refId) {
            Relationship rel = mainDocumentPart.getRelationshipsPart()
                    .getRelationshipByID(refId);
            try {
                URI base = mainDocumentPart.getPartName().getURI();
                URI target = base.resolve(rel.getTarget());
                PartName partName = new PartName(target, true);
                return mainDocumentPart.getPackage().getParts().get(partName);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }

        private HeaderPart findDefaultHeaderPart() {
            HeaderReference ref = findDefaultHeaderReference();
            return ref == null ? null : (HeaderPart) resolveReference(ref.getId());
        }

        private FooterPart findDefaultFooterPart() {
            FooterReference ref = findDefaultFooterReference();
            return ref == null ? null : (FooterPart) resolveReference(ref.getId());
        }

        /**
         * Создаёт FooterPart с одним абзацем поля PAGE с заданным выравниванием,
         * регистрирует его в пакете и добавляет DEFAULT-ссылку в SectPr.
         */
        private FooterPart createFooterPartWithField(JcEnumeration jc) {
            FooterPart part = factory.createFooterPart(
                    factory.nextAvailableFooterPartName(mainDocumentPart));
            part.getJaxbElement().getContent()
                    .add(createPageFieldParagraph(jc));
            factory.addFooterPart(mainDocumentPart, part, sectPr, HdrFtrRef.DEFAULT);
            return part;
        }

        /**
         * Создаёт HeaderPart с одним абзацем поля PAGE с заданным выравниванием,
         * регистрирует его в пакете и добавляет DEFAULT-ссылку в SectPr.
         */
        private HeaderPart createHeaderPartWithField(JcEnumeration jc) {
            HeaderPart part = factory.createHeaderPart(
                    factory.nextAvailableHeaderPartName(mainDocumentPart));
            part.getJaxbElement().getContent()
                    .add(createPageFieldParagraph(jc));
            factory.addHeaderPart(mainDocumentPart, part, sectPr, HdrFtrRef.DEFAULT);
            return part;
        }

        /**
         * Создаёт FooterPart с {@code count} абзацами поля PAGE и одним
         * пользовательским абзацем с текстом, регистрирует его в пакете
         * и добавляет DEFAULT-ссылку в SectPr.
         */
        private FooterPart createFooterPartWithFields(int count, String userText) {
            FooterPart part = factory.createFooterPart(
                    factory.nextAvailableFooterPartName(mainDocumentPart));
            for (int i = 0; i < count; i++) {
                part.getJaxbElement().getContent()
                        .add(createPageFieldParagraph(JcEnumeration.CENTER));
            }
            part.getJaxbElement().getContent()
                    .add(createTextParagraph(userText));
            factory.addFooterPart(mainDocumentPart, part, sectPr, HdrFtrRef.DEFAULT);
            return part;
        }

        /**
         * Создаёт абзац с полем PAGE и заданным выравниванием.
         *
         * <p>Структура поля: {@code w:fldChar(BEGIN)} →
         * {@code w:instrText(" PAGE ")} → {@code w:fldChar(SEPARATE)} →
         * {@code w:t("1")} → {@code w:fldChar(END)}.</p>
         */
        private P createPageFieldParagraph(JcEnumeration jc) {
            ObjectFactory wmlFactory = Context.getWmlObjectFactory();

            P paragraph = wmlFactory.createP();

            R run = wmlFactory.createR();
            FldChar begin = wmlFactory.createFldChar();
            begin.setFldCharType(STFldCharType.BEGIN);
            run.getContent().add(begin);

            Text instrText = wmlFactory.createText();
            instrText.setValue(" PAGE ");
            instrText.setSpace("preserve");
            run.getContent().add(wmlFactory.createRInstrText(instrText));

            FldChar separate = wmlFactory.createFldChar();
            separate.setFldCharType(STFldCharType.SEPARATE);
            run.getContent().add(separate);

            Text result = wmlFactory.createText();
            result.setValue("1");
            result.setSpace("preserve");
            run.getContent().add(wmlFactory.createRT(result));

            FldChar end = wmlFactory.createFldChar();
            end.setFldCharType(STFldCharType.END);
            run.getContent().add(end);

            paragraph.getContent().add(run);

            PPr pPr = wmlFactory.createPPr();
            Jc jcElement = wmlFactory.createJc();
            jcElement.setVal(jc);
            pPr.setJc(jcElement);
            paragraph.setPPr(pPr);

            return paragraph;
        }

        /**
         * Создаёт абзац с обычным текстом (w:t).
         */
        private P createTextParagraph(String text) {
            ObjectFactory wmlFactory = Context.getWmlObjectFactory();

            P paragraph = wmlFactory.createP();
            R run = wmlFactory.createR();
            Text t = wmlFactory.createText();
            t.setValue(text);
            t.setSpace("preserve");
            run.getContent().add(wmlFactory.createRT(t));
            paragraph.getContent().add(run);
            return paragraph;
        }

        private long countPageFieldParagraphs(List<Object> content) {
            return content.stream()
                    .filter(e -> e instanceof P p && hasPageField(p))
                    .count();
        }

        private P findPageFieldParagraph(List<Object> content) {
            return content.stream()
                    .filter(e -> e instanceof P)
                    .map(e -> (P) e)
                    .filter(this::hasPageField)
                    .findFirst()
                    .orElse(null);
        }

        private boolean hasPageField(P paragraph) {
            return paragraph.getContent().stream()
                    .filter(e -> e instanceof R)
                    .map(e -> (R) e)
                    .anyMatch(this::hasPageFieldInstruction);
        }

        private boolean hasPageFieldInstruction(R run) {
            return run.getContent().stream()
                    .anyMatch(e -> e instanceof JAXBElement<?> je
                            && je.getName() != null
                            && "instrText".equals(je.getName().getLocalPart())
                            && je.getValue() instanceof Text text
                            && text.getValue() != null
                            && "PAGE".equals(text.getValue().trim()));
        }

        private String paragraphText(P paragraph) {
            StringBuilder sb = new StringBuilder();
            for (Object element : paragraph.getContent()) {
                if (element instanceof R run) {
                    for (Object re : run.getContent()) {
                        if (re instanceof JAXBElement<?> je
                                && je.getName() != null
                                && "t".equals(je.getName().getLocalPart())
                                && je.getValue() instanceof Text text) {
                            sb.append(text.getValue());
                        }
                    }
                }
            }
            return sb.toString();
        }
    }

    // =====================================================================
    // 9. FIRST/EVEN-нумерация
    // =====================================================================

    @Nested
    @DisplayName("FIRST/EVEN-нумерация")
    class FirstEvenPageNumber {

        private MainDocumentPart mainDocumentPart;
        private SectPr sectPr;
        private Docx4jHeaderFooterPartFactory factory;

        @BeforeEach
        void setUp() throws Exception {
            DocumentContext context = DocumentFactory.create();
            mainDocumentPart = context.getMainDocumentPart();
            sectPr = Context.getWmlObjectFactory().createSectPr();
            factory = new Docx4jHeaderFooterPartFactory();
        }

        // --- Test 1: PAGE added to existing DEFAULT, FIRST, and EVEN ---

        @Test
        @DisplayName("PAGE добавляется в существующие DEFAULT, FIRST и EVEN подвалы")
        void pageAddedToExistingDefaultFirstEvenFooters() {
            FooterPart defaultFooter = createFooterPartWithText("default", HdrFtrRef.DEFAULT);
            FooterPart firstFooter = createFooterPartWithText("first", HdrFtrRef.FIRST);
            FooterPart evenFooter = createFooterPartWithText("even", HdrFtrRef.EVEN);

            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.FOOTER_CENTER),
                    mainDocumentPart, sectPr);

            assertEquals(1, countPageFieldParagraphs(defaultFooter),
                    "PAGE should be in DEFAULT footer");
            assertEquals(1, countPageFieldParagraphs(firstFooter),
                    "PAGE should be in FIRST footer");
            assertEquals(1, countPageFieldParagraphs(evenFooter),
                    "PAGE should be in EVEN footer");

            // User content preserved
            assertTrue(defaultFooter.getJaxbElement().getContent().stream()
                    .anyMatch(e -> e instanceof P p && "default".equals(paragraphText(p))),
                    "User content in DEFAULT footer should be preserved");
            assertTrue(firstFooter.getJaxbElement().getContent().stream()
                    .anyMatch(e -> e instanceof P p && "first".equals(paragraphText(p))),
                    "User content in FIRST footer should be preserved");
            assertTrue(evenFooter.getJaxbElement().getContent().stream()
                    .anyMatch(e -> e instanceof P p && "even".equals(paragraphText(p))),
                    "User content in EVEN footer should be preserved");
        }

        // --- Test 2: Missing FIRST/EVEN parts are NOT created ---

        @Test
        @DisplayName("Отсутствующие FIRST/EVEN-части не создаются")
        void missingFirstEvenParts_notCreated() {
            createFooterPartWithText("default", HdrFtrRef.DEFAULT);

            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.FOOTER_CENTER),
                    mainDocumentPart, sectPr);

            assertNotNull(findFooterReference(HdrFtrRef.DEFAULT),
                    "DEFAULT reference should exist");
            assertNull(findFooterReference(HdrFtrRef.FIRST),
                    "FIRST reference should not be created");
            assertNull(findFooterReference(HdrFtrRef.EVEN),
                    "EVEN reference should not be created");

            assertEquals(1, partNames("/word/footer").size(),
                    "Should have exactly 1 footer part");
        }

        // --- Test 3: On HEADER/FOOTER switch, PAGE removed from all own variants ---

        @Test
        @DisplayName("Смена FOOTER→HEADER: PAGE удаляется из всех собственных подвалов")
        void footerToHeader_pageRemovedFromAllOwnFooters() {
            FooterPart defaultFooter = createFooterPartWithField(JcEnumeration.CENTER, HdrFtrRef.DEFAULT);
            FooterPart firstFooter = createFooterPartWithField(JcEnumeration.CENTER, HdrFtrRef.FIRST);
            FooterPart evenFooter = createFooterPartWithField(JcEnumeration.CENTER, HdrFtrRef.EVEN);

            applier.applyPageNumberField(
                    settingsWithPosition(true, PageNumberPosition.HEADER_CENTER),
                    mainDocumentPart, sectPr);

            // PAGE removed from all footers
            assertEquals(0, countPageFieldParagraphs(defaultFooter),
                    "PAGE should be removed from DEFAULT footer");
            assertEquals(0, countPageFieldParagraphs(firstFooter),
                    "PAGE should be removed from FIRST footer");
            assertEquals(0, countPageFieldParagraphs(evenFooter),
                    "PAGE should be removed from EVEN footer");

            // PAGE in DEFAULT header (created)
            HeaderPart defaultHeader = findHeaderPart(HdrFtrRef.DEFAULT);
            assertNotNull(defaultHeader, "DEFAULT header should be created");
            assertEquals(1, countPageFieldParagraphs(defaultHeader),
                    "PAGE should be in DEFAULT header");

            // No FIRST/EVEN header parts created
            assertNull(findHeaderReference(HdrFtrRef.FIRST),
                    "FIRST header reference should not be created");
            assertNull(findHeaderReference(HdrFtrRef.EVEN),
                    "EVEN header reference should not be created");
        }

        // --- Test 4: enabled=false removes PAGE from all own variants ---

        @Test
        @DisplayName("enabled=false: PAGE удаляется из всех собственных вариантов обеих позиций")
        void enabledFalse_removesPageFromAllOwnVariants() {
            FooterPart defaultFooter = createFooterPartWithField(JcEnumeration.CENTER, HdrFtrRef.DEFAULT);
            FooterPart firstFooter = createFooterPartWithField(JcEnumeration.CENTER, HdrFtrRef.FIRST);
            FooterPart evenFooter = createFooterPartWithField(JcEnumeration.CENTER, HdrFtrRef.EVEN);
            HeaderPart defaultHeader = createHeaderPartWithField(JcEnumeration.LEFT, HdrFtrRef.DEFAULT);
            HeaderPart firstHeader = createHeaderPartWithField(JcEnumeration.LEFT, HdrFtrRef.FIRST);
            HeaderPart evenHeader = createHeaderPartWithField(JcEnumeration.LEFT, HdrFtrRef.EVEN);

            applier.applyPageNumberField(
                    settingsWithPosition(false, PageNumberPosition.FOOTER_CENTER),
                    mainDocumentPart, sectPr);

            // PAGE removed from all footers
            assertEquals(0, countPageFieldParagraphs(defaultFooter),
                    "PAGE should be removed from DEFAULT footer");
            assertEquals(0, countPageFieldParagraphs(firstFooter),
                    "PAGE should be removed from FIRST footer");
            assertEquals(0, countPageFieldParagraphs(evenFooter),
                    "PAGE should be removed from EVEN footer");

            // PAGE removed from all headers
            assertEquals(0, countPageFieldParagraphs(defaultHeader),
                    "PAGE should be removed from DEFAULT header");
            assertEquals(0, countPageFieldParagraphs(firstHeader),
                    "PAGE should be removed from FIRST header");
            assertEquals(0, countPageFieldParagraphs(evenHeader),
                    "PAGE should be removed from EVEN header");
        }

        // --- helpers ---

        private PageNumberSettings settingsWithPosition(
                boolean enabled,
                PageNumberPosition position) {
            return new PageNumberSettings(
                    enabled, 1, PageNumberFormat.DECIMAL, position);
        }

        private Set<String> partNames(String prefix) {
            return mainDocumentPart.getPackage()
                    .getParts().getParts().keySet().stream()
                    .filter(p -> p.getName().startsWith(prefix))
                    .map(PartName::getName)
                    .collect(Collectors.toSet());
        }

        private FooterReference findFooterReference(HdrFtrRef type) {
            return sectPr.getEGHdrFtrReferences().stream()
                    .filter(r -> r instanceof FooterReference fr
                            && fr.getType() == type)
                    .map(r -> (FooterReference) r)
                    .findFirst()
                    .orElse(null);
        }

        private HeaderReference findHeaderReference(HdrFtrRef type) {
            return sectPr.getEGHdrFtrReferences().stream()
                    .filter(r -> r instanceof HeaderReference hr
                            && hr.getType() == type)
                    .map(r -> (HeaderReference) r)
                    .findFirst()
                    .orElse(null);
        }

        private Part resolveReference(String refId) {
            Relationship rel = mainDocumentPart.getRelationshipsPart()
                    .getRelationshipByID(refId);
            try {
                URI base = mainDocumentPart.getPartName().getURI();
                URI target = base.resolve(rel.getTarget());
                PartName partName = new PartName(target, true);
                return mainDocumentPart.getPackage().getParts().get(partName);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }

        private HeaderPart findHeaderPart(HdrFtrRef type) {
            HeaderReference ref = findHeaderReference(type);
            return ref == null ? null : (HeaderPart) resolveReference(ref.getId());
        }

        /**
         * Создаёт FooterPart с текстовым абзацем, регистрирует в пакете
         * и добавляет ссылку заданного типа в SectPr.
         */
        private FooterPart createFooterPartWithText(String text, HdrFtrRef type) {
            FooterPart part = factory.createFooterPart(
                    factory.nextAvailableFooterPartName(mainDocumentPart));
            part.getJaxbElement().getContent().add(createTextParagraph(text));
            factory.addFooterPart(mainDocumentPart, part, sectPr, type);
            return part;
        }

        /**
         * Создаёт FooterPart с полем PAGE, регистрирует в пакете
         * и добавляет ссылку заданного типа в SectPr.
         */
        private FooterPart createFooterPartWithField(JcEnumeration jc, HdrFtrRef type) {
            FooterPart part = factory.createFooterPart(
                    factory.nextAvailableFooterPartName(mainDocumentPart));
            part.getJaxbElement().getContent().add(createPageFieldParagraph(jc));
            factory.addFooterPart(mainDocumentPart, part, sectPr, type);
            return part;
        }

        /**
         * Создаёт HeaderPart с полем PAGE, регистрирует в пакете
         * и добавляет ссылку заданного типа в SectPr.
         */
        private HeaderPart createHeaderPartWithField(JcEnumeration jc, HdrFtrRef type) {
            HeaderPart part = factory.createHeaderPart(
                    factory.nextAvailableHeaderPartName(mainDocumentPart));
            part.getJaxbElement().getContent().add(createPageFieldParagraph(jc));
            factory.addHeaderPart(mainDocumentPart, part, sectPr, type);
            return part;
        }

        private P createPageFieldParagraph(JcEnumeration jc) {
            ObjectFactory wmlFactory = Context.getWmlObjectFactory();

            P paragraph = wmlFactory.createP();

            R run = wmlFactory.createR();
            FldChar begin = wmlFactory.createFldChar();
            begin.setFldCharType(STFldCharType.BEGIN);
            run.getContent().add(begin);

            Text instrText = wmlFactory.createText();
            instrText.setValue(" PAGE ");
            instrText.setSpace("preserve");
            run.getContent().add(wmlFactory.createRInstrText(instrText));

            FldChar separate = wmlFactory.createFldChar();
            separate.setFldCharType(STFldCharType.SEPARATE);
            run.getContent().add(separate);

            Text result = wmlFactory.createText();
            result.setValue("1");
            result.setSpace("preserve");
            run.getContent().add(wmlFactory.createRT(result));

            FldChar end = wmlFactory.createFldChar();
            end.setFldCharType(STFldCharType.END);
            run.getContent().add(end);

            paragraph.getContent().add(run);

            PPr pPr = wmlFactory.createPPr();
            Jc jcElement = wmlFactory.createJc();
            jcElement.setVal(jc);
            pPr.setJc(jcElement);
            paragraph.setPPr(pPr);

            return paragraph;
        }

        private P createTextParagraph(String text) {
            ObjectFactory wmlFactory = Context.getWmlObjectFactory();

            P paragraph = wmlFactory.createP();
            R run = wmlFactory.createR();
            Text t = wmlFactory.createText();
            t.setValue(text);
            t.setSpace("preserve");
            run.getContent().add(wmlFactory.createRT(t));
            paragraph.getContent().add(run);
            return paragraph;
        }

        private long countPageFieldParagraphs(Part part) {
            if (part instanceof FooterPart fp) {
                return fp.getJaxbElement().getContent().stream()
                        .filter(e -> e instanceof P p && hasPageField(p))
                        .count();
            } else if (part instanceof HeaderPart hp) {
                return hp.getJaxbElement().getContent().stream()
                        .filter(e -> e instanceof P p && hasPageField(p))
                        .count();
            }
            return 0;
        }

        private boolean hasPageField(P paragraph) {
            return paragraph.getContent().stream()
                    .filter(e -> e instanceof R)
                    .map(e -> (R) e)
                    .anyMatch(this::hasPageFieldInstruction);
        }

        private boolean hasPageFieldInstruction(R run) {
            return run.getContent().stream()
                    .anyMatch(e -> e instanceof JAXBElement<?> je
                            && je.getName() != null
                            && "instrText".equals(je.getName().getLocalPart())
                            && je.getValue() instanceof Text text
                            && text.getValue() != null
                            && "PAGE".equals(text.getValue().trim()));
        }

        private String paragraphText(P paragraph) {
            StringBuilder sb = new StringBuilder();
            for (Object element : paragraph.getContent()) {
                if (element instanceof R run) {
                    for (Object re : run.getContent()) {
                        if (re instanceof JAXBElement<?> je
                                && je.getName() != null
                                && "t".equals(je.getName().getLocalPart())
                                && je.getValue() instanceof Text text) {
                            sb.append(text.getValue());
                        }
                    }
                }
            }
            return sb.toString();
        }
    }
}
