package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import jakarta.xml.bind.JAXBElement;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.wml.FldChar;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Text;
import org.docx4j.wml.Tr;

import ru.dev.docx4j_wrapper.template.TemplateReplacements;

/**
 * Замена плейсхолдеров {@code {{key}}} в тексте загруженного DOCX.
 *
 * <p>Обход:</p>
 * <ul>
 *   <li>основной документ (body) — абзацы и таблицы (рекурсивно,
 *       включая вложенные таблицы);</li>
 *   <li>все {@link HeaderPart} и {@link FooterPart} пакета.</li>
 * </ul>
 *
 * <p>Каждый абзац ({@code w:p}) обрабатывается независимо: текст его
 * run'ов склеивается, в склеенной строке ищется {@code {{key}}} (в том
 * случае, когда плейсхолдер разбит между несколькими {@code w:r} и
 * {@code w:t}). Замена записывается в первый run плейсхолдера (его
 * форматирование сохраняется), промежуточные run'ы очищаются, текст до
 * и после плейсхолдера в крайних run'ах сохраняется. Поддерживается
 * несколько плейсхолдеров в одном абзаце.</p>
 *
 * <p>Не затрагиваются:</p>
 * <ul>
 *   <li>run'ы полей Word ({@code w:fldChar}, {@code w:instrText}) —
 *       исключаются из склейки; обычный текст {@code w:t} со словом
 *       PAGE и т.п. не совпадает с паттерном {@code {{key}}} и не
 *       изменяется;</li>
 *   <li>run'ы внутри {@code w:fldSimple} и {@code w:hyperlink} — не
 *       являются прямыми детьми абзаца;</li>
 *   <li>комментарии, сноски и прочие части — не обходятся.</li>
 * </ul>
 *
 * <p>Класс мутирует переданный {@link WordprocessingMLPackage} на месте;
 * повторный вызов {@link #replace()} заменяет только ещё присутствующие
 * плейсхолдеры.</p>
 */
public final class Docx4jTextReplacer {

    private static final String OPEN = "{{";
    private static final String CLOSE = "}}";

    private final WordprocessingMLPackage wordPackage;
    private final TemplateReplacements replacements;

    /**
     * Создаёт replacer.
     *
     * @param wordPackage  загруженный DOCX; обязателен
     * @param replacements замены; обязательны
     * @throws NullPointerException если любой аргумент — {@code null}
     */
    public Docx4jTextReplacer(
            WordprocessingMLPackage wordPackage,
            TemplateReplacements replacements) {

        Objects.requireNonNull(wordPackage,
                "WordprocessingMLPackage must not be null");
        Objects.requireNonNull(replacements,
                "Replacements must not be null");

        this.wordPackage = wordPackage;
        this.replacements = replacements;
    }

    /**
     * Заменяет все присутствующие плейсхолдеры в обходимых частях.
     *
     * @return число выполненных замен
     */
    public int replace() {
        int count = 0;

        count += replaceParagraphs(wordPackage.getMainDocumentPart().getContent());
        for (Part part : wordPackage.getParts().getParts().values()) {
            if (part instanceof HeaderPart headerPart) {
                count += replaceParagraphs(headerPart.getJaxbElement().getContent());
            } else if (part instanceof FooterPart footerPart) {
                count += replaceParagraphs(footerPart.getJaxbElement().getContent());
            }
        }

        return count;
    }

    /** Список обходимых элементов содержимого (абзацы и таблицы). */
    private int replaceParagraphs(List<Object> content) {
        int count = 0;
        for (Object element : content) {
            Object unwrapped = unwrap(element);
            if (unwrapped instanceof P paragraph) {
                count += replaceParagraph(paragraph);
            } else if (unwrapped instanceof Tbl table) {
                count += replaceTable(table);
            }
        }
        return count;
    }

    /** Рекурсивный обход таблицы: строки → ячейки → содержимое ячейки. */
    private int replaceTable(Tbl table) {
        int count = 0;
        for (Object element : table.getContent()) {
            if (unwrap(element) instanceof Tr row) {
                for (Object cellElement : row.getContent()) {
                    if (unwrap(cellElement) instanceof Tc cell) {
                        count += replaceParagraphs(cell.getContent());
                    }
                }
            }
        }
        return count;
    }

    /**
     * Заменяет плейсхолдеры в одном абзаце. Цикл повторяется, пока в
     * абзаце находится хотя бы одна замена (значение замены может
     * содержать новый плейсхолдер — цепочки допустимы).
     */
    private int replaceParagraph(P paragraph) {
        int count = 0;
        while (true) {
            List<TextRun> runs = collectTextRuns(paragraph);
            String full = concatenate(runs);

            int best = -1;
            String bestKey = null;
            for (Map.Entry<String, String> entry : replacements.asMap().entrySet()) {
                String placeholder = OPEN + entry.getKey() + CLOSE;
                int idx = full.indexOf(placeholder);
                if (idx >= 0 && (best < 0 || idx < best)) {
                    best = idx;
                    bestKey = entry.getKey();
                }
            }
            if (best < 0) {
                return count;
            }

            applyReplacement(runs, full, bestKey, best);
            count++;
        }
    }

    /** Записывает замену в run'ы, покрывающие плейсхолдер. */
    private void applyReplacement(
            List<TextRun> runs, String full, String key, int start) {

        String value = replacements.get(key);
        int end = start + OPEN.length() + key.length() + CLOSE.length();

        int first = -1;
        int last = -1;
        int firstOffsetInRun = 0;
        int lastOffsetInRun = 0;

        int pos = 0;
        for (int i = 0; i < runs.size(); i++) {
            TextRun run = runs.get(i);
            int runStart = pos;
            int runEnd = pos + run.text().getValue().length();
            pos = runEnd;

            if (start >= runStart && start < runEnd) {
                first = i;
                firstOffsetInRun = start - runStart;
            }
            if (end > runStart && end <= runEnd) {
                last = i;
                lastOffsetInRun = end - runStart;
            }
        }

        // Первый run: текст до плейсхолдера + значение (+ текст после,
        // если плейсхолдер целиком внутри этого же run'а).
        TextRun firstRun = runs.get(first);
        StringBuilder firstText = new StringBuilder(
                firstRun.text().getValue().substring(0, firstOffsetInRun));
        firstText.append(value);
        if (last == first) {
            firstText.append(firstRun.text().getValue().substring(lastOffsetInRun));
        }
        firstRun.text().setValue(firstText.toString());

        // Промежуточные run'ы плейсхолдера очищаются.
        for (int i = first + 1; i < last; i++) {
            runs.get(i).text().setValue("");
        }

        // Последний run: текст после плейсхолдера сохраняется.
        if (last > first) {
            TextRun lastRun = runs.get(last);
            lastRun.text().setValue(
                    lastRun.text().getValue().substring(lastOffsetInRun));
        }
    }

    /**
     * Собирает run'ы абзаца, содержащие текст {@code w:t}, исключая
     * run'ы полей Word ({@code w:fldChar}, {@code w:instrText}).
     */
    private List<TextRun> collectTextRuns(P paragraph) {
        List<TextRun> runs = new ArrayList<>();
        for (Object element : paragraph.getContent()) {
            if (unwrap(element) instanceof R run) {
                Text text = extractText(run);
                if (text != null && !isFieldRun(run)) {
                    runs.add(new TextRun(run, text));
                }
            }
        }
        return runs;
    }

    /** Первый {@code w:t} run'а или {@code null}, если текста нет. */
    private Text extractText(R run) {
        for (Object element : run.getContent()) {
            if (unwrap(element) instanceof Text text) {
                return text;
            }
        }
        return null;
    }

    /** {@code true}, если run содержит маркеры поля Word ({@code w:fldChar} или {@code w:instrText}). */
    private boolean isFieldRun(R run) {
        for (Object element : run.getContent()) {
            if (unwrap(element) instanceof FldChar) {
                return true;
            }
            if (element instanceof JAXBElement<?> jaxbElement
                    && jaxbElement.getName() != null
                    && "instrText".equals(jaxbElement.getName().getLocalPart())) {
                return true;
            }
        }
        return false;
    }

    private String concatenate(List<TextRun> runs) {
        StringBuilder sb = new StringBuilder();
        for (TextRun run : runs) {
            sb.append(run.text().getValue());
        }
        return sb.toString();
    }

    /** Снимает JAXB-обёртку {@link JAXBElement}, если есть. */
    private static Object unwrap(Object element) {
        return element instanceof JAXBElement<?> jaxbElement
                ? jaxbElement.getValue()
                : element;
    }

    /** Run абзаца и его текстовый элемент {@code w:t}. */
    private record TextRun(R run, Text text) {}
}