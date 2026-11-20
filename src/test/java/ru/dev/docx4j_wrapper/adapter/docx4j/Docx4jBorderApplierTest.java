package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;
import java.math.BigInteger;
import java.nio.file.Path;

import org.docx4j.jaxb.Context;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.Body;
import org.docx4j.wml.CTBorder;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.SectPr;
import org.docx4j.wml.SectPr.PgBorders;
import org.docx4j.wml.STBorder;
import org.docx4j.wml.STPageBorderDisplay;
import org.docx4j.wml.STPageOrientation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.BorderSettings;
import ru.dev.docx4j_wrapper.settings.enums.BorderDisplay;
import ru.dev.docx4j_wrapper.settings.enums.BorderStyle;

class Docx4jBorderApplierTest {

    private Docx4jBorderApplier applier;

    @BeforeEach
    void setUp() {
        applier = new Docx4jBorderApplier();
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

    private SectPr getSectPr(DocumentContext context) {
        return context.getMainDocumentPart()
                .getJaxbElement()
                .getBody()
                .getSectPr();
    }

    private SectPr getOrCreateSectPr(DocumentContext context) {
        Body body = context.getMainDocumentPart()
                .getJaxbElement()
                .getBody();

        if (body.getSectPr() == null) {
            body.setSectPr(Context.getWmlObjectFactory().createSectPr());
        }

        return body.getSectPr();
    }

    /**
     * Рамка со всеми четырьмя сторонами, включённая.
     * Цвет задан с префиксом '#' и в нижнем регистре, чтобы проверить
     * нормализацию (ожидается "FF0000").
     */
    private BorderSettings fullBorder() {
        return new BorderSettings(
                true,            // enabled
                12,              // size
                "#ff0000",       // color
                BorderStyle.SINGLE,
                24,              // space
                BorderDisplay.ALL_PAGES,
                true,            // top
                true,            // bottom
                true,            // left
                true             // right
        );
    }

    private BorderSettings border(
            boolean enabled,
            BorderStyle style,
            BorderDisplay display,
            boolean top,
            boolean bottom,
            boolean left,
            boolean right) {

        return new BorderSettings(
                enabled,
                12,
                "FF0000",
                style,
                24,
                display,
                top,
                bottom,
                left,
                right
        );
    }

    private STBorder expectedStBorder(BorderStyle style) {
        return switch (style) {
            case SINGLE -> STBorder.SINGLE;
            case DOUBLE -> STBorder.DOUBLE;
            case DASHED -> STBorder.DASHED;
            case DOTTED -> STBorder.DOTTED;
            case NONE -> STBorder.NONE;
        };
    }

    private STPageBorderDisplay expectedStDisplay(BorderDisplay display) {
        return switch (display) {
            case ALL_PAGES -> STPageBorderDisplay.ALL_PAGES;
            case FIRST_PAGE -> STPageBorderDisplay.FIRST_PAGE;
            case NOT_FIRST_PAGE -> STPageBorderDisplay.NOT_FIRST_PAGE;
        };
    }

    // ---------------------------------------------------------------------
    // 1. Рамка со всеми четырьмя сторонами
    // ---------------------------------------------------------------------

    @Test
    void apply_allFourSides_setsAllBorders() {
        DocumentContext context = createContext();

        applier.apply(fullBorder(), context);

        PgBorders pgBorders = getSectPr(context).getPgBorders();
        assertNotNull(pgBorders);
        assertNotNull(pgBorders.getTop());
        assertNotNull(pgBorders.getBottom());
        assertNotNull(pgBorders.getLeft());
        assertNotNull(pgBorders.getRight());

        // Проверка свойств рамки (стиль, толщина, цвет, отступ)
        CTBorder top = pgBorders.getTop();
        assertEquals(STBorder.SINGLE, top.getVal());
        assertEquals(BigInteger.valueOf(12), top.getSz());
        assertEquals("FF0000", top.getColor());
        assertEquals(BigInteger.valueOf(24), top.getSpace());
    }

    // ---------------------------------------------------------------------
    // 2. Рамка только с верхней и нижней сторонами
    // ---------------------------------------------------------------------

    @Test
    void apply_onlyTopAndBottom() {
        DocumentContext context = createContext();

        applier.apply(border(
                true,
                BorderStyle.SINGLE,
                BorderDisplay.ALL_PAGES,
                true,   // top
                true,   // bottom
                false,  // left
                false   // right
        ), context);

        PgBorders pgBorders = getSectPr(context).getPgBorders();
        assertNotNull(pgBorders);
        assertNotNull(pgBorders.getTop());
        assertNotNull(pgBorders.getBottom());
        assertNull(pgBorders.getLeft());
        assertNull(pgBorders.getRight());
    }

    // ---------------------------------------------------------------------
    // 3. Каждый вариант BorderStyle
    // ---------------------------------------------------------------------

    @ParameterizedTest
    @EnumSource(BorderStyle.class)
    void apply_eachBorderStyle(BorderStyle style) {
        DocumentContext context = createContext();

        applier.apply(border(
                true,
                style,
                BorderDisplay.ALL_PAGES,
                true, true, true, true
        ), context);

        PgBorders pgBorders = getSectPr(context).getPgBorders();
        assertNotNull(pgBorders);
        assertEquals(expectedStBorder(style), pgBorders.getTop().getVal());
        assertEquals(expectedStBorder(style), pgBorders.getBottom().getVal());
        assertEquals(expectedStBorder(style), pgBorders.getLeft().getVal());
        assertEquals(expectedStBorder(style), pgBorders.getRight().getVal());
    }

    // ---------------------------------------------------------------------
    // 4. Каждый вариант BorderDisplay
    // ---------------------------------------------------------------------

    @ParameterizedTest
    @EnumSource(BorderDisplay.class)
    void apply_eachBorderDisplay(BorderDisplay display) {
        DocumentContext context = createContext();

        applier.apply(border(
                true,
                BorderStyle.SINGLE,
                display,
                true, true, true, true
        ), context);

        PgBorders pgBorders = getSectPr(context).getPgBorders();
        assertNotNull(pgBorders);
        assertEquals(expectedStDisplay(display), pgBorders.getDisplay());
    }

    // ---------------------------------------------------------------------
    // 5. Отключение рамки после её предыдущего включения
    // ---------------------------------------------------------------------

    @Test
    void apply_disableAfterEnable_removesBorder() {
        DocumentContext context = createContext();

        // Сначала включаем рамку
        applier.apply(fullBorder(), context);
        assertNotNull(getSectPr(context).getPgBorders());

        // Затем отключаем
        applier.apply(border(
                false,
                BorderStyle.SINGLE,
                BorderDisplay.ALL_PAGES,
                true, true, true, true
        ), context);

        assertNull(getSectPr(context).getPgBorders());
    }

    // ---------------------------------------------------------------------
    // 6. Сохранение DOCX и повторное открытие документа
    // ---------------------------------------------------------------------

    @Test
    void saveAndReload_preservesBorder(@TempDir Path tempDir) throws Exception {
        DocumentContext context = createContext();
        applier.apply(fullBorder(), context);

        File file = tempDir.resolve("border.docx").toFile();
        context.getWordPackage().save(file);

        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        PgBorders pgBorders = reloaded.getMainDocumentPart()
                .getJaxbElement()
                .getBody()
                .getSectPr()
                .getPgBorders();

        assertNotNull(pgBorders);
        assertEquals(STPageBorderDisplay.ALL_PAGES, pgBorders.getDisplay());
        assertNotNull(pgBorders.getTop());
        assertNotNull(pgBorders.getBottom());
        assertNotNull(pgBorders.getLeft());
        assertNotNull(pgBorders.getRight());
        assertEquals(STBorder.SINGLE, pgBorders.getTop().getVal());
        assertEquals("FF0000", pgBorders.getTop().getColor());
    }

    // ---------------------------------------------------------------------
    // 7. Сохранность настроек страницы после применения рамки
    // ---------------------------------------------------------------------

    @Test
    void apply_preservesPageSettings() {
        DocumentContext context = createContext();

        // Задаём настройки страницы (размер и поля)
        ObjectFactory factory = Context.getWmlObjectFactory();
        SectPr sectPr = getOrCreateSectPr(context);

        SectPr.PgSz pgSz = factory.createSectPrPgSz();
        pgSz.setW(BigInteger.valueOf(11906));
        pgSz.setH(BigInteger.valueOf(16838));
        pgSz.setOrient(STPageOrientation.PORTRAIT);
        sectPr.setPgSz(pgSz);

        SectPr.PgMar pgMar = factory.createSectPrPgMar();
        pgMar.setTop(BigInteger.valueOf(1134));
        pgMar.setBottom(BigInteger.valueOf(1134));
        pgMar.setLeft(BigInteger.valueOf(1134));
        pgMar.setRight(BigInteger.valueOf(1134));
        sectPr.setPgMar(pgMar);

        // Применяем рамку
        applier.apply(fullBorder(), context);

        // Настройки страницы не должны измениться
        SectPr after = getSectPr(context);
        assertEquals(BigInteger.valueOf(11906), after.getPgSz().getW());
        assertEquals(BigInteger.valueOf(16838), after.getPgSz().getH());
        assertEquals(STPageOrientation.PORTRAIT, after.getPgSz().getOrient());
        assertEquals(BigInteger.valueOf(1134), after.getPgMar().getTop());
        assertEquals(BigInteger.valueOf(1134), after.getPgMar().getBottom());
        assertEquals(BigInteger.valueOf(1134), after.getPgMar().getLeft());
        assertEquals(BigInteger.valueOf(1134), after.getPgMar().getRight());

        // И рамка должна быть применена
        assertNotNull(after.getPgBorders());
    }
}
