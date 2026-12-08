package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;
import java.math.BigInteger;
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
import org.docx4j.wml.CTPageNumber;
import org.docx4j.wml.FooterReference;
import org.docx4j.wml.HdrFtrRef;
import org.docx4j.wml.HeaderReference;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.NumberFormat;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.R;
import org.docx4j.wml.SectPr;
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
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberPosition;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.SectionBreak;

/**
 * Интеграционный тест нумерации страниц в документе с несколькими секциями.
 *
 * <p>Сценарий: три секции с разными настройками нумерации:
 * <ul>
 *   <li>Секция 1: startFrom=1, DECIMAL, FOOTER_CENTER</li>
 *   <li>Секция 2: startFrom=1, DECIMAL, FOOTER_RIGHT</li>
 *   <li>Секция 3: startFrom=5, UPPER_ROMAN, HEADER_CENTER</li>
 * </ul>
 *
 * <p>Проверяется:
 * <ul>
 *   <li>каждая секция имеет собственный {@code w:pgNumType};</li>
 *   <li>поля PAGE находятся в правильных частях (колонтитул/подвал) с
 *       правильным выравниванием;</li>
 *   <li>секции независимы — изменение настроек одной секции не затрагивает
 *       части другой;</li>
 *   <li>ссылки Header/Footer между секциями не создаются ошибочно;</li>
 *   <li>наследование Header/Footer работает корректно в связке с нумерацией;</li>
 *   <li>все три конфигурации сохраняются после save/reload.</li>
 * </ul>
 */
@DisplayName("Нумерация страниц в документе с несколькими секциями")
class PageNumberMultiSectionTest {

    /**
     * Строит документ с тремя секциями:
     * <ol>
     *   <li>startFrom=1, DECIMAL, FOOTER_CENTER</li>
     *   <li>startFrom=1, DECIMAL, FOOTER_RIGHT</li>
     *   <li>startFrom=5, UPPER_ROMAN, HEADER_CENTER</li>
     * </ol>
     */
    private DocumentContext buildThreeSectionDocument() {
        try {
            DocumentContext context = DocumentFactory.create();
            DocumentBuilder builder = new DocumentBuilder(context);

            // Секция 1: startFrom=1, DECIMAL, FOOTER_CENTER
            builder.section()
                    .id("section-1")
                    .pageSettings(pageSettingsWithPageNumber(
                            pageNumber(1, PageNumberFormat.DECIMAL,
                                    PageNumberPosition.FOOTER_CENTER)))
                    .apply();

            // Секция 2: startFrom=1, DECIMAL, FOOTER_RIGHT
            builder.section()
                    .id("section-2")
                    .sectionBreak(SectionBreak.NEXT_PAGE)
                    .pageSettings(pageSettingsWithPageNumber(
                            pageNumber(1, PageNumberFormat.DECIMAL,
                                    PageNumberPosition.FOOTER_RIGHT)))
                    .apply();

            // Секция 3: startFrom=5, UPPER_ROMAN, HEADER_CENTER
            builder.section()
                    .id("section-3")
                    .sectionBreak(SectionBreak.NEXT_PAGE)
                    .pageSettings(pageSettingsWithPageNumber(
                            pageNumber(5, PageNumberFormat.UPPER_ROMAN,
                                    PageNumberPosition.HEADER_CENTER)))
                    .apply();

            return context;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to build document", e);
        }
    }

    /**
     * Каждая секция имеет собственный {@code w:pgNumType} с правильным
     * форматом и начальным номером.
     */
    @Test
    @DisplayName("Каждая секция имеет собственный pgNumType")
    void threeSections_eachHasOwnPgNumType() {
        DocumentContext context = buildThreeSectionDocument();
        List<SectPr> sectPrs = allSectionSectPrs(context);

        assertEquals(3, sectPrs.size(), "Ожидается 3 секции");

        // Секция 1: DECIMAL, start=1
        CTPageNumber pg1 = sectPrs.get(0).getPgNumType();
        assertNotNull(pg1, "Секция 1 должна иметь pgNumType");
        assertEquals(NumberFormat.DECIMAL, pg1.getFmt(),
                "Секция 1: формат должен быть DECIMAL");
        assertEquals(BigInteger.ONE, pg1.getStart(),
                "Секция 1: start должен быть 1");

        // Секция 2: DECIMAL, start=1
        CTPageNumber pg2 = sectPrs.get(1).getPgNumType();
        assertNotNull(pg2, "Секция 2 должна иметь pgNumType");
        assertEquals(NumberFormat.DECIMAL, pg2.getFmt(),
                "Секция 2: формат должен быть DECIMAL");
        assertEquals(BigInteger.ONE, pg2.getStart(),
                "Секция 2: start должен быть 1");

        // Секция 3: UPPER_ROMAN, start=5
        CTPageNumber pg3 = sectPrs.get(2).getPgNumType();
        assertNotNull(pg3, "Секция 3 должна иметь pgNumType");
        assertEquals(NumberFormat.UPPER_ROMAN, pg3.getFmt(),
                "Секция 3: формат должен быть UPPER_ROMAN");
        assertEquals(BigInteger.valueOf(5), pg3.getStart(),
                "Секция 3: start должен быть 5");
    }

    /**
     * Поля PAGE находятся в правильных частях с правильным выравниванием:
     * <ul>
     *   <li>Секция 1: подвал, CENTER</li>
     *   <li>Секция 2: подвал, RIGHT</li>
     *   <li>Секция 3: колонтитул, CENTER</li>
     * </ul>
     */
    @Test
    @DisplayName("Поля PAGE в правильных частях с правильным выравниванием")
    void threeSections_pageFieldsInCorrectParts() {
        DocumentContext context = buildThreeSectionDocument();
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();
        List<SectPr> sectPrs = allSectionSectPrs(context);

        // Секция 1: подвал, CENTER
        FooterReference footer1 = findFooterReference(sectPrs.get(0), HdrFtrRef.DEFAULT);
        assertNotNull(footer1, "Секция 1 должна иметь DEFAULT-ссылку на подвал");
        Part part1 = resolveReference(mainDocumentPart, footer1.getId());
        assertInstanceOf(FooterPart.class, part1);
        P field1 = findPageFieldParagraph(part1);
        assertNotNull(field1, "Секция 1: поле PAGE должно быть в подвале");
        assertEquals(JcEnumeration.CENTER, getAlignment(field1),
                "Секция 1: выравнивание должно быть CENTER");

        // Секция 2: подвал, RIGHT
        FooterReference footer2 = findFooterReference(sectPrs.get(1), HdrFtrRef.DEFAULT);
        assertNotNull(footer2, "Секция 2 должна иметь DEFAULT-ссылку на подвал");
        Part part2 = resolveReference(mainDocumentPart, footer2.getId());
        assertInstanceOf(FooterPart.class, part2);
        P field2 = findPageFieldParagraph(part2);
        assertNotNull(field2, "Секция 2: поле PAGE должно быть в подвале");
        assertEquals(JcEnumeration.RIGHT, getAlignment(field2),
                "Секция 2: выравнивание должно быть RIGHT");

        // Секция 3: колонтитул, CENTER
        HeaderReference header3 = findHeaderReference(sectPrs.get(2), HdrFtrRef.DEFAULT);
        assertNotNull(header3, "Секция 3 должна иметь DEFAULT-ссылку на колонтитул");
        Part part3 = resolveReference(mainDocumentPart, header3.getId());
        assertInstanceOf(HeaderPart.class, part3);
        P field3 = findPageFieldParagraph(part3);
        assertNotNull(field3, "Секция 3: поле PAGE должно быть в колонтитуле");
        assertEquals(JcEnumeration.CENTER, getAlignment(field3),
                "Секция 3: выравнивание должно быть CENTER");
    }

    /**
     * Подвалы секций 1 и 2 независимы: разные ссылки, разные части,
     * содержимое не смешивается.
     */
    @Test
    @DisplayName("Подвалы секций 1 и 2 независимы")
    void threeSections_footerPartsAreIndependent() {
        DocumentContext context = buildThreeSectionDocument();
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();
        List<SectPr> sectPrs = allSectionSectPrs(context);

        FooterReference footer1 = findFooterReference(sectPrs.get(0), HdrFtrRef.DEFAULT);
        FooterReference footer2 = findFooterReference(sectPrs.get(1), HdrFtrRef.DEFAULT);
        assertNotNull(footer1, "Секция 1 должна иметь ссылку на подвал");
        assertNotNull(footer2, "Секция 2 должна иметь ссылку на подвал");

        // Разные идентификаторы ссылок
        assertNotEquals(footer1.getId(), footer2.getId(),
                "Секции 1 и 2 должны ссылаться на разные подвалы");

        // Разные части
        Part part1 = resolveReference(mainDocumentPart, footer1.getId());
        Part part2 = resolveReference(mainDocumentPart, footer2.getId());
        assertNotEquals(part1.getPartName(), part2.getPartName(),
                "Секции 1 и 2 должны использовать разные части подвала");

        // Содержимое не смешивается: в подвале секции 1 — только CENTER,
        // в подвале секции 2 — только RIGHT
        P field1 = findPageFieldParagraph(part1);
        P field2 = findPageFieldParagraph(part2);
        assertNotNull(field1, "Подвал секции 1 должен содержать поле PAGE");
        assertNotNull(field2, "Подвал секции 2 должен содержать поле PAGE");
        assertEquals(JcEnumeration.CENTER, getAlignment(field1),
                "Подвал секции 1: выравнивание CENTER");
        assertEquals(JcEnumeration.RIGHT, getAlignment(field2),
                "Подвал секции 2: выравнивание RIGHT");

        // В каждом подвале ровно одно поле PAGE
        assertEquals(1, countPageFieldParagraphs(part1),
                "В подвале секции 1 должно быть ровно 1 поле PAGE");
        assertEquals(1, countPageFieldParagraphs(part2),
                "В подвале секции 2 должно быть ровно 1 поле PAGE");
    }

    /**
     * Ссылки Header/Footer между секциями не создаются ошибочно:
     * <ul>
     *   <li>Секция 1: ровно 1 подвал, 0 колонтитулов</li>
     *   <li>Секция 2: ровно 1 подвал, 0 колонтитулов</li>
     *   <li>Секция 3: ровно 1 колонтитул, 0 подвалов</li>
     * </ul>
     */
    @Test
    @DisplayName("Ссылки Header/Footer между секциями не создаются ошибочно")
    void threeSections_noErroneousCrossReferences() {
        DocumentContext context = buildThreeSectionDocument();
        List<SectPr> sectPrs = allSectionSectPrs(context);

        // Секция 1: 1 подвал, 0 колонтитулов
        assertEquals(1, countFooterReferences(sectPrs.get(0)),
                "Секция 1: ровно 1 ссылка на подвал");
        assertEquals(0, countHeaderReferences(sectPrs.get(0)),
                "Секция 1: 0 ссылок на колонтитул");

        // Секция 2: 1 подвал, 0 колонтитулов
        assertEquals(1, countFooterReferences(sectPrs.get(1)),
                "Секция 2: ровно 1 ссылка на подвал");
        assertEquals(0, countHeaderReferences(sectPrs.get(1)),
                "Секция 2: 0 ссылок на колонтитул");

        // Секция 3: 0 подвалов, 1 колонтитул
        assertEquals(0, countFooterReferences(sectPrs.get(2)),
                "Секция 3: 0 ссылок на подвал");
        assertEquals(1, countHeaderReferences(sectPrs.get(2)),
                "Секция 3: ровно 1 ссылка на колонтитул");
    }

    /**
     * Наследование Header/Footer в связке с нумерацией: секция 3 использует
     * колонтитул (HEADER_CENTER), но не имеет собственного подвала. Поэтому
     * она наследует подвал секции 2 (FOOTER_RIGHT). Это корректное поведение
     * OOXML: нумерация секции 3 отображается в её собственном колонтитуле,
     * а унаследованный подвал секции 2 не создаёт дублирующего поля.
     */
    @Test
    @DisplayName("Секция с колонтитулом наследует подвал предыдущей секции")
    void threeSections_headerSectionInheritsPreviousFooter() {
        DocumentContext context = buildThreeSectionDocument();
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();
        List<SectPr> sectPrs = allSectionSectPrs(context);

        // Секция 3 не имеет собственного подвала
        FooterReference footer3 = findFooterReference(sectPrs.get(2), HdrFtrRef.DEFAULT);
        assertNull(footer3, "Секция 3 не должна иметь собственного подвала");

        // Секция 3 имеет собственный колонтитул
        HeaderReference header3 = findHeaderReference(sectPrs.get(2), HdrFtrRef.DEFAULT);
        assertNotNull(header3, "Секция 3 должна иметь собственный колонтитул");

        // Колонтитул секции 3 — это отдельная часть (не подвал)
        Part headerPart3 = resolveReference(mainDocumentPart, header3.getId());
        assertInstanceOf(HeaderPart.class, headerPart3);

        // Подвал секции 2 — это отдельная часть
        FooterReference footer2 = findFooterReference(sectPrs.get(1), HdrFtrRef.DEFAULT);
        assertNotNull(footer2, "Секция 2 должна иметь подвал");
        Part footerPart2 = resolveReference(mainDocumentPart, footer2.getId());
        assertInstanceOf(FooterPart.class, footerPart2);

        // Колонтитул секции 3 и подвал секции 2 — разные части
        assertNotEquals(headerPart3.getPartName(), footerPart2.getPartName(),
                "Колонтитул секции 3 и подвал секции 2 должны быть разными частями");

        // В колонтитуле секции 3 ровно одно поле PAGE (CENTER)
        assertEquals(1, countPageFieldParagraphs(headerPart3),
                "В колонтитуле секции 3 должно быть ровно 1 поле PAGE");
        P field3 = findPageFieldParagraph(headerPart3);
        assertEquals(JcEnumeration.CENTER, getAlignment(field3),
                "Колонтитул секции 3: выравнивание CENTER");
    }

    /**
     * Все три конфигурации сохраняются после save/reload:
     * pgNumType, части, поля PAGE и выравнивание.
     */
    @Test
    @DisplayName("Все конфигурации сохраняются после save/reload")
    void threeSections_allConfigurationsPreservedAfterReload(@TempDir Path tempDir)
            throws Exception {

        DocumentContext context = buildThreeSectionDocument();
        File file = tempDir.resolve("multi-section-page-number.docx").toFile();
        context.getWordPackage().save(file);

        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainDocumentPart = reloaded.getMainDocumentPart();
        Body body = mainDocumentPart.getJaxbElement().getBody();
        List<SectPr> sectPrs = allSectionSectPrs(body);

        assertEquals(3, sectPrs.size(), "После reload ожидается 3 секции");

        // pgNumType каждой секции
        assertEquals(NumberFormat.DECIMAL, sectPrs.get(0).getPgNumType().getFmt());
        assertEquals(BigInteger.ONE, sectPrs.get(0).getPgNumType().getStart());
        assertEquals(NumberFormat.DECIMAL, sectPrs.get(1).getPgNumType().getFmt());
        assertEquals(BigInteger.ONE, sectPrs.get(1).getPgNumType().getStart());
        assertEquals(NumberFormat.UPPER_ROMAN, sectPrs.get(2).getPgNumType().getFmt());
        assertEquals(BigInteger.valueOf(5), sectPrs.get(2).getPgNumType().getStart());

        // Поля PAGE в правильных частях с правильным выравниванием
        FooterReference footer1 = findFooterReference(sectPrs.get(0), HdrFtrRef.DEFAULT);
        assertNotNull(footer1, "Секция 1: ссылка на подвал должна сохраниться");
        Part part1 = resolveReference(mainDocumentPart, footer1.getId());
        P field1 = findPageFieldParagraph(part1);
        assertNotNull(field1, "Секция 1: поле PAGE должно сохраниться");
        assertEquals(JcEnumeration.CENTER, getAlignment(field1));

        FooterReference footer2 = findFooterReference(sectPrs.get(1), HdrFtrRef.DEFAULT);
        assertNotNull(footer2, "Секция 2: ссылка на подвал должна сохраниться");
        Part part2 = resolveReference(mainDocumentPart, footer2.getId());
        P field2 = findPageFieldParagraph(part2);
        assertNotNull(field2, "Секция 2: поле PAGE должно сохраниться");
        assertEquals(JcEnumeration.RIGHT, getAlignment(field2));

        HeaderReference header3 = findHeaderReference(sectPrs.get(2), HdrFtrRef.DEFAULT);
        assertNotNull(header3, "Секция 3: ссылка на колонтитул должна сохраниться");
        Part part3 = resolveReference(mainDocumentPart, header3.getId());
        P field3 = findPageFieldParagraph(part3);
        assertNotNull(field3, "Секция 3: поле PAGE должно сохраниться");
        assertEquals(JcEnumeration.CENTER, getAlignment(field3));
    }

    // ==================== Хелперы ====================

    /**
     * Собирает все SectPr секций в порядке следования:
     * сначала SectPr из абзацев-разрывов (PPr), затем финальный body.SectPr.
     */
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

    private int countFooterReferences(SectPr sectPr) {
        return (int) sectPr.getEGHdrFtrReferences().stream()
                .filter(r -> r instanceof FooterReference)
                .count();
    }

    private int countHeaderReferences(SectPr sectPr) {
        return (int) sectPr.getEGHdrFtrReferences().stream()
                .filter(r -> r instanceof HeaderReference)
                .count();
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
     * Находит абзац с полем PAGE в части колонтитула/подвала.
     * Возвращает {@code null}, если абзац не найден.
     */
    private P findPageFieldParagraph(Part part) {
        if (part instanceof HeaderPart hp) {
            return hp.getJaxbElement().getContent().stream()
                    .filter(e -> e instanceof P)
                    .map(e -> (P) e)
                    .filter(this::hasPageField)
                    .findFirst()
                    .orElse(null);
        } else if (part instanceof FooterPart fp) {
            return fp.getJaxbElement().getContent().stream()
                    .filter(e -> e instanceof P)
                    .map(e -> (P) e)
                    .filter(this::hasPageField)
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    private long countPageFieldParagraphs(Part part) {
        if (part instanceof HeaderPart hp) {
            return hp.getJaxbElement().getContent().stream()
                    .filter(e -> e instanceof P)
                    .map(e -> (P) e)
                    .filter(this::hasPageField)
                    .count();
        } else if (part instanceof FooterPart fp) {
            return fp.getJaxbElement().getContent().stream()
                    .filter(e -> e instanceof P)
                    .map(e -> (P) e)
                    .filter(this::hasPageField)
                    .count();
        }
        return 0;
    }

    /**
     * Проверяет, содержит ли абзац поле PAGE (по инструкции {@code w:instrText}
     * со значением {@code PAGE}). Работает и в памяти, и после reload.
     */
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

    /**
     * Возвращает выравнивание абзаца ({@code w:jc}).
     */
    private JcEnumeration getAlignment(P paragraph) {
        PPr pPr = paragraph.getPPr();
        assertNotNull(pPr, "Абзац должен иметь PPr");
        assertNotNull(pPr.getJc(), "Абзац должен иметь выравнивание");
        return pPr.getJc().getVal();
    }
}
