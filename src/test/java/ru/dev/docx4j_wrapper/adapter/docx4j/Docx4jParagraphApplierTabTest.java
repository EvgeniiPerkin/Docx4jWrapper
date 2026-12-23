package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.List;

import org.docx4j.wml.CTTabStop;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.R;
import org.docx4j.wml.STTabJc;
import org.docx4j.wml.Tabs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.ParagraphContentElement;
import ru.dev.docx4j_wrapper.content.TabRun;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.ParagraphSettings;
import ru.dev.docx4j_wrapper.settings.TabStop;
import ru.dev.docx4j_wrapper.settings.enums.TabAlignment;

/**
 * Тесты применения табуляторов в {@link Docx4jParagraphApplier}:
 * {@code w:tabs/w:tab} в {@code w:pPr} и run'ы {@code w:r > w:tab}
 * для {@link TabRun} (в том числе с форматированием).
 */
@DisplayName("Тесты применения табуляторов")
class Docx4jParagraphApplierTabTest {

    private Docx4jParagraphApplier applier;

    @BeforeEach
    void setUp() {
        applier = new Docx4jParagraphApplier();
    }

    private static ParagraphContent paragraph(
            List<TabStop> tabStops, ParagraphContentElement... elements) {

        ParagraphSettings settings = new ParagraphSettings(
                null, null, null, null, null, null, null, null, null, null,
                tabStops);

        return ParagraphContent.of(List.of(elements), settings);
    }

    // =====================================================================
    // 1. w:tabs в w:pPr
    // =====================================================================

    @Test
    @DisplayName("Создаёт w:tabs с позицией и выравниванием табулятора")
    void appliesSingleTabStop() {
        P paragraph = applier.apply(paragraph(
                List.of(new TabStop(BigInteger.valueOf(9350), TabAlignment.RIGHT))));

        PPr pPr = paragraph.getPPr();
        assertNotNull(pPr);

        Tabs tabs = pPr.getTabs();
        assertNotNull(tabs);
        assertEquals(1, tabs.getTab().size());

        CTTabStop tab = tabs.getTab().get(0);
        assertEquals(STTabJc.RIGHT, tab.getVal());
        assertEquals(BigInteger.valueOf(9350), tab.getPos());
    }

    @Test
    @DisplayName("Создаёт несколько w:tab в порядке объявления")
    void appliesMultipleTabStops() {
        P paragraph = applier.apply(paragraph(List.of(
                new TabStop(BigInteger.valueOf(2000), TabAlignment.LEFT),
                new TabStop(BigInteger.valueOf(5000), TabAlignment.CENTER),
                new TabStop(BigInteger.valueOf(9350), TabAlignment.RIGHT))));

        List<CTTabStop> tabs = paragraph.getPPr().getTabs().getTab();

        assertEquals(3, tabs.size());
        assertEquals(STTabJc.LEFT, tabs.get(0).getVal());
        assertEquals(STTabJc.CENTER, tabs.get(1).getVal());
        assertEquals(STTabJc.RIGHT, tabs.get(2).getVal());
        assertEquals(BigInteger.valueOf(2000), tabs.get(0).getPos());
        assertEquals(BigInteger.valueOf(5000), tabs.get(1).getPos());
        assertEquals(BigInteger.valueOf(9350), tabs.get(2).getPos());
    }

    @Test
    @DisplayName("Без табуляторов w:tabs не создаётся")
    void nullTabStops_createNoTabs() {
        P paragraph = applier.apply(paragraph(null, new TabRun()));

        PPr pPr = paragraph.getPPr();
        assertTrue(pPr == null || pPr.getTabs() == null);
    }

    @Test
    @DisplayName("Пустой список табуляторов — w:tabs не создаётся")
    void emptyTabStops_createNoTabs() {
        P paragraph = applier.apply(paragraph(List.of(), new TabRun()));

        PPr pPr = paragraph.getPPr();
        assertTrue(pPr == null || pPr.getTabs() == null);
    }

    // =====================================================================
    // 2. TabRun → w:r > w:tab
    // =====================================================================

    @Test
    @DisplayName("TabRun создаёт run с единственным w:tab")
    void tabRun_createsRunWithTab() {
        P paragraph = applier.apply(paragraph(null, new TabRun()));

        R run = runOf(paragraph, 0);

        assertEquals(1, run.getContent().size());
        assertInstanceOf(R.Tab.class, run.getContent().get(0));
        assertNull(run.getRPr());
    }

    @Test
    @DisplayName("TabRun с подчёркиванием создаёт run с w:rPr и w:tab")
    void tabRunWithStyle_createsRunWithRPr() {
        P paragraph = applier.apply(paragraph(null,
                new TabRun(new TextStyleBuilder().underline().build())));

        R run = runOf(paragraph, 0);

        assertNotNull(run.getRPr());
        assertNotNull(run.getRPr().getU());
        assertInstanceOf(R.Tab.class, run.getContent().get(0));
    }

    @Test
    @DisplayName("Порядок элементов сохраняется: текст → tab → текст")
    void preservesElementOrder() {
        P paragraph = applier.apply(paragraph(
                List.of(new TabStop(BigInteger.valueOf(9350), TabAlignment.RIGHT)),
                new TextRun("Начальник отдела", null),
                new TabRun(new TextStyleBuilder().underline().build()),
                new TextRun("Перкин В.В.", null)));

        List<Object> content = paragraph.getContent();

        assertEquals(3, content.size());
        assertInstanceOf(R.class, content.get(0));
        R tabRun = (R) content.get(1);
        assertInstanceOf(R.Tab.class, tabRun.getContent().get(0));
        assertNotNull(tabRun.getRPr(), "tab run must keep its style");
        assertInstanceOf(R.class, content.get(2));
    }

    /** Извлекает run-дочерний элемент Children абзаца по индексу. */
    private static R runOf(P paragraph, int index) {
        Object child = paragraph.getContent().get(index);
        assertInstanceOf(R.class, child);
        return (R) child;
    }
}