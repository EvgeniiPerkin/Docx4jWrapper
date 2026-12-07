package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import org.docx4j.XmlUtils;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.relationships.Relationship;
import org.docx4j.wml.Body;
import org.docx4j.wml.CTSettings;
import org.docx4j.wml.CTRel;
import org.docx4j.wml.FooterReference;
import org.docx4j.wml.Ftr;
import org.docx4j.wml.Hdr;
import org.docx4j.wml.HdrFtrRef;
import org.docx4j.wml.HeaderReference;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.R;
import org.docx4j.wml.SectPr;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.FooterBuilder;
import ru.dev.docx4j_wrapper.builder.HeaderBuilder;
import ru.dev.docx4j_wrapper.builder.HeaderFooterBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.TableBuilder;
import ru.dev.docx4j_wrapper.builder.TableCellBuilder;
import ru.dev.docx4j_wrapper.builder.TableRowBuilder;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.settings.enums.SectionBreak;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.MarginSettings;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;

/**
 * Round-trip тесты: полный цикл «создать → сохранить → загрузить» для
 * таблиц в колонтитулах и подвалах.
 *
 * <p>Проверяется, что DOCX-файл после сохранения действительно содержит
 * таблицы в {@code HeaderPart}/{@code FooterPart}, а не только корректную
 * внутреннюю структуру docx4j.</p>
 */
@DisplayName("Round-trip: таблицы в колонтитулах")
class HeaderFooterRoundTripTest {

    @Test
    @DisplayName("Таблицы в Header и Footer сохраняются после save/reload")
    void shouldPreserveHeaderAndFooterTablesAfterReload(@TempDir Path tempDir)
            throws Exception {

        // 1. Создаём документ через публичный API
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        // 2. Добавляем таблицы в Header и Footer
        builder.section()
                .id("section-1")
                .pageSettings(pageSettings())
                .headerFooter(new HeaderFooterBuilder()
                        .defaultHeader(new HeaderBuilder()
                                .add(headerTable())
                                .build())
                        .defaultFooter(new FooterBuilder()
                                .add(footerTable())
                                .build())
                        .build())
                .apply();

        // 3. Сохраняем DOCX
        File file = tempDir.resolve("header-footer-tables.docx").toFile();
        context.getWordPackage().save(file);

        // Копия в target/test-docs для визуального просмотра
        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Files.copy(
                file.toPath(),
                targetDir.resolve("header-footer-tables.docx"),
                StandardCopyOption.REPLACE_EXISTING);

        // 4. Загружаем DOCX заново
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();

        // 5. Проверяем ссылки из секции
        SectPr sectPr = mainPart.getJaxbElement().getBody().getSectPr();
        HeaderReference headerRef =
                findReference(sectPr, HdrFtrRef.DEFAULT, HeaderReference.class);
        FooterReference footerRef =
                findReference(sectPr, HdrFtrRef.DEFAULT, FooterReference.class);
        assertNotNull(headerRef, "SectPr should contain a DEFAULT HeaderReference");
        assertNotNull(footerRef, "SectPr should contain a DEFAULT FooterReference");

        // Разрешаем ссылки в части пакета
        Part headerPart = resolveReference(mainPart, headerRef.getId());
        Part footerPart = resolveReference(mainPart, footerRef.getId());
        assertInstanceOf(HeaderPart.class, headerPart,
                "HeaderReference should resolve to HeaderPart");
        assertInstanceOf(FooterPart.class, footerPart,
                "FooterReference should resolve to FooterPart");

        // Проверяем содержимое HeaderPart: таблица с ожидаемым текстом
        Hdr hdr = ((HeaderPart) headerPart).getJaxbElement();
        Tbl headerTbl = findTable(hdr.getContent());
        assertNotNull(headerTbl, "HeaderPart should contain a table");
        assertEquals(List.of("Header A", "Header B"), extractCellTexts(headerTbl),
                "Header table should preserve cell texts");

        // Проверяем содержимое FooterPart: таблица с ожидаемым текстом
        Ftr ftr = ((FooterPart) footerPart).getJaxbElement();
        Tbl footerTbl = findTable(ftr.getContent());
        assertNotNull(footerTbl, "FooterPart should contain a table");
        assertEquals(List.of("Footer A", "Footer B"), extractCellTexts(footerTbl),
                "Footer table should preserve cell texts");
    }

    @Test
    @DisplayName("FIRST и EVEN Header/Footer сохраняются после save/reload")
    void shouldPreserveFirstAndEvenHeadersAndFootersAfterReload(@TempDir Path tempDir)
            throws Exception {

        // 1. Создаём документ через публичный API
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        // 2. Добавляем все четыре специальных варианта колонтитулов
        builder.section()
                .id("section-1")
                .pageSettings(pageSettings())
                .headerFooter(new HeaderFooterBuilder()
                        .firstPageHeader(new HeaderBuilder()
                                .add(paragraph("First Header"))
                                .build())
                        .firstPageFooter(new FooterBuilder()
                                .add(paragraph("First Footer"))
                                .build())
                        .evenHeader(new HeaderBuilder()
                                .add(paragraph("Even Header"))
                                .build())
                        .evenFooter(new FooterBuilder()
                                .add(paragraph("Even Footer"))
                                .build())
                        .build())
                .apply();

        // 3. Сохраняем DOCX
        File file = tempDir.resolve("first-even-header-footer.docx").toFile();
        context.getWordPackage().save(file);

        // Копия в target/test-docs для визуального просмотра
        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Files.copy(
                file.toPath(),
                targetDir.resolve("first-even-header-footer.docx"),
                StandardCopyOption.REPLACE_EXISTING);

        // 4. Загружаем DOCX заново
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();
        SectPr sectPr = mainPart.getJaxbElement().getBody().getSectPr();

        // 5. Проверяем FIRST Header
        assertSpecialReferencePreserved(
                mainPart, sectPr, HdrFtrRef.FIRST, HeaderReference.class,
                "First Header");
        // 6. Проверяем FIRST Footer
        assertSpecialReferencePreserved(
                mainPart, sectPr, HdrFtrRef.FIRST, FooterReference.class,
                "First Footer");
        // 7. Проверяем EVEN Header
        assertSpecialReferencePreserved(
                mainPart, sectPr, HdrFtrRef.EVEN, HeaderReference.class,
                "Even Header");
        // 8. Проверяем EVEN Footer
        assertSpecialReferencePreserved(
                mainPart, sectPr, HdrFtrRef.EVEN, FooterReference.class,
                "Even Footer");

        // 9. Проверяем titlePg (FIRST-варианты заданы)
        assertNotNull(sectPr.getTitlePg(),
                "titlePg should be preserved after save/reload");
    }

    @Test
    @DisplayName("titlePg сохраняется после save/reload при FIRST-вариантах")
    void shouldPreserveTitlePgAfterReload(@TempDir Path tempDir)
            throws Exception {

        // 1. Создаём документ с FIRST-колонтитулами
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.section()
                .id("section-1")
                .pageSettings(pageSettings())
                .headerFooter(new HeaderFooterBuilder()
                        .firstPageHeader(new HeaderBuilder()
                                .add(paragraph("First Page Header"))
                                .build())
                        .firstPageFooter(new FooterBuilder()
                                .add(paragraph("First Page Footer"))
                                .build())
                        .defaultHeader(new HeaderBuilder()
                                .add(paragraph("Default Header"))
                                .build())
                        .build())
                .apply();

        // 2. Сохраняем DOCX
        File file = tempDir.resolve("title-pg.docx").toFile();
        context.getWordPackage().save(file);

        // Копия в target/test-docs для визуального просмотра
        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Files.copy(
                file.toPath(),
                targetDir.resolve("title-pg.docx"),
                StandardCopyOption.REPLACE_EXISTING);

        // 3. Загружаем DOCX заново
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();
        SectPr sectPr = mainPart.getJaxbElement().getBody().getSectPr();

        // 4. Проверяем titlePg
        assertNotNull(sectPr.getTitlePg(),
                "titlePg should be present in reloaded document");

        // 5. Проверяем, что FIRST-ссылки тоже на месте
        assertSpecialReferencePreserved(
                mainPart, sectPr, HdrFtrRef.FIRST, HeaderReference.class,
                "First Page Header");
        assertSpecialReferencePreserved(
                mainPart, sectPr, HdrFtrRef.FIRST, FooterReference.class,
                "First Page Footer");
    }

    @Test
    @DisplayName("titlePg отсутствует, если FIRST-варианты не заданы")
    void shouldNotHaveTitlePgWhenNoFirstVariants(@TempDir Path tempDir)
            throws Exception {

        // 1. Создаём документ без FIRST-колонтитулов
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.section()
                .id("section-1")
                .pageSettings(pageSettings())
                .headerFooter(new HeaderFooterBuilder()
                        .defaultHeader(new HeaderBuilder()
                                .add(paragraph("Default Header"))
                                .build())
                        .defaultFooter(new FooterBuilder()
                                .add(paragraph("Default Footer"))
                                .build())
                        .build())
                .apply();

        // 2. Сохраняем DOCX
        File file = tempDir.resolve("no-title-pg.docx").toFile();
        context.getWordPackage().save(file);

        // 3. Загружаем DOCX заново
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();
        SectPr sectPr = mainPart.getJaxbElement().getBody().getSectPr();

        // 4. Проверяем, что titlePg отсутствует
        assertNull(sectPr.getTitlePg(),
                "titlePg should not be present when no FIRST variants are set");
    }

    @Test
    @DisplayName("evenAndOddHeaders сохраняется после save/reload при EVEN-вариантах")
    void shouldPreserveEvenAndOddHeadersAfterReload(@TempDir Path tempDir)
            throws Exception {

        // 1. Создаём документ с EVEN-колонтитулами
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.section()
                .id("section-1")
                .pageSettings(pageSettings())
                .headerFooter(new HeaderFooterBuilder()
                        .evenHeader(new HeaderBuilder()
                                .add(paragraph("Even Header"))
                                .build())
                        .evenFooter(new FooterBuilder()
                                .add(paragraph("Even Footer"))
                                .build())
                        .defaultHeader(new HeaderBuilder()
                                .add(paragraph("Default Header"))
                                .build())
                        .build())
                .apply();

        // 2. Сохраняем DOCX
        File file = tempDir.resolve("even-odd-headers.docx").toFile();
        context.getWordPackage().save(file);

        // Копия в target/test-docs для визуального просмотра
        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Files.copy(
                file.toPath(),
                targetDir.resolve("even-odd-headers.docx"),
                StandardCopyOption.REPLACE_EXISTING);

        // 3. Загружаем DOCX заново
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();

        // 4. Проверяем evenAndOddHeaders
        var settingsPart = mainPart.getDocumentSettingsPart();
        assertNotNull(settingsPart, "SettingsPart should exist");
        CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
        assertNotNull(settings.getEvenAndOddHeaders(),
                "evenAndOddHeaders should be preserved after save/reload");

        // 5. Проверяем, что EVEN-ссылки тоже на месте
        SectPr sectPr = mainPart.getJaxbElement().getBody().getSectPr();
        assertSpecialReferencePreserved(
                mainPart, sectPr, HdrFtrRef.EVEN, HeaderReference.class,
                "Even Header");
        assertSpecialReferencePreserved(
                mainPart, sectPr, HdrFtrRef.EVEN, FooterReference.class,
                "Even Footer");
    }

    @Test
    @DisplayName("evenAndOddHeaders отсутствует, если EVEN-варианты не заданы")
    void shouldNotHaveEvenAndOddHeadersWhenNoEvenVariants(@TempDir Path tempDir)
            throws Exception {

        // 1. Создаём документ без EVEN-колонтитулов
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.section()
                .id("section-1")
                .pageSettings(pageSettings())
                .headerFooter(new HeaderFooterBuilder()
                        .defaultHeader(new HeaderBuilder()
                                .add(paragraph("Default Header"))
                                .build())
                        .defaultFooter(new FooterBuilder()
                                .add(paragraph("Default Footer"))
                                .build())
                        .build())
                .apply();

        // 2. Сохраняем DOCX
        File file = tempDir.resolve("no-even-odd-headers.docx").toFile();
        context.getWordPackage().save(file);

        // 3. Загружаем DOCX заново
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();

        // 4. Проверяем, что evenAndOddHeaders отсутствует
        var settingsPart = mainPart.getDocumentSettingsPart();
        if (settingsPart != null) {
            CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
            assertNull(settings.getEvenAndOddHeaders(),
                    "evenAndOddHeaders should not be present when no EVEN variants are set");
        }
    }

    @Test
    @DisplayName("Независимые колонтитулы нескольких секций сохраняются после save/reload")
    void shouldPreserveIndependentHeadersAndFootersForMultipleSectionsAfterReload(
            @TempDir Path tempDir) throws Exception {

        // 1. Создаём документ с двумя секциями
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        // Секция 1: таблица в Header и Footer
        builder.section()
                .id("section-1")
                .sectionBreak(SectionBreak.NEXT_PAGE)
                .pageSettings(pageSettings())
                .headerFooter(new HeaderFooterBuilder()
                        .defaultHeader(new HeaderBuilder()
                                .add(section1HeaderTable())
                                .build())
                        .defaultFooter(new FooterBuilder()
                                .add(section1FooterTable())
                                .build())
                        .build())
                .apply();

        // Секция 2: другие таблицы в Header и Footer
        builder.section()
                .id("section-2")
                .sectionBreak(SectionBreak.NEXT_PAGE)
                .pageSettings(pageSettings())
                .headerFooter(new HeaderFooterBuilder()
                        .defaultHeader(new HeaderBuilder()
                                .add(section2HeaderTable())
                                .build())
                        .defaultFooter(new FooterBuilder()
                                .add(section2FooterTable())
                                .build())
                        .build())
                .apply();

        // 2. Сохраняем DOCX
        File file = tempDir.resolve("multi-section-headers.docx").toFile();
        context.getWordPackage().save(file);

        // Копия в target/test-docs для визуального просмотра
        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Files.copy(
                file.toPath(),
                targetDir.resolve("multi-section-headers.docx"),
                StandardCopyOption.REPLACE_EXISTING);

        // 3. Загружаем DOCX заново
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();
        Body body = mainPart.getJaxbElement().getBody();

        // 4. Находим SectPr обеих секций
        //    Секция 1: SectPr в PPr абзаца-разрыва
        //    Секция 2: body.getSectPr()
        SectPr section1SectPr = findSectionBreakSectPr(body);
        assertNotNull(section1SectPr,
                "Section 1 SectPr should be found in section-break paragraph");

        SectPr section2SectPr = body.getSectPr();
        assertNotNull(section2SectPr,
                "Section 2 SectPr should be in body.getSectPr()");

        // 5. Проверяем, что ссылки ведут к разным частям
        HeaderReference sec1HeaderRef = findReference(
                section1SectPr, HdrFtrRef.DEFAULT, HeaderReference.class);
        HeaderReference sec2HeaderRef = findReference(
                section2SectPr, HdrFtrRef.DEFAULT, HeaderReference.class);
        assertNotNull(sec1HeaderRef, "Section 1 should have DEFAULT HeaderReference");
        assertNotNull(sec2HeaderRef, "Section 2 should have DEFAULT HeaderReference");

        Part sec1HeaderPart = resolveReference(mainPart, sec1HeaderRef.getId());
        Part sec2HeaderPart = resolveReference(mainPart, sec2HeaderRef.getId());

        assertNotEquals(
                sec1HeaderPart.getPartName(),
                sec2HeaderPart.getPartName(),
                "Sections should reference different HeaderParts");

        FooterReference sec1FooterRef = findReference(
                section1SectPr, HdrFtrRef.DEFAULT, FooterReference.class);
        FooterReference sec2FooterRef = findReference(
                section2SectPr, HdrFtrRef.DEFAULT, FooterReference.class);
        assertNotNull(sec1FooterRef, "Section 1 should have DEFAULT FooterReference");
        assertNotNull(sec2FooterRef, "Section 2 should have DEFAULT FooterReference");

        Part sec1FooterPart = resolveReference(mainPart, sec1FooterRef.getId());
        Part sec2FooterPart = resolveReference(mainPart, sec2FooterRef.getId());

        assertNotEquals(
                sec1FooterPart.getPartName(),
                sec2FooterPart.getPartName(),
                "Sections should reference different FooterParts");

        // 6. Проверяем текст таблиц каждой секции
        //    Секция 1 Header
        Hdr sec1Hdr = ((HeaderPart) sec1HeaderPart).getJaxbElement();
        Tbl sec1HeaderTbl = findTable(sec1Hdr.getContent());
        assertNotNull(sec1HeaderTbl, "Section 1 Header should contain a table");
        assertEquals(
                List.of("S1H-A", "S1H-B"),
                extractCellTexts(sec1HeaderTbl),
                "Section 1 Header table text should be preserved");

        //    Секция 2 Header
        Hdr sec2Hdr = ((HeaderPart) sec2HeaderPart).getJaxbElement();
        Tbl sec2HeaderTbl = findTable(sec2Hdr.getContent());
        assertNotNull(sec2HeaderTbl, "Section 2 Header should contain a table");
        assertEquals(
                List.of("S2H-A", "S2H-B"),
                extractCellTexts(sec2HeaderTbl),
                "Section 2 Header table text should be preserved");

        //    Секция 1 Footer
        Ftr sec1Ftr = ((FooterPart) sec1FooterPart).getJaxbElement();
        Tbl sec1FooterTbl = findTable(sec1Ftr.getContent());
        assertNotNull(sec1FooterTbl, "Section 1 Footer should contain a table");
        assertEquals(
                List.of("S1F-A", "S1F-B"),
                extractCellTexts(sec1FooterTbl),
                "Section 1 Footer table text should be preserved");

        //    Секция 2 Footer
        Ftr sec2Ftr = ((FooterPart) sec2FooterPart).getJaxbElement();
        Tbl sec2FooterTbl = findTable(sec2Ftr.getContent());
        assertNotNull(sec2FooterTbl, "Section 2 Footer should contain a table");
        assertEquals(
                List.of("S2F-A", "S2F-B"),
                extractCellTexts(sec2FooterTbl),
                "Section 2 Footer table text should be preserved");
    }

    @Test
    @DisplayName("Вторая секция без headerFooter наследует колонтитулы первой секции")
    void shouldInheritHeadersAndFootersFromPreviousSectionWhenNotSet(
            @TempDir Path tempDir) throws Exception {

        // 1. Создаём документ: секция 1 с DEFAULT header/footer,
        //    секция 2 без headerFooter()
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.section()
                .id("section-1")
                .sectionBreak(SectionBreak.NEXT_PAGE)
                .pageSettings(pageSettings())
                .headerFooter(new HeaderFooterBuilder()
                        .defaultHeader(new HeaderBuilder()
                                .add(paragraph("Section 1 Header"))
                                .build())
                        .defaultFooter(new FooterBuilder()
                                .add(paragraph("Section 1 Footer"))
                                .build())
                        .build())
                .apply();

        // Секция 2: без headerFooter()
        builder.section()
                .id("section-2")
                .sectionBreak(SectionBreak.NEXT_PAGE)
                .pageSettings(pageSettings())
                .apply();

        // 2. Сохраняем и перезагружаем
        File file = tempDir.resolve("inherit-headers.docx").toFile();
        context.getWordPackage().save(file);

        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Files.copy(
                file.toPath(),
                targetDir.resolve("inherit-headers.docx"),
                StandardCopyOption.REPLACE_EXISTING);

        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();
        Body body = mainPart.getJaxbElement().getBody();

        // 3. Находим SectPr обеих секций
        SectPr section1SectPr = findSectionBreakSectPr(body);
        assertNotNull(section1SectPr,
                "Section 1 SectPr should be found");
        SectPr section2SectPr = body.getSectPr();
        assertNotNull(section2SectPr,
                "Section 2 SectPr should be in body.getSectPr()");

        // 4. Секция 1 имеет DEFAULT ссылки
        HeaderReference sec1HeaderRef = findReference(
                section1SectPr, HdrFtrRef.DEFAULT, HeaderReference.class);
        assertNotNull(sec1HeaderRef,
                "Section 1 should have DEFAULT HeaderReference");
        FooterReference sec1FooterRef = findReference(
                section1SectPr, HdrFtrRef.DEFAULT, FooterReference.class);
        assertNotNull(sec1FooterRef,
                "Section 1 should have DEFAULT FooterReference");

        // 5. Секция 2 НЕ имеет DEFAULT ссылок — наследует от секции 1
        HeaderReference sec2HeaderRef = findReference(
                section2SectPr, HdrFtrRef.DEFAULT, HeaderReference.class);
        assertNull(sec2HeaderRef,
                "Section 2 should NOT have its own DEFAULT HeaderReference "
                        + "(inherits from section 1)");
        FooterReference sec2FooterRef = findReference(
                section2SectPr, HdrFtrRef.DEFAULT, FooterReference.class);
        assertNull(sec2FooterRef,
                "Section 2 should NOT have its own DEFAULT FooterReference "
                        + "(inherits from section 1)");
    }

    @Test
    @DisplayName("Частичное наследование: собственный header, наследуемый footer")
    void shouldInheritOnlyMissingFooterWhenHeaderIsSet(
            @TempDir Path tempDir) throws Exception {

        // 1. Секция 1: DEFAULT header + DEFAULT footer
        //    Секция 2: только DEFAULT header (footer не задан)
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.section()
                .id("section-1")
                .sectionBreak(SectionBreak.NEXT_PAGE)
                .pageSettings(pageSettings())
                .headerFooter(new HeaderFooterBuilder()
                        .defaultHeader(new HeaderBuilder()
                                .add(paragraph("Sec1 Header"))
                                .build())
                        .defaultFooter(new FooterBuilder()
                                .add(paragraph("Sec1 Footer"))
                                .build())
                        .build())
                .apply();

        builder.section()
                .id("section-2")
                .sectionBreak(SectionBreak.NEXT_PAGE)
                .pageSettings(pageSettings())
                .headerFooter(new HeaderFooterBuilder()
                        .defaultHeader(new HeaderBuilder()
                                .add(paragraph("Sec2 Header"))
                                .build())
                        .build())
                .apply();

        // 2. Сохраняем и перезагружаем
        File file = tempDir.resolve("partial-inherit.docx").toFile();
        context.getWordPackage().save(file);

        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Files.copy(
                file.toPath(),
                targetDir.resolve("partial-inherit.docx"),
                StandardCopyOption.REPLACE_EXISTING);

        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();
        Body body = mainPart.getJaxbElement().getBody();

        // 3. Находим SectPr обеих секций
        SectPr section1SectPr = findSectionBreakSectPr(body);
        assertNotNull(section1SectPr, "Section 1 SectPr should be found");
        SectPr section2SectPr = body.getSectPr();
        assertNotNull(section2SectPr, "Section 2 SectPr should be in body");

        // 4. Секция 2: собственный DEFAULT header
        HeaderReference sec2HeaderRef = findReference(
                section2SectPr, HdrFtrRef.DEFAULT, HeaderReference.class);
        assertNotNull(sec2HeaderRef,
                "Section 2 should have its own DEFAULT HeaderReference");

        // Проверяем, что header ведёт на собственную часть с правильным текстом
        Part sec2HeaderPart = resolveReference(mainPart, sec2HeaderRef.getId());
        assertInstanceOf(HeaderPart.class, sec2HeaderPart);
        Hdr sec2Hdr = ((HeaderPart) sec2HeaderPart).getJaxbElement();
        assertEquals("Sec2 Header", extractPartText(sec2Hdr.getContent()),
                "Section 2 header should contain its own text");

        // 5. Секция 2: footer НЕ задан — наследуется от секции 1
        //    В OOXML наследование реализуется отсутствием ссылки:
        //    если в SectPr нет footerReference типа DEFAULT,
        //    Word использует footer предыдущей секции.
        FooterReference sec2FooterRef = findReference(
                section2SectPr, HdrFtrRef.DEFAULT, FooterReference.class);
        assertNull(sec2FooterRef,
                "Section 2 should NOT have its own DEFAULT FooterReference "
                        + "(inherits from section 1 via absence of reference)");

        // 6. Секция 1: footer сохранён
        FooterReference sec1FooterRef = findReference(
                section1SectPr, HdrFtrRef.DEFAULT, FooterReference.class);
        assertNotNull(sec1FooterRef,
                "Section 1 should have DEFAULT FooterReference");
        Part sec1FooterPart = resolveReference(mainPart, sec1FooterRef.getId());
        assertInstanceOf(FooterPart.class, sec1FooterPart);
        Ftr sec1Ftr = ((FooterPart) sec1FooterPart).getJaxbElement();
        assertEquals("Sec1 Footer", extractPartText(sec1Ftr.getContent()),
                "Section 1 footer should be preserved");
    }

    // ---------------------------------------------------------------------
    // Helpers: построение содержимого
    // ---------------------------------------------------------------------

    private TableContent section1HeaderTable() {
        return new TableBuilder()
                .borders(true)
                .add(new TableRowBuilder()
                        .add(new TableCellBuilder()
                                .add(paragraph("S1H-A")).build())
                        .add(new TableCellBuilder()
                                .add(paragraph("S1H-B")).build())
                        .build())
                .build();
    }

    private TableContent section1FooterTable() {
        return new TableBuilder()
                .borders(true)
                .add(new TableRowBuilder()
                        .add(new TableCellBuilder()
                                .add(paragraph("S1F-A")).build())
                        .add(new TableCellBuilder()
                                .add(paragraph("S1F-B")).build())
                        .build())
                .build();
    }

    private TableContent section2HeaderTable() {
        return new TableBuilder()
                .borders(true)
                .add(new TableRowBuilder()
                        .add(new TableCellBuilder()
                                .add(paragraph("S2H-A")).build())
                        .add(new TableCellBuilder()
                                .add(paragraph("S2H-B")).build())
                        .build())
                .build();
    }

    private TableContent section2FooterTable() {
        return new TableBuilder()
                .borders(true)
                .add(new TableRowBuilder()
                        .add(new TableCellBuilder()
                                .add(paragraph("S2F-A")).build())
                        .add(new TableCellBuilder()
                                .add(paragraph("S2F-B")).build())
                        .build())
                .build();
    }

    private TableContent headerTable() {
        return new TableBuilder()
                .borders(true)
                .add(new TableRowBuilder()
                        .add(new TableCellBuilder()
                                .add(paragraph("Header A"))
                                .build())
                        .add(new TableCellBuilder()
                                .add(paragraph("Header B"))
                                .build())
                        .build())
                .build();
    }

    private TableContent footerTable() {
        return new TableBuilder()
                .borders(true)
                .add(new TableRowBuilder()
                        .add(new TableCellBuilder()
                                .add(paragraph("Footer A"))
                                .build())
                        .add(new TableCellBuilder()
                                .add(paragraph("Footer B"))
                                .build())
                        .build())
                .build();
    }

    private ParagraphContent paragraph(String text) {
        return new ParagraphBuilder().text(text).build();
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
                null  // verticalAlignment
        );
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

    /**
     * Проверяет, что ссылка заданного типа и класса существует в {@code SectPr},
     * разрешается в часть пакета и содержит ожидаемый текст.
     */
    private <T extends CTRel> void assertSpecialReferencePreserved(
            MainDocumentPart mainPart,
            SectPr sectPr,
            HdrFtrRef type,
            Class<T> refClass,
            String expectedText) {

        T ref = findReference(sectPr, type, refClass);
        assertNotNull(ref, "SectPr should contain a " + type + " "
                + refClass.getSimpleName());

        Part part = resolveReference(mainPart, ref.getId());
        if (ref instanceof HeaderReference) {
            assertInstanceOf(HeaderPart.class, part,
                    type + " HeaderReference should resolve to HeaderPart");
            Hdr hdr = ((HeaderPart) part).getJaxbElement();
            assertEquals(expectedText, extractPartText(hdr.getContent()),
                    type + " HeaderPart should preserve text");
        } else {
            assertInstanceOf(FooterPart.class, part,
                    type + " FooterReference should resolve to FooterPart");
            Ftr ftr = ((FooterPart) part).getJaxbElement();
            assertEquals(expectedText, extractPartText(ftr.getContent()),
                    type + " FooterPart should preserve text");
        }
    }

    /**
     * Извлекает весь текст абзацев из содержимого части колонтитула.
     */
    private String extractPartText(List<Object> content) {
        StringBuilder sb = new StringBuilder();
        for (Object element : content) {
            Object unwrapped = XmlUtils.unwrap(element);
            if (unwrapped instanceof P paragraph) {
                for (Object pChild : paragraph.getContent()) {
                    Object r = XmlUtils.unwrap(pChild);
                    if (r instanceof R run) {
                        for (Object rChild : run.getContent()) {
                            Text t = extractText(rChild);
                            if (t != null) {
                                sb.append(t.getValue());
                            }
                        }
                    }
                }
            }
        }
        return sb.toString();
    }

    /**
     * Находит SectPr секции-разрыва в содержимом body.
     * Возвращает первый найденный SectPr из PPr абзаца.
     */
    private SectPr findSectionBreakSectPr(Body body) {
        for (Object element : body.getContent()) {
            Object unwrapped = XmlUtils.unwrap(element);
            if (unwrapped instanceof P p) {
                PPr pPr = p.getPPr();
                if (pPr != null && pPr.getSectPr() != null) {
                    return pPr.getSectPr();
                }
            }
        }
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

    private Tbl findTable(List<Object> content) {
        for (Object element : content) {
            Object unwrapped = XmlUtils.unwrap(element);
            if (unwrapped instanceof Tbl tbl) {
                return tbl;
            }
        }
        return null;
    }

    /**
     * Извлекает текст всех ячеек таблицы в порядке обхода
     * (строки сверху вниз, ячейки слева направо).
     */
    private List<String> extractCellTexts(Tbl table) {
        List<String> texts = new ArrayList<>();
        for (Object rowElement : table.getContent()) {
            Object row = XmlUtils.unwrap(rowElement);
            if (!(row instanceof org.docx4j.wml.Tr tr)) {
                continue;
            }
            for (Object cellElement : tr.getContent()) {
                Object cell = XmlUtils.unwrap(cellElement);
                if (cell instanceof Tc tc) {
                    texts.add(extractCellText(tc));
                }
            }
        }
        return texts;
    }

    /**
     * Извлекает весь текст из ячейки: обход абзацев, runs и Text-элементов.
     * Обрабатывает JAXBElement-обёртки (после save/reload).
     */
    private String extractCellText(Tc cell) {
        StringBuilder sb = new StringBuilder();
        for (Object child : cell.getContent()) {
            Object p = XmlUtils.unwrap(child);
            if (p instanceof P paragraph) {
                for (Object pChild : paragraph.getContent()) {
                    Object r = XmlUtils.unwrap(pChild);
                    if (r instanceof R run) {
                        for (Object rChild : run.getContent()) {
                            Text t = extractText(rChild);
                            if (t != null) {
                                sb.append(t.getValue());
                            }
                        }
                    }
                }
            }
        }
        return sb.toString();
    }

    private Text extractText(Object element) {
        Object unwrapped = XmlUtils.unwrap(element);
        if (unwrapped instanceof Text text) {
            return text;
        }
        return null;
    }
}
