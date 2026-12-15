package ru.dev.docx4j_wrapper.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


/**
 * Тесты единого списка элементов ParagraphContent.
 *
 * Проверяем:
 * 1. TextRun и InlineImage реализуют ParagraphContentElement.
 * 2. Сохранение порядка элементов (текст → изображение → текст).
 * 3. Defensive copy и неизменяемость списка.
 * 4. Отклонение null в списке и null-элементов.
 * 5. Совместимость старого конструктора и getRuns().
 */
@DisplayName("Тесты элементов содержимого абзаца")
class ParagraphContentElementTest {

    private static final byte[] DATA = {1, 2, 3};
    private static final long WIDTH = 3810000L;
    private static final long HEIGHT = 2857500L;

    private static TextRun text(String value) {
        return new TextRun(value, null);
    }

    private static InlineImage image() {
        return new InlineImage(DATA, "icon.png", null, WIDTH, HEIGHT);
    }

    // =====================================================================
    // Реализация интерфейса
    // =====================================================================

    @Test
    @DisplayName("TextRun реализует ParagraphContentElement")
    void textRun_implementsInterface() {
        assertInstanceOf(ParagraphContentElement.class, text("Привет"));
    }

    @Test
    @DisplayName("InlineImage реализует ParagraphContentElement")
    void inlineImage_implementsInterface() {
        assertInstanceOf(ParagraphContentElement.class, image());
    }

    // =====================================================================
    // Порядок элементов
    // =====================================================================

    @Test
    @DisplayName("Порядок элементов сохраняется: текст → изображение → текст")
    void elements_preserveOrder() {
        TextRun first = text("До");
        InlineImage middle = image();
        TextRun last = text("После");

        ParagraphContent content = ParagraphContent.of(
                List.of(first, middle, last), null);

        assertEquals(List.of(first, middle, last), content.getElements());
    }

    @Test
    @DisplayName("getRuns() возвращает только текстовые элементы в исходном порядке")
    void getRuns_filtersImages() {
        TextRun first = text("До");
        TextRun last = text("После");

        ParagraphContent content = ParagraphContent.of(
                List.of(first, image(), last), null);

        assertEquals(List.of(first, last), content.getRuns());
    }

    // =====================================================================
    // Defensive copy и неизменяемость
    // =====================================================================

    @Test
    @DisplayName("Модификация исходного списка не меняет абзац")
    void sourceListModification_doesNotAffectContent() {
        List<ParagraphContentElement> source = new java.util.ArrayList<>();
        source.add(text("А"));

        ParagraphContent content = ParagraphContent.of(source, null);
        source.add(text("Б"));

        assertEquals(1, content.getElements().size());
    }

    @Test
    @DisplayName("Список элементов неизменяем")
    void elements_areUnmodifiable() {
        ParagraphContent content = ParagraphContent.of(
                List.of(text("А")), null);

        assertThrows(UnsupportedOperationException.class,
                () -> content.getElements().add(image()));
    }

    @Test
    @DisplayName("Результат getRuns() неизменяем")
    void runs_areUnmodifiable() {
        ParagraphContent content = ParagraphContent.of(
                List.of(text("А")), null);

        assertThrows(UnsupportedOperationException.class,
                () -> content.getRuns().add(text("Б")));
    }

    // =====================================================================
    // Null-валидация
    // =====================================================================

    @Test
    @DisplayName("Конструктор не принимает null вместо списка элементов")
    void constructor_rejectsNullElements() {
        assertThrows(NullPointerException.class,
                () -> ParagraphContent.of((List<ParagraphContentElement>) null, null));
    }

    @Test
    @DisplayName("Конструктор не принимает null-элемент в списке")
    void constructor_rejectsNullElement() {
        List<ParagraphContentElement> elements = new java.util.ArrayList<>();
        elements.add(text("А"));
        elements.add(null);

        assertThrows(NullPointerException.class,
                () -> ParagraphContent.of(elements, null));
    }

    // =====================================================================
    // Совместимость старого конструктора
    // =====================================================================

    @Test
    @DisplayName("Старый конструктор создаёт список элементов из runs")
    void legacyConstructor_createsElementsFromRuns() {
        TextRun first = text("Один");
        TextRun second = text("Два");

        ParagraphContent content = new ParagraphContent(List.of(first, second), null);

        assertEquals(2, content.getElements().size());
        assertInstanceOf(TextRun.class, content.getElements().get(0));
        assertEquals("Один", ((TextRun) content.getElements().get(0)).getText());
        assertEquals("Два", ((TextRun) content.getElements().get(1)).getText());
    }

    @Test
    @DisplayName("Старый конструктор не принимает null вместо runs")
    void legacyConstructor_rejectsNullRuns() {
        assertThrows(NullPointerException.class,
                () -> new ParagraphContent((List<TextRun>) null, null));
    }

    @Test
    @DisplayName("Старый конструктор не принимает null-run")
    void legacyConstructor_rejectsNullRun() {
        List<TextRun> runs = new java.util.ArrayList<>();
        runs.add(text("А"));
        runs.add(null);

        assertThrows(NullPointerException.class,
                () -> new ParagraphContent(runs, null));
    }

    @Test
    @DisplayName("Пустой список элементов допустим")
    void emptyElements_areAccepted() {
        ParagraphContent content = ParagraphContent.of(List.of(), null);

        assertTrue(content.getElements().isEmpty());
        assertTrue(content.getRuns().isEmpty());
    }
}