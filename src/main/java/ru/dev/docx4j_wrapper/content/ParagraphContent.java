package ru.dev.docx4j_wrapper.content;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.ParagraphSettings;

/**
 * Абзац документа.
 *
 * <p>Неизменяемая модель блока содержимого. Единым источником истины
 * о содержимом абзаца является упорядоченный список элементов
 * {@link ParagraphContentElement}: текстовые фрагменты ({@link TextRun})
 * и изображения внутри текста ({@link InlineImage}) хранятся в одном
 * списке, порядок элементов определяет порядок содержимого.</p>
 *
 * <p>Список {@link TextRun} не хранится отдельно — геттер {@code getRuns()}
 * возвращает представление, вычисляемое из элементов, поэтому две
 * последовательности не могут разойтись.</p>
 */
public class ParagraphContent implements ContentBlock {

    private final List<ParagraphContentElement> elements;
    private final ParagraphSettings settings;

    /**
     * Создаёт абзац из списка текстовых фрагментов.
     *
     * <p>Старый способ создания: элементы абзаца — только текстовые run'ы;
     * список {@code elements} формируется из {@code runs} в том же порядке.</p>
     *
     * @param runs     текстовые фрагменты; {@code null} не допускается,
     *                 {@code null}-элементы не допускаются
     * @param settings настройки абзаца; {@code null} = «не задано»
     * @throws NullPointerException     если {@code runs} — {@code null}
     *                                  или содержит {@code null}-элемент
     */
    public ParagraphContent(
            List<TextRun> runs,
            ParagraphSettings settings) {

        Objects.requireNonNull(runs, "Runs must not be null");

        List<ParagraphContentElement> copy = new ArrayList<>(runs.size());
        for (TextRun run : runs) {
            Objects.requireNonNull(run, "Run must not be null");
            copy.add(run);
        }

        this.elements = Collections.unmodifiableList(copy);
        this.settings = settings;
    }

    /**
     * Приватный конструктор из уже подготовленного массива элементов.
     *
     * <p>Массив вместо {@code List} — из-за стирания типов конструктор
     * с {@code List<ParagraphContentElement>} конфликтует с публичным
     * конструктором {@code List<TextRun>}.</p>
     *
     * @param elements подготовленный массив элементов
     * @param settings настройки абзаца; {@code null} = «не задано»
     */
    private ParagraphContent(
            ParagraphContentElement[] elements,
            ParagraphSettings settings) {

        this.elements = Collections.unmodifiableList(Arrays.asList(elements));
        this.settings = settings;
    }

    /**
     * Создаёт абзац из единого списка элементов содержимого.
     *
     * <p>Статическая фабрика вместо перегрузки конструктора: из-за стирания
     * типов {@code List<TextRun>} и {@code List<ParagraphContentElement>}
     * неразличимы в сигнатуре конструктора.</p>
     *
     * @param elements элементы абзаца (текст и/или изображения);
     *                 {@code null} не допускается, {@code null}-элементы
     *                 не допускаются
     * @param settings настройки абзаца; {@code null} = «не задано»
     * @throws NullPointerException     если {@code elements} — {@code null}
     *                                  или содержит {@code null}-элемент
     */
    public static ParagraphContent of(
            List<ParagraphContentElement> elements,
            ParagraphSettings settings) {

        Objects.requireNonNull(elements, "Elements must not be null");

        List<ParagraphContentElement> copy = new ArrayList<>(elements.size());
        for (ParagraphContentElement element : elements) {
            Objects.requireNonNull(element, "Element must not be null");
            copy.add(element);
        }

        return new ParagraphContent(
                copy.toArray(new ParagraphContentElement[0]), settings);
    }

    /**
     * Возвращает упорядоченный список элементов содержимого абзаца.
     *
     * <p>Единый источник истины о порядке содержимого абзаца.</p>
     *
     * @return неизменяемый список элементов
     */
    public List<ParagraphContentElement> getElements() {
        return elements;
    }

    /**
     * Возвращает текстовые фрагменты абзаца.
     *
     * <p>Представление, вычисляемое из {@link #getElements()}: все
     * {@link TextRun} в исходном порядке; изображения пропускаются.
     * Отдельного списка run'ы не хранят, поэтому разойтись с элементами
     * представление не может.</p>
     *
     * @return неизменяемый список текстовых фрагментов
     */
    public List<TextRun> getRuns() {
        List<TextRun> runs = new ArrayList<>();
        for (ParagraphContentElement element : elements) {
            if (element instanceof TextRun textRun) {
                runs.add(textRun);
            }
        }
        return Collections.unmodifiableList(runs);
    }

    public ParagraphSettings getSettings() {
        return settings;
    }
}