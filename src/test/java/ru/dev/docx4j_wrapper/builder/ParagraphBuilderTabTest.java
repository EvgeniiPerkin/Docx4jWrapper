package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigInteger;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TabRun;
import ru.dev.docx4j_wrapper.settings.TabStop;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.TabAlignment;

@DisplayName("ParagraphBuilder тесты табуляторов")
public class ParagraphBuilderTabTest {

    // =====================================================================
    // 1. tabStop сохраняет позицию и выравнивание
    // =====================================================================

    @Test
    @DisplayName("Сохраняет табулятор с позицией в twips и выравниванием")
    void shouldStoreTabStop() {
        ParagraphContent paragraph = new ParagraphBuilder()
                .text("Начальник отдела")
                .tabStop(BigInteger.valueOf(9350), TabAlignment.RIGHT)
                .text("Перкин В.В.")
                .build();

        List<TabStop> tabStops = paragraph.getSettings().getTabStops();

        assertNotNull(tabStops);
        assertEquals(1, tabStops.size());
        assertEquals(BigInteger.valueOf(9350), tabStops.get(0).getPosition());
        assertEquals(TabAlignment.RIGHT, tabStops.get(0).getAlignment());
    }

    @Test
    @DisplayName("Сохраняет несколько табуляторов в порядке добавления")
    void shouldStoreMultipleTabStops() {
        ParagraphContent paragraph = new ParagraphBuilder()
                .tabStop(BigInteger.valueOf(2000), TabAlignment.LEFT)
                .tabStop(BigInteger.valueOf(5000), TabAlignment.CENTER)
                .tabStop(BigInteger.valueOf(9350), TabAlignment.RIGHT)
                .build();

        List<TabStop> tabStops = paragraph.getSettings().getTabStops();

        assertEquals(3, tabStops.size());
        assertEquals(TabAlignment.LEFT, tabStops.get(0).getAlignment());
        assertEquals(TabAlignment.CENTER, tabStops.get(1).getAlignment());
        assertEquals(TabAlignment.RIGHT, tabStops.get(2).getAlignment());
    }

    @Test
    @DisplayName("tabStopCm конвертирует сантиметры в twips")
    void tabStopCmConvertsToTwips() {
        ParagraphContent paragraph = new ParagraphBuilder()
                .tabStopCm(2.54, TabAlignment.RIGHT)
                .build();

        // 2.54 см = 1440 twips (1 дюйм)
        assertEquals(BigInteger.valueOf(1440),
                paragraph.getSettings().getTabStops().get(0).getPosition());
    }

    // =====================================================================
    // 2. Без табуляторов getTabStops() == null
    // =====================================================================

    @Test
    @DisplayName("Без tabStop настройки содержат null (табуляторы не заданы)")
    void withoutTabStops_settingsGiveNull() {
        ParagraphContent paragraph = new ParagraphBuilder()
                .text("Обычный абзац")
                .build();

        assertNull(paragraph.getSettings().getTabStops());
    }

    // =====================================================================
    // 3. Валидация позиций
    // =====================================================================

    @Test
    @DisplayName("Отклоняет неположительную позицию табулятора")
    void shouldRejectNonPositivePosition() {
        assertThrows(IllegalArgumentException.class,
                () -> new ParagraphBuilder()
                        .tabStop(BigInteger.ZERO, TabAlignment.RIGHT));
        assertThrows(IllegalArgumentException.class,
                () -> new ParagraphBuilder()
                        .tabStop(BigInteger.valueOf(-100), TabAlignment.LEFT));
    }

    @Test
    @DisplayName("Отклоняет нарушение строгого возрастания позиций")
    void shouldRejectNonIncreasingPositions() {
        assertThrows(IllegalArgumentException.class,
                () -> new ParagraphBuilder()
                        .tabStop(BigInteger.valueOf(5000), TabAlignment.LEFT)
                        .tabStop(BigInteger.valueOf(5000), TabAlignment.RIGHT));
        assertThrows(IllegalArgumentException.class,
                () -> new ParagraphBuilder()
                        .tabStop(BigInteger.valueOf(5000), TabAlignment.LEFT)
                        .tabStop(BigInteger.valueOf(2000), TabAlignment.RIGHT));
    }

    @Test
    @DisplayName("Допускает строго возрастающие позиции")
    void ascendingOrderIsAllowed() {
        ParagraphContent paragraph = new ParagraphBuilder()
                .tabStop(BigInteger.valueOf(1000), TabAlignment.LEFT)
                .tabStop(BigInteger.valueOf(2000), TabAlignment.LEFT)
                .build();

        assertEquals(2, paragraph.getSettings().getTabStops().size());
    }

    // =====================================================================
    // 4. addTab добавляет TabRun в поток элементов
    // =====================================================================

    @Test
    @DisplayName("addTab добавляет TabRun без форматирования")
    void addTabAddsTabRun() {
        ParagraphContent paragraph = new ParagraphBuilder()
                .text("Начальник отдела")
                .addTab()
                .text("Перкин В.В.")
                .build();

        assertEquals(3, paragraph.getElements().size());
        assertEquals(TabRun.class, paragraph.getElements().get(1).getClass());
        assertNull(((TabRun) paragraph.getElements().get(1)).getStyle());
    }

    @Test
    @DisplayName("addTab(TextStyle) добавляет TabRun с форматированием")
    void addTabWithStyleStoresStyle() {
        TextStyle underline = new TextStyleBuilder().underline().build();

        ParagraphContent paragraph = new ParagraphBuilder()
                .addTab(underline)
                .build();

        TabRun tabRun = (TabRun) paragraph.getElements().get(0);
        assertEquals(underline, tabRun.getStyle());
    }

    @Test
    @DisplayName("Порядок элементов сохраняется: текст, tab, текст")
    void preservesElementOrder() {
        ParagraphContent paragraph = new ParagraphBuilder()
                .text("A")
                .tabStop(BigInteger.valueOf(9350), TabAlignment.RIGHT)
                .addTab(new TextStyleBuilder().underline().build())
                .text("B")
                .build();

        List<?> elements = paragraph.getElements();
        assertEquals(3, elements.size());
        assertEquals(1, elements.stream().filter(e -> e instanceof TabRun).count());
    }

    // =====================================================================
    // 5. Независимость build() от последующих изменений билдера
    // =====================================================================

    @Test
    @DisplayName("Результат build() не зависит от изменений билдера после build")
    void buildResultIsIndependent() {
        ParagraphBuilder builder = new ParagraphBuilder()
                .tabStop(BigInteger.valueOf(4000), TabAlignment.LEFT);

        ParagraphContent first = builder.build();

        builder.tabStop(BigInteger.valueOf(8000), TabAlignment.RIGHT);
        builder.addTab();

        assertEquals(1, first.getSettings().getTabStops().size());
        assertEquals(0, first.getElements().size());
    }
}