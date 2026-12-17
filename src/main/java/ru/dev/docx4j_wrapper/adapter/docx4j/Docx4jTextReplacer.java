package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import jakarta.xml.bind.JAXBElement;

import org.docx4j.com.microsoft.schemas.office.word.x2010.wordprocessingShape.CTWordprocessingShape;
import org.docx4j.dml.wordprocessingDrawing.Anchor;
import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.docx4j.jaxb.Context;
import org.docx4j.mce.AlternateContent;
import org.docx4j.wml.CTTxbxContent;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.Pict;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.WordprocessingML.EndnotesPart;
import org.docx4j.openpackaging.parts.WordprocessingML.FootnotesPart;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.wml.CTEndnotes;
import org.docx4j.wml.CTFootnotes;
import org.docx4j.wml.CTFtnEdn;
import org.docx4j.wml.CTSimpleField;
import org.docx4j.wml.FldChar;
import org.docx4j.wml.SdtBlock;
import org.docx4j.wml.SdtRun;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.RPr;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Text;
import org.docx4j.wml.Tr;

import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.template.FormattedValue;
import ru.dev.docx4j_wrapper.template.TemplateReplacements;

/**
 * Замена плейсхолдеров {@code {{key}}} в тексте загруженного DOCX.
 *
 * <p>Обход:</p>
 * <ul>
 *   <li>основной документ (body) — абзацы и таблицы (рекурсивно,
 *       включая вложенные таблицы);</li>
 *   <li>все {@link HeaderPart} и {@link FooterPart} пакета;</li>
 *   <li>сноски и концевые сноски ({@link FootnotesPart},
 *       {@link EndnotesPart}): содержимое каждой записи {@code CTFtnEdn}
 *       (абзацы и таблицы) передаётся в существующий обход; системные
 *       записи ({@code separator} и т.п.) фильтрации не требуют —
 *       обычного текста для замены они не содержат.</li>
 *   <li>гиперссылки ({@code w:hyperlink}), простые поля ({@code w:fldSimple})
 *       и SDT-контейнеры ({@code w:sdt}: inline-{@code SdtRun} и
 *       блочный {@code SdtBlock}) — обходятся рекурсивно; сам
 *       контейнер, его {@code sdtPr}/{@code id}/{@code tag}/{@code alias}
 *       и {@code w:instr} не изменяются;</li>
 *   <li>текстовые блоки ({@code w:txbxContent}): содержимое DrawingML
 *       ({@code w:drawing}: {@code Inline}/{@code Anchor} →
 *       {@code WordprocessingShape} → {@code Txbx} → {@code TxbxContent})
 *       и VML ({@code w:pict} → {@code v:textbox} → {@code TxbxContent});
 *       {@code mc:AlternateContent} обходится как контейнер ветвей
 *       ({@code Choice}/{@code Fallback}); сами контейнеры не
 *       изменяются и не пересоздаются.</li>
 * </ul>
 *
 * <p>Каждый абзац ({@code w:p}) обрабатывается независимо: текст его
 * run'ов склеивается, в склеенной строке ищется {@code {{key}}} (в том
 * случае, когда плейсхолдер разбит между несколькими {@code w:r} и
 * {@code w:t}). Если значение не имеет стиля, замена записывается в
 * первый run плейсхолдера (его форматирование сохраняется),
 * промежуточные run'ы очищаются, текст до и после плейсхолдера в
 * крайних run'ах сохраняется. Если значение — {@link FormattedValue}
 * со стилем, подстановка записывается в новый run с собственным
 * {@code w:rPr} ({@code w:rStyle} исходного run'а не наследуется), а
 * окружающий текст сохраняет своё форматирование. Поддерживается
 * несколько плейсхолдеров в одном абзаце.</p>
 *
 * <p>Не затрагиваются:</p>
 * <ul>
 *   <li>run'ы полей Word ({@code w:fldChar}, {@code w:instrText}) —
 *       исключаются из склейки; обычный текст {@code w:t} со словом
 *       PAGE и т.п. не совпадает с паттерном {@code {{key}}} и не
 *       изменяется;</li>
 *   <li>run'ы внутри {@code w:fldSimple} и {@code w:sdt} — не являются
 *       прямыми детьми абзаца; плейсхолдер не пересекает границу
 *       такого контейнера;</li>
 *   <li>комментарии и прочие части — не обходятся.</li>
 * </ul>
 *
 * <p>Класс мутирует переданный {@link WordprocessingMLPackage} на месте;
 * повторный вызов {@link #replace()} заменяет только ещё присутствующие
 * плейсхолдеры.</p>
 */
public final class Docx4jTextReplacer {

    private static final String OPEN = "{{";
    private static final String CLOSE = "}}";

    private final ObjectFactory factory = Context.getWmlObjectFactory();
    private final Docx4jStyleApplier styleApplier = new Docx4jStyleApplier();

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
            } else if (part instanceof FootnotesPart footnotesPart
                    && footnotesPart.getJaxbElement() instanceof CTFootnotes footnotes) {
                for (CTFtnEdn note : footnotes.getFootnote()) {
                    count += replaceParagraphs(note.getContent());
                }
            } else if (part instanceof EndnotesPart endnotesPart
                    && endnotesPart.getJaxbElement() instanceof CTEndnotes endnotes) {
                for (CTFtnEdn note : endnotes.getEndnote()) {
                    count += replaceParagraphs(note.getContent());
                }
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
                count += replaceTextBoxes(paragraph);
            } else if (unwrapped instanceof Tbl table) {
                count += replaceTable(table);
            } else if (unwrapped instanceof SdtBlock sdtBlock) {
                count += replaceSdtBlock(sdtBlock);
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
     * Рекурсивный обход {@code w:sdt} блочного уровня: абзацы, таблицы
     * и вложенные SDT внутри {@code sdtContent}. Сам контейнер,
     * {@code sdtPr} и метаданные не изменяются.
     */
    private int replaceSdtBlock(SdtBlock sdtBlock) {
        Object sdtContent = sdtBlock.getSdtContent();
        if (sdtContent == null) {
            return 0;
        }
        Object value = sdtContent instanceof jakarta.xml.bind.JAXBElement<?> j
                ? j.getValue() : sdtContent;
        List<?> raw;
        if (value instanceof org.docx4j.wml.SdtContentBlock block) {
            raw = block.getContent();
        } else if (value instanceof java.util.List<?> l) {
            raw = l;
        } else {
            return 0;
        }
        return replaceParagraphs(new ArrayList<>(raw));
    }

    /**
     * Обрабатывает текстовые блоки ({@code w:txbxContent}), найденные
     * внутри абзаца, через существующий {@link #replaceParagraphs}.
     *</p>
     *
     * <p>Поддерживаются два реальных пути размещения:
     * DrawingML ({@code w:drawing}: {@link Inline} и {@link Anchor} →
     * {@code GraphicData} → {@code WordprocessingShape} →
     * {@code Txbx} → {@code TxbxContent}) и VML ({@code w:pict} →
     * {@link Pict} → {@code v:textbox} → {@code TxbxContent}).
     * {@link AlternateContent} обходится как контейнер ветвей
     * ({@code Choice}/{@code Fallback}) и сам не изменяется.
     *</p>
     *
     * <p>Контракт: контейнеры не пересоздаются и не копируются,
     * каждый найденный {@code w:txbxContent} обрабатывается не более
     * одного раза, замены пишутся в исходный список абзацев блока —
     * плейсхолдер не пересекает границу текстового блока.
     *</p>
     */
    private int replaceTextBoxes(P paragraph) {
        int count = 0;
        Set<CTTxbxContent> found =
                Collections.newSetFromMap(new IdentityHashMap<>());
        for (Object child : paragraph.getContent()) {
            collectTxbxContents(child, found);
        }
        for (CTTxbxContent txbx : found) {
            count += replaceParagraphs(txbx.getContent());
        }
        return count;
    }

    /**
     * Рекурсивно собирает {@code w:txbxContent} из известных контейнеров
     * (DrawingML, VML, {@code AlternateContent}). Каждый объект
     * добавляется в {@code found} не более одного раза; содержимое
     * контейнеров не читается и не копируется сверх обхода.
     */
    private void collectTxbxContents(Object element, Set<CTTxbxContent> found) {
        Object unwrapped = unwrap(element);
        if (unwrapped instanceof CTTxbxContent txbx) {
            found.add(txbx);
        } else if (unwrapped instanceof R run) {
            for (Object child : run.getContent()) {
                collectTxbxContents(child, found);
            }
        } else if (unwrapped instanceof org.docx4j.wml.Drawing drawing) {
            for (Object child : drawing.getAnchorOrInline()) {
                collectTxbxContents(child, found);
            }
        } else if (unwrapped instanceof Inline inline) {
            collectFromGraphic(inline.getGraphic(), found);
        } else if (unwrapped instanceof Anchor anchor) {
            collectFromGraphic(anchor.getGraphic(), found);
        } else if (unwrapped instanceof Pict pict) {
            for (Object child : pict.getAnyAndAny()) {
                collectTxbxContents(child, found);
            }
        } else if (unwrapped instanceof org.docx4j.vml.CTShape shape) {
            for (Object child : shape.getPathOrFormulasOrHandles()) {
                collectTxbxContents(child, found);
            }
        } else if (unwrapped instanceof org.docx4j.vml.CTTextbox textbox
                && textbox.getTxbxContent() != null) {
            found.add(textbox.getTxbxContent());
        } else if (unwrapped instanceof AlternateContent ac) {
            for (AlternateContent.Choice choice : ac.getChoice()) {
                for (Object child : choice.getAny()) {
                    collectTxbxContents(child, found);
                }
            }
            if (ac.getFallback() != null) {
                for (Object child : ac.getFallback().getAny()) {
                    collectTxbxContents(child, found);
                }
            }
        } else if (unwrapped instanceof org.docx4j.dml.GraphicData data) {
            CTWordprocessingShape wsp = data.getWordprocessingShape();
            if (wsp != null && wsp.getTxbx() != null
                    && wsp.getTxbx().getTxbxContent() != null) {
                found.add(wsp.getTxbx().getTxbxContent());
            }
        }
    }

    /** Извлекает {@code w:txbxContent} из {@code a:graphic} (DrawingML). */
    private void collectFromGraphic(
            org.docx4j.dml.Graphic graphic, Set<CTTxbxContent> found) {
        if (graphic != null && graphic.getGraphicData() != null) {
            collectTxbxContents(graphic.getGraphicData(), found);
        }
    }

    /**
     * Заменяет плейсхолдеры в одном абзаце. Цикл повторяется, пока в
     * абзаце находится хотя бы одна замена (значение замены может
     * содержать новый плейсхолдер — цепочки допустимы).
     */
    private int replaceParagraph(P paragraph) {
        int count = 0;
        while (true) {
            List<TextRun> bestRuns = null;
            int best = -1;
            String bestKey = null;

            // Плейсхолдер ищется отдельно в каждом сегменте: текст
            // гиперссылки не объединяется с текстом абзаца, поэтому
            // плейсхолдер на границе сегмента совпадением не считается.
            for (List<TextRun> segment : collectSegments(paragraph)) {
                String full = concatenate(segment);
                for (String key : replacements.asFormattedMap().keySet()) {
                    String placeholder = OPEN + key + CLOSE;
                    int idx = full.indexOf(placeholder);
                    if (idx >= 0 && (best < 0 || idx < best)) {
                        best = idx;
                        bestKey = key;
                        bestRuns = segment;
                    }
                }
            }
            if (bestRuns == null) {
                return count;
            }

            applyReplacement(bestRuns, bestKey, best);
            count++;
        }
    }

    /**
     * Записывает замену в run'ы, покрывающие плейсхолдер.
     *
     * <p>Если у значения есть {@link TextStyle}, подстановка записывается
     * в НОВЫЙ run с собственным {@code w:rPr} (только свойства стиля;
     * {@code RPr} исходного run'а не копируется, {@code w:rStyle} не
     * наследуется) — форматирование окружающего текста не меняется.
     * Без стиля сохраняется прежнее поведение: запись в первый run с
     * сохранением его форматирования.</p>
     */
    private void applyReplacement(
            List<TextRun> runs, String key, int start) {

        FormattedValue formatted = replacements.getFormatted(key);
        String value = formatted.getValue();
        TextStyle style = formatted.getStyle();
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

        TextRun firstRun = runs.get(first);
        String firstValue = firstRun.text().getValue();
        String prefix = firstValue.substring(0, firstOffsetInRun);
        String suffix = last == first
                ? firstValue.substring(lastOffsetInRun)
                : "";

        if (style == null) {
            // Стиль не задан — прежнее поведение: значение в первый run.
            firstRun.text().setValue(prefix + value + suffix);
        } else {
            // Стиль задан — отдельный run с собственным RPr.
            firstRun.text().setValue(prefix);

            // Вставка в тот же контейнер, что и исходный run
            // (абзац или гиперссылка); контейнер не пересоздаётся.
            List<Object> parent = firstRun.parent();
            int index = parent.indexOf(firstRun.run());
            parent.add(index + 1, createStyledRun(value, style));

            if (!suffix.isEmpty()) {
                // Хвост сохраняет исходное форматирование run'а.
                parent.add(index + 2,
                        createRunWithText(suffix, firstRun.run().getRPr()));
            }
        }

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

    /** Создаёт run с текстом и стилем; собственный RPr, space="preserve". */
    private R createStyledRun(String value, TextStyle style) {
        R run = factory.createR();

        RPr rPr = factory.createRPr();
        styleApplier.applyTextStyle(style, rPr);
        run.setRPr(rPr);

        Text text = factory.createText();
        text.setValue(value);
        text.setSpace("preserve");
        run.getContent().add(text);

        return run;
    }

    /** Создаёт run с текстом и копией исходных свойств {@code rPr}. */
    private R createRunWithText(String value, RPr originalRPr) {
        R run = factory.createR();

        if (originalRPr != null) {
            RPr rPr = factory.createRPr();
            rPr.setB(originalRPr.getB());
            rPr.setI(originalRPr.getI());
            rPr.setColor(originalRPr.getColor());
            rPr.setSz(originalRPr.getSz());
            rPr.setSzCs(originalRPr.getSzCs());
            rPr.setRFonts(originalRPr.getRFonts());
            rPr.setU(originalRPr.getU());
            run.setRPr(rPr);
        }

        Text text = factory.createText();
        text.setValue(value);
        text.setSpace("preserve");
        run.getContent().add(text);

        return run;
    }

    /**
     * Собирает сегменты run'ов абзаца: текст до/после гиперссылок и
     * текст каждой гиперссылки отдельно. Граница {@code w:hyperlink} —
     * часть семантики документа: текст ссылки не объединяется с
     * текстом абзаца, поэтому плейсхолдер, начинающийся вне ссылки и
     * заканчивающийся внутри неё, совпадением не считается.
     *
     * <p>Run'ы полей Word ({@code w:fldChar}, {@code w:instrText})
     * исключаются.</p>
     */
    private List<List<TextRun>> collectSegments(P paragraph) {
        List<List<TextRun>> segments = new ArrayList<>();
        List<TextRun> current = new ArrayList<>();

        for (Object element : paragraph.getContent()) {
            Object unwrapped = unwrap(element);
            if (unwrapped instanceof R run) {
                addIfText(run, paragraph.getContent(), current);
            } else if (unwrapped instanceof P.Hyperlink hyperlink) {
                // Сегмент текста абзаца заканчивается на границе ссылки
                if (!current.isEmpty()) {
                    segments.add(current);
                    current = new ArrayList<>();
                }
                List<TextRun> linkRuns = new ArrayList<>();
                collectContainer(hyperlink.getContent(), hyperlink.getContent(), linkRuns);
                if (!linkRuns.isEmpty()) {
                    segments.add(linkRuns);
                }
            } else if (unwrapped instanceof CTSimpleField field) {
                // Сегмент текста абзаца заканчивается на границе поля
                if (!current.isEmpty()) {
                    segments.add(current);
                    current = new ArrayList<>();
                }
                List<TextRun> fieldRuns = new ArrayList<>();
                collectContainer(field.getContent(), field.getContent(), fieldRuns);
                if (!fieldRuns.isEmpty()) {
                    segments.add(fieldRuns);
                }
            } else if (unwrapped instanceof SdtRun sdtRun
                    && sdtRun.getSdtContent() != null) {
                // Сегмент текста абзаца заканчивается на границе SDT;
                // parent'ом run'ов служит список sdtContent —
                // вставка идёт внутрь sdtContent, а не в абзац
                if (!current.isEmpty()) {
                    segments.add(current);
                    current = new ArrayList<>();
                }
                List<TextRun> sdtRuns = new ArrayList<>();
                collectContainer(
                        sdtRun.getSdtContent().getContent(),
                        sdtRun.getSdtContent().getContent(),
                        sdtRuns);
                if (!sdtRuns.isEmpty()) {
                    segments.add(sdtRuns);
                }
            }
        }
        if (!current.isEmpty()) {
            segments.add(current);
        }
        return segments;
    }

    /**
     * Рекурсивно собирает run'ы из содержимого контейнера (гиперссылка,
     * {@code w:fldSimple}) в один сегмент. Вложенные контейнеры
     * (в т.ч. другой {@code w:fldSimple}) обходятся; их run'ы попадают
     * в тот же сегмент, что и внешний контейнер, — так плейсхолдер
     * не пересекает границу корневого контейнера.
     *
     * @param content содержимое обходемого контейнера
     * @param parent список, в который вставляются run'ы при стилизованной замене
     * @param runs accumulating-список сегмента
     */
    private void collectContainer(
            List<Object> content, List<Object> parent, List<TextRun> runs) {
        for (Object element : content) {
            Object unwrapped = unwrap(element);
            if (unwrapped instanceof R run) {
                addIfText(run, parent, runs);
            } else if (unwrapped instanceof P.Hyperlink hyperlink) {
                collectContainer(hyperlink.getContent(), hyperlink.getContent(), runs);
            } else if (unwrapped instanceof CTSimpleField field) {
                collectContainer(field.getContent(), field.getContent(), runs);
            } else if (unwrapped instanceof SdtRun sdtRun
                    && sdtRun.getSdtContent() != null) {
                collectContainer(
                        sdtRun.getSdtContent().getContent(),
                        sdtRun.getSdtContent().getContent(),
                        runs);
            }
        }
    }

    /** Добавляет run в сегмент, если он содержит текст и не является полем. */
    private void addIfText(
            R run, List<Object> parent, List<TextRun> runs) {
        Text text = extractText(run);
        if (text != null && !isFieldRun(run)) {
            runs.add(new TextRun(run, text, parent));
        }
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

    /**
     * Run и его текстовый элемент {@code w:t}; {@code parent} —
     * контейнер run'а (содержимое абзаца или гиперссылки), в который
     * вставляется форматированный run при стилизованной замене.
     */
    private record TextRun(R run, Text text, List<Object> parent) {}
}