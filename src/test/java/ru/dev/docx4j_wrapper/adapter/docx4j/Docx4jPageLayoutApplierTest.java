package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigInteger;

import org.docx4j.openpackaging.exceptions.InvalidFormatException;
import org.docx4j.openpackaging.parts.WordprocessingML.DocumentSettingsPart;
import org.docx4j.jaxb.Context;
import org.docx4j.wml.Body;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.CTSettings;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.SectPr;
import org.docx4j.wml.SectPr.PgMar;
import org.docx4j.wml.STVerticalJc;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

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

@DisplayName("Docx4jPageLayoutApplier")
class Docx4jPageLayoutApplierTest {

    private Docx4jPageLayoutApplier applier;

    @BeforeEach
    void setUp() {
        applier = new Docx4jPageLayoutApplier();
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
     * Создаёт PageSettings с заданными gutter и headerFooter
     * (null = настройка не задана).
     */
    private PageSettings pageSettings(
            GutterSettings gutter,
            HeaderFooterSettings headerFooter) {

        return pageSettings(gutter, headerFooter, null);
    }

    /**
     * Создаёт PageSettings с заданными gutter, headerFooter
     * и verticalAlignment (null = настройка не задана).
     */
    private PageSettings pageSettings(
            GutterSettings gutter,
            HeaderFooterSettings headerFooter,
            VerticalAlignment verticalAlignment) {

        return new PageSettings(
                PageFormat.A4,
                Orientation.PORTRAIT,
                new PageSizeSettings(PageFormat.A4, 21.0, 29.7),
                new MarginSettings(2.0, 2.0, 3.0, 1.5, false),
                gutter,
                headerFooter,
                null, // border
                verticalAlignment
        );
    }

    /**
     * Создаёт PageSettings с заданным mirrorMargins
     * (остальные настройки — стандартные).
     */
    private PageSettings pageSettingsWithMirrorMargins(boolean mirrorMargins) {
        return new PageSettings(
                PageFormat.A4,
                Orientation.PORTRAIT,
                new PageSizeSettings(PageFormat.A4, 21.0, 29.7),
                new MarginSettings(2.0, 2.0, 3.0, 1.5, mirrorMargins),
                null, // gutter
                null, // headerFooter
                null, // border
                null  // verticalAlignment
        );
    }

    /**
     * Гарантирует наличие PgMar в body.SectPr и задаёт в нём
     * существующие значения (имитация загруженного документа).
     */
    private PgMar ensurePgMar(
            DocumentContext context,
            BigInteger header,
            BigInteger footer,
            BigInteger gutter) {

        ObjectFactory factory = Context.getWmlObjectFactory();
        Body body = getBody(context);

        if (body.getSectPr() == null) {
            body.setSectPr(factory.createSectPr());
        }
        SectPr sectPr = body.getSectPr();

        if (sectPr.getPgMar() == null) {
            sectPr.setPgMar(factory.createSectPrPgMar());
        }
        PgMar pgMar = sectPr.getPgMar();

        if (header != null) {
            pgMar.setHeader(header);
        }
        if (footer != null) {
            pgMar.setFooter(footer);
        }
        if (gutter != null) {
            pgMar.setGutter(gutter);
        }
        return pgMar;
    }

    /**
     * Гарантирует наличие body.SectPr и устанавливает в нём
     * существующий w:titlePg (имитация загруженного документа).
     */
    private void ensureTitlePg(DocumentContext context) {
        Body body = getBody(context);
        if (body.getSectPr() == null) {
            body.setSectPr(Context.getWmlObjectFactory().createSectPr());
        }
        body.getSectPr().setTitlePg(new BooleanDefaultTrue());
    }

    /**
     * Возвращает текущее значение evenAndOddHeaders из DocumentSettingsPart
     * (null, если часть или настройка отсутствуют).
     */
    private BooleanDefaultTrue getEvenAndOddHeaders(DocumentContext context) {
        try {
            DocumentSettingsPart settingsPart =
                    context.getMainDocumentPart().getDocumentSettingsPart(false);
            if (settingsPart == null) {
                return null;
            }
            CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
            return settings.getEvenAndOddHeaders();
        } catch (InvalidFormatException e) {
            throw new IllegalStateException("Failed to get SettingsPart", e);
        }
    }

    /**
     * Устанавливает существующее включённое evenAndOddHeaders
     * (имитация загруженного документа).
     */
    private void ensureEvenAndOddHeaders(DocumentContext context) {
        try {
            DocumentSettingsPart settingsPart =
                    context.getMainDocumentPart().getDocumentSettingsPart(true);
            CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
            settings.setEvenAndOddHeaders(new BooleanDefaultTrue());
        } catch (InvalidFormatException e) {
            throw new IllegalStateException(
                    "Failed to get or create SettingsPart", e);
        }
    }

    /**
     * Возвращает текущее значение mirrorMargins из DocumentSettingsPart
     * (null, если часть или настройка отсутствуют).
     */
    private BooleanDefaultTrue getMirrorMargins(DocumentContext context) {
        try {
            DocumentSettingsPart settingsPart =
                    context.getMainDocumentPart().getDocumentSettingsPart(false);
            if (settingsPart == null) {
                return null;
            }
            CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
            return settings.getMirrorMargins();
        } catch (InvalidFormatException e) {
            throw new IllegalStateException("Failed to get SettingsPart", e);
        }
    }

    /**
     * Устанавливает существующее включённое mirrorMargins
     * (имитация загруженного документа).
     */
    private void ensureMirrorMargins(DocumentContext context) {
        try {
            DocumentSettingsPart settingsPart =
                    context.getMainDocumentPart().getDocumentSettingsPart(true);
            CTSettings settings = (CTSettings) settingsPart.getJaxbElement();
            settings.setMirrorMargins(new BooleanDefaultTrue());
        } catch (InvalidFormatException e) {
            throw new IllegalStateException(
                    "Failed to get or create SettingsPart", e);
        }
    }

    // =====================================================================
    // 1. Проверка значений
    // =====================================================================

    @Nested
    @DisplayName("Применение значений")
    class ApplyingValues {

        @Test
        @DisplayName("gutter задаётся в PgMar.gutter (см → dxa)")
        void shouldSetGutterInPgMar() {
            DocumentContext context = createContext();

            applier.apply(
                    pageSettings(new GutterSettings(1.0, GutterPosition.LEFT), null),
                    context);

            PgMar pgMar = getBodySectPr(context).getPgMar();
            assertNotNull(pgMar, "PgMar should be set");
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.0)),
                    pgMar.getGutter(),
                    "gutter should be 1.0cm in dxa");
        }

        @Test
        @DisplayName("headerMargin задаётся в PgMar.header (см → dxa)")
        void shouldSetHeaderInPgMar() {
            DocumentContext context = createContext();

            HeaderFooterSettings headerFooter =
                    new HeaderFooterSettings(1.5, 2.0, false, false);
            applier.apply(pageSettings(null, headerFooter), context);

            PgMar pgMar = getBodySectPr(context).getPgMar();
            assertNotNull(pgMar, "PgMar should be set");
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.5)),
                    pgMar.getHeader(),
                    "header should be 1.5cm in dxa");
        }

        @Test
        @DisplayName("footerMargin задаётся в PgMar.footer (см → dxa)")
        void shouldSetFooterInPgMar() {
            DocumentContext context = createContext();

            HeaderFooterSettings headerFooter =
                    new HeaderFooterSettings(1.5, 2.0, false, false);
            applier.apply(pageSettings(null, headerFooter), context);

            PgMar pgMar = getBodySectPr(context).getPgMar();
            assertNotNull(pgMar, "PgMar should be set");
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                    pgMar.getFooter(),
                    "footer should be 2.0cm in dxa");
        }

        @Test
        @DisplayName("gutter и header/footer задаются одновременно")
        void shouldSetGutterAndHeaderFooterTogether() {
            DocumentContext context = createContext();

            GutterSettings gutter = new GutterSettings(0.5, GutterPosition.LEFT);
            HeaderFooterSettings headerFooter =
                    new HeaderFooterSettings(1.0, 1.25, false, false);
            applier.apply(pageSettings(gutter, headerFooter), context);

            PgMar pgMar = getBodySectPr(context).getPgMar();
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(0.5)),
                    pgMar.getGutter());
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.0)),
                    pgMar.getHeader());
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.25)),
                    pgMar.getFooter());
        }

        @Test
        @DisplayName("поля top/bottom/left/right задаются вместе с gutter")
        void shouldSetMarginsAlongsideGutter() {
            DocumentContext context = createContext();

            applier.apply(
                    pageSettings(new GutterSettings(1.0, GutterPosition.LEFT), null),
                    context);

            PgMar pgMar = getBodySectPr(context).getPgMar();
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                    pgMar.getTop());
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                    pgMar.getBottom());
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(3.0)),
                    pgMar.getLeft());
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.5)),
                    pgMar.getRight());
        }
    }

    // =====================================================================
    // 2. Отсутствие необязательных настроек
    // =====================================================================

    @Nested
    @DisplayName("Отсутствие необязательных настроек")
    class AbsentOptionalSettings {

        @Test
        @DisplayName("без gutter — PgMar.gutter не задаётся")
        void shouldNotSetGutterWhenAbsent() {
            DocumentContext context = createContext();

            applier.apply(pageSettings(null, null), context);

            PgMar pgMar = getBodySectPr(context).getPgMar();
            assertNotNull(pgMar, "PgMar should be set");
            assertNull(pgMar.getGutter(),
                    "gutter should be null when not set");
        }

        @Test
        @DisplayName("без headerFooter — PgMar.header и PgMar.footer не задаются")
        void shouldNotSetHeaderFooterWhenAbsent() {
            DocumentContext context = createContext();

            applier.apply(pageSettings(null, null), context);

            PgMar pgMar = getBodySectPr(context).getPgMar();
            assertNotNull(pgMar, "PgMar should be set");
            assertNull(pgMar.getHeader(),
                    "header should be null when not set");
            assertNull(pgMar.getFooter(),
                    "footer should be null when not set");
        }
    }

    // =====================================================================
    // 3. Сохранение существующих полей PgMar
    // =====================================================================

    @Nested
    @DisplayName("Сохранение существующих полей PgMar")
    class PreservingExistingPgMar {

        @Test
        @DisplayName("существующие header/footer/gutter сохраняются, если не заданы в модели")
        void shouldPreserveExistingFieldsWhenNotInModel() {
            DocumentContext context = createContext();
            ensurePgMar(
                    context,
                    BigInteger.valueOf(500),
                    BigInteger.valueOf(600),
                    BigInteger.valueOf(700));

            applier.apply(pageSettings(null, null), context);

            PgMar pgMar = getBodySectPr(context).getPgMar();
            assertEquals(BigInteger.valueOf(500), pgMar.getHeader(),
                    "existing header should be preserved");
            assertEquals(BigInteger.valueOf(600), pgMar.getFooter(),
                    "existing footer should be preserved");
            assertEquals(BigInteger.valueOf(700), pgMar.getGutter(),
                    "existing gutter should be preserved");
        }

        @Test
        @DisplayName("существующие поля обновляются значениями из модели")
        void shouldOverrideExistingFieldsWhenInModel() {
            DocumentContext context = createContext();
            ensurePgMar(
                    context,
                    BigInteger.valueOf(500),
                    BigInteger.valueOf(600),
                    BigInteger.valueOf(700));

            GutterSettings gutter = new GutterSettings(1.0, GutterPosition.LEFT);
            HeaderFooterSettings headerFooter =
                    new HeaderFooterSettings(1.5, 2.0, false, false);
            applier.apply(pageSettings(gutter, headerFooter), context);

            PgMar pgMar = getBodySectPr(context).getPgMar();
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.0)),
                    pgMar.getGutter(),
                    "gutter should be overridden by model value");
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.5)),
                    pgMar.getHeader(),
                    "header should be overridden by model value");
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                    pgMar.getFooter(),
                    "footer should be overridden by model value");
        }

        @Test
        @DisplayName("поля top/bottom/left/right обновляются из модели")
        void shouldUpdateMarginsFromModel() {
            DocumentContext context = createContext();
            ensurePgMar(
                    context,
                    BigInteger.valueOf(500),
                    BigInteger.valueOf(600),
                    BigInteger.valueOf(700));

            applier.apply(pageSettings(null, null), context);

            PgMar pgMar = getBodySectPr(context).getPgMar();
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                    pgMar.getTop());
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(2.0)),
                    pgMar.getBottom());
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(3.0)),
                    pgMar.getLeft());
            assertEquals(
                    BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(1.5)),
                    pgMar.getRight());
        }
    }

    // =====================================================================
    // 4. Вертикальное выравнивание
    // =====================================================================

    @Nested
    @DisplayName("Вертикальное выравнивание")
    class VerticalAlignmentSetting {

        @Test
        @DisplayName("TOP → w:vAlign val=top")
        void shouldSetTopVerticalAlignment() {
            DocumentContext context = createContext();

            applier.apply(
                    pageSettings(null, null, VerticalAlignment.TOP),
                    context);

            assertEquals(
                    STVerticalJc.TOP,
                    getBodySectPr(context).getVAlign().getVal());
        }

        @Test
        @DisplayName("CENTER → w:vAlign val=center")
        void shouldSetCenterVerticalAlignment() {
            DocumentContext context = createContext();

            applier.apply(
                    pageSettings(null, null, VerticalAlignment.CENTER),
                    context);

            assertEquals(
                    STVerticalJc.CENTER,
                    getBodySectPr(context).getVAlign().getVal());
        }

        @Test
        @DisplayName("BOTH → w:vAlign val=both")
        void shouldSetBothVerticalAlignment() {
            DocumentContext context = createContext();

            applier.apply(
                    pageSettings(null, null, VerticalAlignment.BOTH),
                    context);

            assertEquals(
                    STVerticalJc.BOTH,
                    getBodySectPr(context).getVAlign().getVal());
        }

        @Test
        @DisplayName("BOTTOM → w:vAlign val=bottom")
        void shouldSetBottomVerticalAlignment() {
            DocumentContext context = createContext();

            applier.apply(
                    pageSettings(null, null, VerticalAlignment.BOTTOM),
                    context);

            assertEquals(
                    STVerticalJc.BOTTOM,
                    getBodySectPr(context).getVAlign().getVal());
        }

        @Test
        @DisplayName("без verticalAlignment — w:vAlign не создаётся")
        void shouldNotSetVAlignWhenAbsent() {
            DocumentContext context = createContext();

            applier.apply(pageSettings(null, null), context);

            assertNull(
                    getBodySectPr(context).getVAlign(),
                    "vAlign should be null when not set");
        }
    }

    // =====================================================================
    // 5. Различная первая страница (w:titlePg)
    // =====================================================================

    @Nested
    @DisplayName("Различная первая страница (w:titlePg)")
    class TitlePg {

        @Test
        @DisplayName("differentFirstPage = true → w:titlePg установлен")
        void shouldSetTitlePgWhenDifferentFirstPageTrue() {
            DocumentContext context = createContext();

            HeaderFooterSettings headerFooter =
                    new HeaderFooterSettings(1.0, 1.0, true, false);
            applier.apply(pageSettings(null, headerFooter), context);

            assertNotNull(
                    getBodySectPr(context).getTitlePg(),
                    "titlePg should be set when differentFirstPage is true");
        }

        @Test
        @DisplayName("differentFirstPage = false → w:titlePg не создаётся")
        void shouldNotSetTitlePgWhenDifferentFirstPageFalse() {
            DocumentContext context = createContext();

            HeaderFooterSettings headerFooter =
                    new HeaderFooterSettings(1.0, 1.0, false, false);
            applier.apply(pageSettings(null, headerFooter), context);

            assertNull(
                    getBodySectPr(context).getTitlePg(),
                    "titlePg should be null when differentFirstPage is false");
        }

        @Test
        @DisplayName("headerFooter == null → w:titlePg не создаётся")
        void shouldNotSetTitlePgWhenHeaderFooterAbsent() {
            DocumentContext context = createContext();

            applier.apply(pageSettings(null, null), context);

            assertNull(
                    getBodySectPr(context).getTitlePg(),
                    "titlePg should be null when headerFooter is absent");
        }

        @Test
        @DisplayName("существующий w:titlePg сохраняется при differentFirstPage = false")
        void shouldPreserveExistingTitlePgWhenFlagFalse() {
            DocumentContext context = createContext();
            ensureTitlePg(context);

            HeaderFooterSettings headerFooter =
                    new HeaderFooterSettings(1.0, 1.0, false, false);
            applier.apply(pageSettings(null, headerFooter), context);

            assertNotNull(
                    getBodySectPr(context).getTitlePg(),
                    "existing titlePg should be preserved when flag is false");
        }
    }

    // =====================================================================
    // 6. Чётные/нечётные страницы (w:evenAndOddHeaders)
    // =====================================================================

    @Nested
    @DisplayName("Чётные/нечётные страницы (w:evenAndOddHeaders)")
    class EvenAndOddHeaders {

        @Test
        @DisplayName("differentOddAndEvenPages = true → evenAndOddHeaders установлен")
        void shouldSetEvenAndOddHeadersWhenFlagTrue() {
            DocumentContext context = createContext();

            HeaderFooterSettings headerFooter =
                    new HeaderFooterSettings(1.0, 1.0, false, true);
            applier.apply(pageSettings(null, headerFooter), context);

            assertNotNull(
                    getEvenAndOddHeaders(context),
                    "evenAndOddHeaders should be set when flag is true");
        }

        @Test
        @DisplayName("differentOddAndEvenPages = false → evenAndOddHeaders не создаётся")
        void shouldNotSetEvenAndOddHeadersWhenFlagFalse() {
            DocumentContext context = createContext();

            HeaderFooterSettings headerFooter =
                    new HeaderFooterSettings(1.0, 1.0, false, false);
            applier.apply(pageSettings(null, headerFooter), context);

            assertNull(
                    getEvenAndOddHeaders(context),
                    "evenAndOddHeaders should be null when flag is false");
        }

        @Test
        @DisplayName("headerFooter == null → evenAndOddHeaders не создаётся")
        void shouldNotSetEvenAndOddHeadersWhenHeaderFooterAbsent() {
            DocumentContext context = createContext();

            applier.apply(pageSettings(null, null), context);

            assertNull(
                    getEvenAndOddHeaders(context),
                    "evenAndOddHeaders should be null when headerFooter is absent");
        }

        @Test
        @DisplayName("существующее включённое evenAndOddHeaders сохраняется при differentOddAndEvenPages = false")
        void shouldPreserveExistingEvenAndOddHeadersWhenFlagFalse() {
            DocumentContext context = createContext();
            ensureEvenAndOddHeaders(context);

            HeaderFooterSettings headerFooter =
                    new HeaderFooterSettings(1.0, 1.0, false, false);
            applier.apply(pageSettings(null, headerFooter), context);

            assertNotNull(
                    getEvenAndOddHeaders(context),
                    "existing evenAndOddHeaders should be preserved when flag is false");
        }
    }

    // =====================================================================
    // 7. Зеркальные поля (w:mirrorMargins)
    // =====================================================================

    @Nested
    @DisplayName("Зеркальные поля (w:mirrorMargins)")
    class MirrorMargins {

        @Test
        @DisplayName("mirrorMargins = true → w:mirrorMargins установлен")
        void shouldSetMirrorMarginsWhenFlagTrue() {
            DocumentContext context = createContext();

            applier.apply(
                    pageSettingsWithMirrorMargins(true), context);

            assertNotNull(
                    getMirrorMargins(context),
                    "mirrorMargins should be set when flag is true");
        }

        @Test
        @DisplayName("mirrorMargins = false → w:mirrorMargins не создаётся")
        void shouldNotSetMirrorMarginsWhenFlagFalse() {
            DocumentContext context = createContext();

            applier.apply(
                    pageSettingsWithMirrorMargins(false), context);

            assertNull(
                    getMirrorMargins(context),
                    "mirrorMargins should be null when flag is false");
        }

        @Test
        @DisplayName("существующее включённое mirrorMargins сохраняется при mirrorMargins = false")
        void shouldPreserveExistingMirrorMarginsWhenFlagFalse() {
            DocumentContext context = createContext();
            ensureMirrorMargins(context);

            applier.apply(
                    pageSettingsWithMirrorMargins(false), context);

            assertNotNull(
                    getMirrorMargins(context),
                    "existing mirrorMargins should be preserved when flag is false");
        }
    }
}
