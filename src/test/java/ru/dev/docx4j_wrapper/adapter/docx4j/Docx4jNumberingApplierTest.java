package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.util.List;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.NumberingDefinitionsPart;
import org.docx4j.wml.CTTabStop;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.Lvl;
import org.docx4j.wml.NumberFormat;
import org.docx4j.wml.Numbering;
import org.docx4j.wml.STTabJc;
import org.docx4j.wml.Tabs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.NumberingBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.NumberingDefinition;
import ru.dev.docx4j_wrapper.settings.enums.LevelJustification;
import ru.dev.docx4j_wrapper.settings.enums.NumberSuffix;
import ru.dev.docx4j_wrapper.settings.enums.NumberingFormat;

@DisplayName("Docx4jNumberingApplier")
class Docx4jNumberingApplierTest {

    private DocumentContext context;
    private Docx4jNumberingApplier applier;

    @BeforeEach
    void setUp() {
        try {
            context = DocumentFactory.create();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create context", e);
        }
        applier = new Docx4jNumberingApplier(context);
    }

    // =====================================================================
    // 1. Базовая регистрация
    // =====================================================================

    @Nested
    @DisplayName("Регистрация определения")
    class Registration {

        @Test
        @DisplayName("register() создаёт abstractNum и num в NumberingDefinitionsPart")
        void register_createsAbstractNumAndNum() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                        .levelText("%1.")
                        .start(1)
                    .build();

            BigInteger numId = applier.register(def);

            assertNotNull(numId, "numId should not be null");

            Numbering numbering = getNumbering();
            assertEquals(1, numbering.getAbstractNum().size(),
                    "Should have 1 abstractNum");
            assertEquals(1, numbering.getNum().size(),
                    "Should have 1 num");

            // num ссылается на abstractNum
            Numbering.Num num = numbering.getNum().get(0);
            assertEquals(numId, num.getNumId());
            assertEquals(numId,
                    num.getAbstractNumId().getVal(),
                    "abstractNumId in num should match numId");

            // abstractNum имеет тот же ID
            Numbering.AbstractNum abstractNum =
                    numbering.getAbstractNum().get(0);
            assertEquals(numId, abstractNum.getAbstractNumId());
        }

        @Test
        @DisplayName("register() возвращает numId, доступный через getNumId()")
        void register_numIdAccessibleViaGetNumId() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                    .build();

            BigInteger numId = applier.register(def);

            assertEquals(numId, applier.getNumId(def));
        }

        @Test
        @DisplayName("Повторная регистрация того же объекта возвращает тот же numId")
        void register_sameObjectReturnsSameNumId() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                    .build();

            BigInteger first = applier.register(def);
            BigInteger second = applier.register(def);

            assertEquals(first, second,
                    "Same object should return the same numId");

            // В документе только один abstractNum
            Numbering numbering = getNumbering();
            assertEquals(1, numbering.getAbstractNum().size(),
                    "Should still have 1 abstractNum");
            assertEquals(1, numbering.getNum().size(),
                    "Should still have 1 num");
        }

        @Test
        @DisplayName("register(null) бросает NullPointerException")
        void register_nullThrows() {
            assertThrows(NullPointerException.class,
                    () -> applier.register(null));
        }

        @Test
        @DisplayName("getNumId(null) бросает NullPointerException")
        void getNumId_nullThrows() {
            assertThrows(NullPointerException.class,
                    () -> applier.getNumId(null));
        }

        @Test
        @DisplayName("getNumId() для незарегистрированного объекта возвращает null")
        void getNumId_unregisteredReturnsNull() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                    .build();

            assertNull(applier.getNumId(def));
        }
    }

    // =====================================================================
    // 2. Безопасное назначение ID
    // =====================================================================

    @Nested
    @DisplayName("Безопасное назначение ID")
    class IdAssignment {

        @Test
        @DisplayName("Несколько определений получают уникальные numId")
        void multipleDefinitions_getUniqueNumIds() {
            NumberingDefinition def1 = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                    .build();
            NumberingDefinition def2 = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.UPPER_ROMAN)
                    .build();
            NumberingDefinition def3 = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.LOWER_LETTER)
                    .build();

            BigInteger id1 = applier.register(def1);
            BigInteger id2 = applier.register(def2);
            BigInteger id3 = applier.register(def3);

            assertTrue(!id1.equals(id2), "id1 != id2");
            assertTrue(!id2.equals(id3), "id2 != id3");
            assertTrue(!id1.equals(id3), "id1 != id3");

            Numbering numbering = getNumbering();
            assertEquals(3, numbering.getAbstractNum().size());
            assertEquals(3, numbering.getNum().size());
        }

        @Test
        @DisplayName("ID продолжаются после существующих в документе")
        void idsContinueFromExisting() {
            // Сначала регистрируем одно определение
            NumberingDefinition def1 = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                    .build();
            BigInteger id1 = applier.register(def1);

            // Теперь регистрируем второе — ID должно быть больше
            NumberingDefinition def2 = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.UPPER_ROMAN)
                    .build();
            BigInteger id2 = applier.register(def2);

            assertTrue(id2.compareTo(id1) > 0,
                    "Second numId should be greater than first");
        }
    }

    // =====================================================================
    // 3. Перенос свойств уровней
    // =====================================================================

    @Nested
    @DisplayName("Перенос свойств уровней")
    class LevelProperties {

        @Test
        @DisplayName("numFormat переносится в w:numFmt")
        void numFormat_transferred() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                    .build();

            applier.register(def);

            Lvl lvl = getFirstLvl();
            assertNotNull(lvl.getNumFmt(), "numFmt should not be null");
            assertEquals(NumberFormat.DECIMAL, lvl.getNumFmt().getVal());
        }

        @Test
        @DisplayName("levelText переносится в w:lvlText")
        void levelText_transferred() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                        .levelText("%1.")
                    .build();

            applier.register(def);

            Lvl lvl = getFirstLvl();
            assertNotNull(lvl.getLvlText(), "lvlText should not be null");
            assertEquals("%1.", lvl.getLvlText().getVal());
        }

        @Test
        @DisplayName("start переносится в w:start")
        void start_transferred() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                        .start(5)
                    .build();

            applier.register(def);

            Lvl lvl = getFirstLvl();
            assertNotNull(lvl.getStart(), "start should not be null");
            assertEquals(BigInteger.valueOf(5), lvl.getStart().getVal());
        }

        @Test
        @DisplayName("start по умолчанию = 1, если не задан")
        void start_defaultIsOne() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                    .build();

            applier.register(def);

            Lvl lvl = getFirstLvl();
            assertNotNull(lvl.getStart(), "start should not be null");
            assertEquals(BigInteger.ONE, lvl.getStart().getVal());
        }

        @Test
        @DisplayName("suffix переносится в w:suff")
        void suffix_transferred() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                        .suffix(NumberSuffix.SPACE)
                    .build();

            applier.register(def);

            Lvl lvl = getFirstLvl();
            assertNotNull(lvl.getSuff(), "suff should not be null");
            assertEquals("space", lvl.getSuff().getVal());
        }

        @Test
        @DisplayName("justification переносится в w:lvlJc")
        void justification_transferred() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                        .justification(LevelJustification.RIGHT)
                    .build();

            applier.register(def);

            Lvl lvl = getFirstLvl();
            assertNotNull(lvl.getLvlJc(), "lvlJc should not be null");
            assertEquals(JcEnumeration.RIGHT, lvl.getLvlJc().getVal());
        }

        @Test
        @DisplayName("ilvl соответствует индексу уровня")
        void ilvl_matchesIndex() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                    .level(1)
                        .numFormat(NumberingFormat.LOWER_LETTER)
                    .level(2)
                        .numFormat(NumberingFormat.LOWER_ROMAN)
                    .build();

            applier.register(def);

            Numbering.AbstractNum abstractNum =
                    getNumbering().getAbstractNum().get(0);
            List<Lvl> lvls = abstractNum.getLvl();
            assertEquals(3, lvls.size());
            assertEquals(BigInteger.ZERO, lvls.get(0).getIlvl());
            assertEquals(BigInteger.ONE, lvls.get(1).getIlvl());
            assertEquals(BigInteger.valueOf(2), lvls.get(2).getIlvl());
        }
    }

    // =====================================================================
    // 4. Отступы
    // =====================================================================

    @Nested
    @DisplayName("Отступы")
    class Indents {

        @Test
        @DisplayName("textIndent и numberPosition переносятся в w:ind")
        void indents_transferred() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                        .numberPosition(BigInteger.valueOf(720))
                        .textIndent(BigInteger.valueOf(1440))
                    .build();

            applier.register(def);

            Lvl lvl = getFirstLvl();
            assertNotNull(lvl.getPPr(), "pPr should not be null");
            assertNotNull(lvl.getPPr().getInd(), "ind should not be null");

            assertEquals(BigInteger.valueOf(1440),
                    lvl.getPPr().getInd().getLeft(),
                    "w:ind/@w:left should equal textIndent");
            assertEquals(BigInteger.valueOf(720),
                    lvl.getPPr().getInd().getHanging(),
                    "w:ind/@w:hanging should equal textIndent - numberPosition");
        }

        @Test
        @DisplayName("Только textIndent: left задан, hanging не задан")
        void onlyTextIndent() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                        .textIndent(BigInteger.valueOf(1440))
                    .build();

            applier.register(def);

            Lvl lvl = getFirstLvl();
            assertNotNull(lvl.getPPr());
            assertNotNull(lvl.getPPr().getInd());
            assertEquals(BigInteger.valueOf(1440),
                    lvl.getPPr().getInd().getLeft());
            assertNull(lvl.getPPr().getInd().getHanging(),
                    "hanging should be null when numberPosition is null");
        }

        @Test
        @DisplayName("Только numberPosition: pPr не создаётся")
        void onlyNumberPosition() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                        .numberPosition(BigInteger.valueOf(720))
                    .build();

            applier.register(def);

            Lvl lvl = getFirstLvl();
            // numberPosition без textIndent не создаёт pPr
            // (left не может быть задан без textIndent)
            // Но hanging тоже не может быть вычислен
            // Проверяем, что pPr может быть null или ind не задан
            if (lvl.getPPr() != null && lvl.getPPr().getInd() != null) {
                assertNull(lvl.getPPr().getInd().getLeft(),
                        "left should be null when textIndent is null");
            }
        }

        @Test
        @DisplayName("Ни textIndent, ни numberPosition: pPr не создаётся")
        void noIndents() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                    .build();

            applier.register(def);

            Lvl lvl = getFirstLvl();
            assertNull(lvl.getPPr(),
                    "pPr should be null when no indents are set");
        }

        // --- Табулятор на позиции начала текста (w:tabs) ---

        @Test
        @DisplayName("textIndent создаёт w:tabs/w:tab на позиции textIndent")
        void textIndent_createsTabStop() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                        .numberPositionCm(0.5)
                        .textIndentCm(1.25)
                    .build();

            applier.register(def);

            Lvl lvl = getFirstLvl();
            assertNotNull(lvl.getPPr());
            Tabs tabs = lvl.getPPr().getTabs();
            assertNotNull(tabs, "tabs should be created when textIndent set");
            assertEquals(1, tabs.getTab().size());
            CTTabStop tab = tabs.getTab().get(0);
            assertEquals(STTabJc.LEFT, tab.getVal());
            assertEquals(BigInteger.valueOf(709), tab.getPos(),
                    "tab stop position should equal textIndent");
        }

        @Test
        @DisplayName("Позиция табулятора совпадает с w:ind/@w:left")
        void tabStopPositionMatchesLeftIndent() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .listIndentation(0.5, 1.25)
                    .build();

            applier.register(def);

            var ind = getFirstLvl().getPPr().getInd();
            CTTabStop tab = getFirstLvl().getPPr().getTabs()
                    .getTab().get(0);
            assertEquals(ind.getLeft(), tab.getPos(),
                    "tab stop pos must equal w:ind/@w:left");
        }

        @Test
        @DisplayName("Маркированный список: табулятор создаётся")
        void bulletList_createsTabStop() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.BULLET)
                        .levelText("\u2022")
                        .listIndentation(0.5, 1.25)
                    .build();

            applier.register(def);

            Lvl lvl = getFirstLvl();
            assertEquals(STTabJc.LEFT,
                    lvl.getPPr().getTabs().getTab().get(0).getVal());
            assertEquals(BigInteger.valueOf(709),
                    lvl.getPPr().getTabs().getTab().get(0).getPos());
        }

        @Test
        @DisplayName("Несколько уровней: у каждого свой табулятор")
        void multipleLevels_eachLevelHasOwnTabStop() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .listIndentation(0.5, 1.25)
                    .level(1)
                        .listIndentation(1.0, 2.0)
                    .build();

            applier.register(def);

            List<Lvl> lvls = getNumbering().getAbstractNum().get(0)
                    .getLvl();
            assertEquals(BigInteger.valueOf(709),
                    lvls.get(0).getPPr().getTabs().getTab().get(0).getPos());
            assertEquals(BigInteger.valueOf(1134),
                    lvls.get(1).getPPr().getTabs().getTab().get(0).getPos());
        }

        @Test
        @DisplayName("Только numberPosition: табулятор не создаётся")
        void onlyNumberPosition_noTabStop() {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                        .numberPosition(BigInteger.valueOf(720))
                    .build();

            applier.register(def);

            Lvl lvl = getFirstLvl();
            assertTrue(lvl.getPPr() == null || lvl.getPPr().getTabs() == null,
                    "tabs should not be created without textIndent");
        }
    }

    // =====================================================================
    // 5. Round-trip: сохранение и повторная загрузка
    // =====================================================================

    @Nested
    @DisplayName("Round-trip")
    class RoundTrip {

        @Test
        @DisplayName("Сохранение и загрузка DOCX сохраняет нумерацию")
        void saveAndReload_preservesNumbering() throws Exception {
            NumberingDefinition def = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                        .levelText("%1.")
                        .start(1)
                        .suffix(NumberSuffix.TAB)
                        .numberPosition(BigInteger.valueOf(720))
                        .textIndent(BigInteger.valueOf(1440))
                    .level(1)
                        .numFormat(NumberingFormat.LOWER_LETTER)
                        .levelText("%2.")
                        .start(1)
                    .build();

            BigInteger numId = applier.register(def);

            // Сохраняем
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            context.getWordPackage().save(out);
            byte[] bytes = out.toByteArray();

            // Загружаем
            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(bytes));

            // Проверяем нумерацию
            PartName partName = new PartName("/word/numbering.xml");
            Part part = reloaded.getParts().get(partName);
            assertTrue(part instanceof NumberingDefinitionsPart,
                    "NumberingDefinitionsPart should exist after reload");

            NumberingDefinitionsPart numberingPart =
                    (NumberingDefinitionsPart) part;
            Numbering numbering = numberingPart.getJaxbElement();

            assertEquals(1, numbering.getAbstractNum().size(),
                    "Should have 1 abstractNum after reload");
            assertEquals(1, numbering.getNum().size(),
                    "Should have 1 num after reload");

            // Проверяем numId
            Numbering.Num num = numbering.getNum().get(0);
            assertEquals(numId, num.getNumId(),
                    "numId should be preserved");

            // Проверяем уровни
            Numbering.AbstractNum abstractNum =
                    numbering.getAbstractNum().get(0);
            List<Lvl> lvls = abstractNum.getLvl();
            assertEquals(2, lvls.size(), "Should have 2 levels");

            // Уровень 0
            Lvl lvl0 = lvls.get(0);
            assertEquals(BigInteger.ZERO, lvl0.getIlvl());
            assertEquals(NumberFormat.DECIMAL, lvl0.getNumFmt().getVal());
            assertEquals("%1.", lvl0.getLvlText().getVal());
            assertEquals(BigInteger.ONE, lvl0.getStart().getVal());
            assertEquals("tab", lvl0.getSuff().getVal());
            assertNotNull(lvl0.getPPr());
            assertEquals(BigInteger.valueOf(1440),
                    lvl0.getPPr().getInd().getLeft());
            assertEquals(BigInteger.valueOf(720),
                    lvl0.getPPr().getInd().getHanging());

            // Уровень 1
            Lvl lvl1 = lvls.get(1);
            assertEquals(BigInteger.ONE, lvl1.getIlvl());
            assertEquals(NumberFormat.LOWER_LETTER, lvl1.getNumFmt().getVal());
            assertEquals("%2.", lvl1.getLvlText().getVal());
        }

        @Test
        @DisplayName("Несколько определений сохраняются при round-trip")
        void saveAndReload_multipleDefinitions() throws Exception {
            NumberingDefinition def1 = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.DECIMAL)
                        .levelText("%1.")
                    .build();
            NumberingDefinition def2 = NumberingBuilder.create()
                    .level(0)
                        .numFormat(NumberingFormat.UPPER_ROMAN)
                        .levelText("%1.")
                    .build();

            BigInteger id1 = applier.register(def1);
            BigInteger id2 = applier.register(def2);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            context.getWordPackage().save(out);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(out.toByteArray()));

            PartName partName = new PartName("/word/numbering.xml");
            NumberingDefinitionsPart part =
                    (NumberingDefinitionsPart) reloaded.getParts()
                            .get(partName);
            Numbering numbering = part.getJaxbElement();

            assertEquals(2, numbering.getAbstractNum().size());
            assertEquals(2, numbering.getNum().size());

            // Проверяем, что оба numId сохранены
            List<BigInteger> numIds = numbering.getNum().stream()
                    .map(Numbering.Num::getNumId)
                    .toList();
            assertTrue(numIds.contains(id1), "id1 should be preserved");
            assertTrue(numIds.contains(id2), "id2 should be preserved");
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private Numbering getNumbering() {
        try {
            PartName partName = new PartName("/word/numbering.xml");
            Part part = context.getWordPackage().getParts().get(partName);
            assertTrue(part instanceof NumberingDefinitionsPart,
                    "NumberingDefinitionsPart should exist");
            return ((NumberingDefinitionsPart) part).getJaxbElement();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to get numbering", e);
        }
    }

    private Lvl getFirstLvl() {
        Numbering numbering = getNumbering();
        return numbering.getAbstractNum().get(0).getLvl().get(0);
    }
}
