package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.NumberingDefinitionsPart;
import org.docx4j.wml.CTTabStop;
import org.docx4j.wml.Lvl;
import org.docx4j.wml.Numbering;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.NumberingBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.NumberingDefinition;
import ru.dev.docx4j_wrapper.settings.NumberingReference;
import ru.dev.docx4j_wrapper.settings.enums.NumberSuffix;
import ru.dev.docx4j_wrapper.settings.enums.NumberingFormat;

/**
 * Round-trip тест отступов списков в сантиметрах: DOCX → сохранение →
 * повторная загрузка → проверка {@code w:abstractNum}, {@code w:lvl},
 * {@code w:ind}, {@code w:tabs}.
 */
@DisplayName("Round-trip отступов списков")
class ListIndentationRoundTripTest {

    private static final Path TEST_DOCS = Path.of("target/test-docs");

    @Test
    @DisplayName("Нумерованный список: ind и tabs сохраняются")
    void numberedList_roundTrip() throws Exception {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .levelText("%1.")
                    .suffix(NumberSuffix.TAB)
                    .listIndentation(0.5, 1.25)
                .build();

        Numbering numbering = roundTrip(def, "Пункт 1");

        assertLevelIndent(numbering, 0,
                BigInteger.valueOf(709), BigInteger.valueOf(283));
    }

    @Test
    @DisplayName("Маркированный список: ind и tabs сохраняются")
    void bulletList_roundTrip() throws Exception {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.BULLET)
                    .levelText("\u2022")
                    .suffix(NumberSuffix.TAB)
                    .listIndentation(0.5, 1.25)
                .build();

        Numbering numbering = roundTrip(def, "Маркер");

        assertLevelIndent(numbering, 0,
                BigInteger.valueOf(709), BigInteger.valueOf(283));
    }

    @Test
    @DisplayName("Смешанный список: уровни с разными настройками")
    void mixedList_roundTrip() throws Exception {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .levelText("%1.")
                    .listIndentation(0.5, 1.25)
                .level(1)
                    .numFormat(NumberingFormat.BULLET)
                    .levelText("\u2022")
                    .listIndentation(1.5, 2.5)
                .build();

        Numbering numbering = roundTrip(def, "Смешанный список");

        assertLevelIndent(numbering, 0,
                BigInteger.valueOf(709), BigInteger.valueOf(283));
        assertLevelIndent(numbering, 1,
                BigInteger.valueOf(1417), BigInteger.valueOf(850));
    }

    @Test
    @DisplayName("Три уровня вложенности: независимые настройки")
    void multiLevel_roundTrip() throws Exception {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .levelText("%1.")
                    .listIndentation(0.5, 1.0)
                .level(1)
                    .numFormat(NumberingFormat.LOWER_LETTER)
                    .levelText("%1.%2.")
                    .listIndentation(1.0, 1.75)
                .level(2)
                    .numFormat(NumberingFormat.LOWER_ROMAN)
                    .levelText("%1.%2.%3.")
                    .listIndentation(1.75, 2.5)
                .build();

        Numbering numbering = roundTrip(def, "Уровень 1");

        assertLevelIndent(numbering, 0,
                BigInteger.valueOf(567), BigInteger.valueOf(283));
        assertLevelIndent(numbering, 1,
                BigInteger.valueOf(992), BigInteger.valueOf(567));
        assertLevelIndent(numbering, 2,
                BigInteger.valueOf(1417), BigInteger.valueOf(992));
    }

    @Test
    @DisplayName("Старое определение без textIndent: tabs не добавляются")
    void oldStyleList_noTabsAfterRoundTrip() throws Exception {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .levelText("%1.")
                .build();

        Numbering numbering = roundTrip(def, "Без отступов");

        Lvl lvl = numbering.getAbstractNum().get(0).getLvl().get(0);
        assertTrue(lvl.getPPr() == null || lvl.getPPr().getTabs() == null,
                "old-style levels must not get tabs");
    }

    // =================================================================
    // Helpers
    // =================================================================

    /**
     * Строит документ с одним абзацем, привязанным к определению
     * (уровень 0), сохраняет в {@code target/test-docs/}, перезагружает
     * и возвращает {@code Numbering} из numbering.xml.
     */
    private Numbering roundTrip(NumberingDefinition def, String text)
            throws Exception {
        Files.createDirectories(TEST_DOCS);

        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);
        builder.content().add(new ParagraphBuilder()
                .text(text)
                .numbering(new NumberingReference(def, 0))
                .build());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        context.getWordPackage().save(out);

        WordprocessingMLPackage reloaded =
                WordprocessingMLPackage.load(
                        new ByteArrayInputStream(out.toByteArray()));

        PartName partName = new PartName("/word/numbering.xml");
        Part part = reloaded.getParts().get(partName);
        assertTrue(part instanceof NumberingDefinitionsPart,
                "NumberingDefinitionsPart must exist after reload");

        Numbering numbering =
                ((NumberingDefinitionsPart) part).getJaxbElement();
        assertEquals(1, numbering.getAbstractNum().size(),
                "Expected exactly 1 abstractNum");
        return numbering;
    }

    /**
     * Проверяет для уровня: {@code w:ind/@w:left == textIndent},
     * {@code w:ind/@w:hanging == textIndent - numberPosition} и
     * позиция {@code w:tabs/w:tab} совпадает с {@code w:ind/@w:left}.
     */
    private void assertLevelIndent(Numbering numbering, int ilvl,
            BigInteger textIndent, BigInteger numberPosition) {
        List<Lvl> lvls = numbering.getAbstractNum().get(0).getLvl();
        assertTrue(lvls.size() > ilvl, "Level " + ilvl + " must exist");

        var pPr = lvls.get(ilvl).getPPr();
        assertNotNull(pPr, "pPr must exist for level " + ilvl);
        assertNotNull(pPr.getInd(), "ind must exist for level " + ilvl);

        assertEquals(textIndent, pPr.getInd().getLeft(),
                "w:ind/@w:left must equal textIndent");
        assertEquals(textIndent.subtract(numberPosition),
                pPr.getInd().getHanging(),
                "w:ind/@w:hanging must equal textIndent - numberPosition");

        assertNotNull(pPr.getTabs(), "tabs must exist for level " + ilvl);
        assertEquals(1, pPr.getTabs().getTab().size());
        CTTabStop tab = pPr.getTabs().getTab().get(0);
        assertEquals(pPr.getInd().getLeft(), tab.getPos(),
                "tab stop position must equal w:ind/@w:left");
    }
}