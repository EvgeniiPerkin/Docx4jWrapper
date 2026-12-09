package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.ArrayList;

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
import org.docx4j.wml.HeaderReference;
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
 * Тесты наследования поля {@code PAGE} между секциями.
 *
 * <p>Секция без собственных ссылок на колонтитул/подвал наследует части
 * предыдущей секции: её {@code SectPr} не содержит
 * {@code HeaderReference}/{@code FooterReference}, и Word использует
 * общий Header/Footer Part. Эти тесты фиксируют, что синхронизация
 * нумерации в новой секции не удаляет и не изменяет поле {@code PAGE},
 * унаследованное от предыдущей секции:</p>
 * <ul>
 *   <li>секция без нумерации наследует подвал предыдущей секции,
 *       унаследованное поле {@code PAGE} сохраняется;</li>
 *   <li>синхронизация в новой секции создаёт собственную часть и не
 *       затрагивает унаследованную (абзац поля не заменяется и не
 *       изменяется — тот же инстанс);</li>
 *   <li>отключение нумерации в новой секции не удаляет унаследованное
 *       поле {@code PAGE};</li>
 *   <li>наследование сохраняется после save/reload.</li>
 * </ul>
 */
@DisplayName("Наследование PAGE между секциями")
class PageNumberInheritanceTest {

    /**
     * Секция 2 без нумерации наследует подвал секции 1:
     * её {@code SectPr} не содержит ссылок, а унаследованное поле
     * {@code PAGE} в подвале секции 1 сохраняется.
     */
    @Test
    @DisplayName("Секция без нумерации наследует подвал, унаследованное поле PAGE сохраняется")
    void sectionWithoutPageNumber_inheritsFooter_fieldPreserved() {
        DocumentContext context = buildTwoSectionDocument(
                pageNumber(1, PageNumberFormat.DECIMAL,
                        PageNumberPosition.FOOTER_CENTER),
                null);
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();
        List<SectPr> sectPrs = allSectionSectPrs(context);

        assertEquals(2, sectPrs.size(), "Ожидается 2 секции");

        // Секция 2 не имеет собственных ссылок — наследует подвал секции 1
        assertNull(findFooterReference(sectPrs.get(1), HdrFtrRef.DEFAULT),
                "Секция 2 не должна иметь собственного подвала");
        assertEquals(0, countHeaderReferences(sectPrs.get(1)),
                "Секция 2 не должна иметь собственных колонтитулов");

        // Унаследованный подвал секции 1: ровно одно поле PAGE, CENTER
        FooterReference footer1 = findFooterReference(sectPrs.get(0), HdrFtrRef.DEFAULT);
        assertNotNull(footer1, "Секция 1 должна иметь DEFAULT-ссылку на подвал");
        Part footerPart1 = resolveReference(mainDocumentPart, footer1.getId());
        assertInstanceOf(FooterPart.class, footerPart1);
        assertEquals(1, countPageFieldParagraphs(footerPart1),
                "В унаследованном подвале должно быть ровно 1 поле PAGE");
        assertEquals(JcEnumeration.CENTER,
                getAlignment(findPageFieldParagraph(footerPart1)),
                "Унаследованное поле PAGE должно сохранить выравнивание CENTER");
    }

    /**
     * Синхронизация в новой секции создаёт собственную часть и не
     * затрагивает унаследованную: абзац поля {@code PAGE} в подвале
     * секции 1 не заменяется и не изменяется (тот же инстанс).
     */
    @Test
    @DisplayName("Синхронизация в новой секции не изменяет унаследованное поле PAGE")
    void syncInNewSection_keepsInheritedFieldInstance() throws Exception {
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        // Секция 1: FOOTER_CENTER
        builder.section()
                .id("section-1")
                .pageSettings(pageSettingsWithPageNumber(
                        pageNumber(1, PageNumberFormat.DECIMAL,
                                PageNumberPosition.FOOTER_CENTER)))
                .apply();

        // Запоминаем инстанс абзаца с полем PAGE в подвале секции 1
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();
        List<SectPr> sectPrsAfterFirst = allSectionSectPrs(context);
        FooterReference footer1 = findFooterReference(
                sectPrsAfterFirst.get(0), HdrFtrRef.DEFAULT);
        assertNotNull(footer1, "Секция 1 должна иметь DEFAULT-ссылку на подвал");
        Part footerPart1 = resolveReference(mainDocumentPart, footer1.getId());
        P inheritedField = findPageFieldParagraph(footerPart1);
        assertNotNull(inheritedField,
                "В подвале секции 1 должно быть поле PAGE до добавления секции 2");

        // Секция 2: собственная нумерация FOOTER_RIGHT
        builder.section()
                .id("section-2")
                .sectionBreak(SectionBreak.NEXT_PAGE)
                .pageSettings(pageSettingsWithPageNumber(
                        pageNumber(1, PageNumberFormat.DECIMAL,
                                PageNumberPosition.FOOTER_RIGHT)))
                .apply();

        // Подвал секции 1: тот же инстанс абзаца, ровно одно поле, CENTER
        P field1 = findPageFieldParagraph(footerPart1);
        assertSame(inheritedField, field1,
                "Абзац с полем PAGE в подвале секции 1 не должен быть заменён");
        assertEquals(1, countPageFieldParagraphs(footerPart1),
                "В подвале секции 1 должно остаться ровно 1 поле PAGE");
        assertEquals(JcEnumeration.CENTER, getAlignment(field1),
                "Выравнивание унаследованного поля PAGE не должно измениться");

        // Секция 2: собственная часть с полем PAGE, RIGHT
        List<SectPr> sectPrs = allSectionSectPrs(context);
        FooterReference footer2 = findFooterReference(
                sectPrs.get(1), HdrFtrRef.DEFAULT);
        assertNotNull(footer2, "Секция 2 должна иметь собственный подвал");
        Part footerPart2 = resolveReference(mainDocumentPart, footer2.getId());
        assertNotEquals(footerPart1.getPartName(), footerPart2.getPartName(),
                "Секции должны использовать разные части подвала");
        assertEquals(1, countPageFieldParagraphs(footerPart2),
                "В подвале секции 2 должно быть ровно 1 поле PAGE");
        assertEquals(JcEnumeration.RIGHT,
                getAlignment(findPageFieldParagraph(footerPart2)),
                "Поле PAGE в подвале секции 2 должно иметь выравнивание RIGHT");
    }

    /**
     * Отключение нумерации в новой секции не удаляет унаследованное
     * поле {@code PAGE}: секция 2 не имеет собственных ссылок, поэтому
     * синхронизация не находит частей для удаления, и подвал секции 1
     * остаётся нетронутым.
     */
    @Test
    @DisplayName("Отключение нумерации в новой секции не удаляет унаследованное поле PAGE")
    void disabledPageNumberInNewSection_keepsInheritedField() {
        DocumentContext context = buildTwoSectionDocument(
                pageNumber(1, PageNumberFormat.DECIMAL,
                        PageNumberPosition.FOOTER_CENTER),
                pageNumberDisabled());
        MainDocumentPart mainDocumentPart = context.getMainDocumentPart();
        List<SectPr> sectPrs = allSectionSectPrs(context);

        assertEquals(2, sectPrs.size(), "Ожидается 2 секции");

        // Секция 2 не имеет собственных ссылок — наследует подвал секции 1
        assertNull(findFooterReference(sectPrs.get(1), HdrFtrRef.DEFAULT),
                "Секция 2 не должна иметь собственного подвала");
        assertEquals(0, countHeaderReferences(sectPrs.get(1)),
                "Секция 2 не должна иметь собственных колонтитулов");

        // Унаследованный подвал секции 1: поле PAGE не удалено
        FooterReference footer1 = findFooterReference(sectPrs.get(0), HdrFtrRef.DEFAULT);
        assertNotNull(footer1, "Секция 1 должна иметь DEFAULT-ссылку на подвал");
        Part footerPart1 = resolveReference(mainDocumentPart, footer1.getId());
        assertInstanceOf(FooterPart.class, footerPart1);
        assertEquals(1, countPageFieldParagraphs(footerPart1),
                "Унаследованное поле PAGE не должно быть удалено");
        assertEquals(JcEnumeration.CENTER,
                getAlignment(findPageFieldParagraph(footerPart1)),
                "Унаследованное поле PAGE должно сохранить выравнивание CENTER");
    }

    /**
     * Наследование сохраняется после save/reload: секция 2 по-прежнему
     * не имеет ссылок на подвал, а унаследованное поле {@code PAGE}
     * в подвале секции 1 сохраняется.
     */
    @Test
    @DisplayName("Наследование подвала и поле PAGE сохраняются после save/reload")
    void inheritedField_preservedAfterReload(@TempDir Path tempDir)
            throws Exception {

        DocumentContext context = buildTwoSectionDocument(
                pageNumber(1, PageNumberFormat.DECIMAL,
                        PageNumberPosition.FOOTER_CENTER),
                null);

        File file = tempDir.resolve("page-number-inheritance.docx").toFile();
        context.getWordPackage().save(file);

        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainDocumentPart = reloaded.getMainDocumentPart();
        List<SectPr> sectPrs = allSectionSectPrs(
                mainDocumentPart.getJaxbElement().getBody());

        assertEquals(2, sectPrs.size(), "После reload ожидается 2 секции");

        // Секция 2 по-прежнему не имеет ссылок — наследует подвал секции 1
        assertNull(findFooterReference(sectPrs.get(1), HdrFtrRef.DEFAULT),
                "Секция 2 не должна получить собственный подвал после reload");
        assertEquals(0, countHeaderReferences(sectPrs.get(1)),
                "Секция 2 не должна получить колонтитулы после reload");

        // Унаследованный подвал секции 1: ровно одно поле PAGE, CENTER
        FooterReference footer1 = findFooterReference(sectPrs.get(0), HdrFtrRef.DEFAULT);
        assertNotNull(footer1, "Секция 1: ссылка на подвал должна сохраниться");
        Part footerPart1 = resolveReference(mainDocumentPart, footer1.getId());
        assertInstanceOf(FooterPart.class, footerPart1);
        assertEquals(1, countPageFieldParagraphs(footerPart1),
                "После reload в унаследованном подвале должно быть ровно 1 поле PAGE");
        assertEquals(JcEnumeration.CENTER,
                getAlignment(findPageFieldParagraph(footerPart1)),
                "После reload унаследованное поле PAGE должно сохранить CENTER");
    }

    // ==================== Хелперы ====================

    /**
     * Строит документ с двумя секциями.
     *
     * @param section1PageNumber нумерация секции 1
     * @param section2PageNumber нумерация секции 2; {@code null} —
     *                           секция без нумерации (наследует подвал)
     */
    private DocumentContext buildTwoSectionDocument(
            PageNumberSettings section1PageNumber,
            PageNumberSettings section2PageNumber) {
        try {
            DocumentContext context = DocumentFactory.create();
            DocumentBuilder builder = new DocumentBuilder(context);

            builder.section()
                    .id("section-1")
                    .pageSettings(pageSettingsWithPageNumber(section1PageNumber))
                    .apply();

            builder.section()
                    .id("section-2")
                    .sectionBreak(SectionBreak.NEXT_PAGE)
                    .pageSettings(pageSettingsWithPageNumber(section2PageNumber))
                    .apply();

            return context;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to build document", e);
        }
    }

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

    private PageNumberSettings pageNumberDisabled() {
        return PageNumberBuilder.create()
                .enabled(false)
                .startFrom(1)
                .format(PageNumberFormat.DECIMAL)
                .position(PageNumberPosition.FOOTER_CENTER)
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
     * Проверяет, содержит ли абзац поле PAGE (по инструкции
     * {@code w:instrText} со значением {@code PAGE}).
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
