package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.File;
import java.math.BigInteger;
import java.nio.file.Path;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.WordprocessingML.DocumentSettingsPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.wml.Body;
import org.docx4j.wml.CTSettings;
import org.docx4j.wml.SectPr;
import org.docx4j.wml.STPageOrientation;
import org.docx4j.wml.STVerticalJc;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jUnitConverter;
import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.GutterSettings;
import ru.dev.docx4j_wrapper.settings.HeaderFooterSettings;
import ru.dev.docx4j_wrapper.settings.MarginSettings;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.enums.GutterPosition;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.VerticalAlignment;

/**
 * Round-trip тест: полный цикл «создать → сохранить → загрузить»
 * для настроек PageLayout.
 *
 * <p>Проверяется, что DOCX-файл после сохранения действительно содержит
 * все настройки страницы (размер, ориентация, поля, gutter, колонтитулы,
 * выравнивание, флаги) в {@code SectPr} и {@code CTSettings},
 * а не только корректную внутреннюю структуру docx4j.</p>
 *
 * <p>{@code gutterPos} намеренно не проверяется: его применение
 * ещё не реализовано.</p>
 */
@DisplayName("Round-trip: настройки PageLayout")
class PageLayoutRoundTripTest {

    @Test
    @DisplayName("Настройки PageLayout сохраняются после save/reload")
    void shouldPreservePageLayoutSettingsAfterReload(@TempDir Path tempDir)
            throws Exception {

        // 1. Создаём документ через публичный API
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.section()
                .id("section-1")
                .pageSettings(pageSettings())
                .apply();

        // 2. Сохраняем DOCX во временный файл
        File file = tempDir.resolve("page-layout.docx").toFile();
        context.getWordPackage().save(file);

        // 3. Загружаем DOCX заново
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        MainDocumentPart mainPart = reloaded.getMainDocumentPart();

        // 4. Проверяем SectPr
        Body body = mainPart.getJaxbElement().getBody();
        SectPr sectPr = body.getSectPr();
        assertNotNull(sectPr, "SectPr should be present");

        // 4.1. Размер страницы и ориентация
        assertNotNull(sectPr.getPgSz(), "PgSz should be present");
        assertEquals(
                BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(21.0)),
                sectPr.getPgSz().getW(),
                "page width should be 21cm (A4)");
        assertEquals(
                BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(29.7)),
                sectPr.getPgSz().getH(),
                "page height should be 29.7cm (A4)");
        assertEquals(
                STPageOrientation.PORTRAIT,
                sectPr.getPgSz().getOrient(),
                "orientation should be PORTRAIT");

        // 4.2. Поля, gutter и колонтитульные поля
        assertNotNull(sectPr.getPgMar(), "PgMar should be present");
        assertEquals(
                BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                sectPr.getPgMar().getTop(),
                "top margin should be 2.0cm");
        assertEquals(
                BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                sectPr.getPgMar().getBottom(),
                "bottom margin should be 2.0cm");
        assertEquals(
                BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(3.0)),
                sectPr.getPgMar().getLeft(),
                "left margin should be 3.0cm");
        assertEquals(
                BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.5)),
                sectPr.getPgMar().getRight(),
                "right margin should be 1.5cm");
        assertEquals(
                BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(0.5)),
                sectPr.getPgMar().getGutter(),
                "gutter should be 0.5cm");
        assertEquals(
                BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.0)),
                sectPr.getPgMar().getHeader(),
                "header margin should be 1.0cm");
        assertEquals(
                BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.0)),
                sectPr.getPgMar().getFooter(),
                "footer margin should be 1.0cm");

        // 4.3. Вертикальное выравнивание
        assertNotNull(sectPr.getVAlign(), "vAlign should be present");
        assertEquals(
                STVerticalJc.TOP,
                sectPr.getVAlign().getVal(),
                "vertical alignment should be TOP");

        // 4.4. Разный первый колонтитул (differentFirstPage)
        assertNotNull(
                sectPr.getTitlePg(),
                "titlePg should be present (differentFirstPage = true)");

        // 5. Проверяем CTSettings (document-level)
        DocumentSettingsPart settingsPart =
                mainPart.getDocumentSettingsPart(false);
        assertNotNull(
                settingsPart,
                "DocumentSettingsPart should be present");
        CTSettings settings = (CTSettings) settingsPart.getJaxbElement();

        // 5.1. Разные чётные/нечётные колонтитулы
        assertNotNull(
                settings.getEvenAndOddHeaders(),
                "evenAndOddHeaders should be present (differentOddAndEvenPages = true)");

        // 5.2. Зеркальные поля
        assertNotNull(
                settings.getMirrorMargins(),
                "mirrorMargins should be present (mirrorMargins = true)");
    }

    /**
     * Создаёт PageSettings со всеми проверяемыми настройками:
     * размер, ориентация, поля, gutter, колонтитулы, выравнивание,
     * флаги differentFirstPage / differentOddAndEvenPages / mirrorMargins.
     */
    private PageSettings pageSettings() {
        return new PageSettings(
                PageFormat.A4,
                Orientation.PORTRAIT,
                new PageSizeSettings(PageFormat.A4, 21.0, 29.7),
                new MarginSettings(2.0, 2.0, 3.0, 1.5, true),
                new GutterSettings(0.5, GutterPosition.LEFT),
                new HeaderFooterSettings(1.0, 1.0, true, true),
                null, // border
                VerticalAlignment.TOP
        );
    }
}
