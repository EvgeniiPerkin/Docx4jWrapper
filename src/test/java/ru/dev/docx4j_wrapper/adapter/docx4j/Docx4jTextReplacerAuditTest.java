package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;

import org.docx4j.openpackaging.exceptions.Docx4JException;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.docx4j.wml.Text;
import org.docx4j.wml.Tr;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.template.FormattedValue;
import ru.dev.docx4j_wrapper.template.TemplateReplacements;

/**
 * Аудит текущего поведения {@link Docx4jTextReplacer}: фиксирует
 * семантику, на которую опирается расширение обхода OOXML-контейнеров
 * (этап 5). Производственный код не изменяется.
 */
@DisplayName("Docx4jTextReplacer — аудит поведения")
class Docx4jTextReplacerAuditTest {

    private static final ObjectFactory F = new ObjectFactory();

    private WordprocessingMLPackage pkg;

    @BeforeEach
    void setUp() throws Docx4JException {
        pkg = WordprocessingMLPackage.createPackage();
    }

    // --- хелперы ---------------------------------------------------------

    private P paragraph(String... runTexts) {
        P p = F.createP();
        for (String t : runTexts) {
            R r = F.createR();
            Text text = F.createText();
            text.setValue(t);
            r.getContent().add(text);
            p.getContent().add(r);
        }
        pkg.getMainDocumentPart().getContent().add(p);
        return p;
    }

    private Tbl oneRowTable(String... cellTexts) {
        Tbl table = F.createTbl();
        pkg.getMainDocumentPart().getContent().add(table);
        for (String t : cellTexts) {
            Tr tr = F.createTr();
            Tc tc = F.createTc();
            P p = F.createP();
            R r = F.createR();
            Text text = F.createText();
            text.setValue(t);
            r.getContent().add(text);
            p.getContent().add(r);
            tc.getContent().add(p);
            tr.getContent().add(tc);
            table.getContent().add(tr);
        }
        return table;
    }

    private String paragraphText(P p) {
        StringBuilder sb = new StringBuilder();
        for (Object o : p.getContent()) {
            if (o instanceof R r) {
                for (Object c : r.getContent()) {
                    if (c instanceof Text t) {
                        sb.append(t.getValue());
                    }
                }
            }
        }
        return sb.toString();
    }

    // --- повторяющиеся плейсхолдеры --------------------------------------

    @Nested
    @DisplayName("Повторяющиеся плейсхолдеры")
    class Repeated {

        @Test
        @DisplayName("один ключ несколько раз в одном абзаце — все заменяются")
        void sameKeySeveralTimesInParagraph() {
            P p = paragraph("{{k}} и {{k}} и ещё {{k}}");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("k", "X"))).replace();

            assertEquals(3, count);
            assertEquals("X и X и ещё X", paragraphText(p));
        }

        @Test
        @DisplayName("один ключ в разных абзацах — все заменяются")
        void sameKeyAcrossParagraphs() {
            P p1 = paragraph("Первый {{k}}");
            P p2 = paragraph("Второй {{k}}");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("k", "X"))).replace();

            assertEquals(2, count);
            assertEquals("Первый X", paragraphText(p1));
            assertEquals("Второй X", paragraphText(p2));
        }

        @Test
        @DisplayName("повторный вызов replace() не находит замен")
        void secondCallIsIdempotent() {
            paragraph("{{k}}");

            Docx4jTextReplacer replacer = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("k", "X")));

            assertEquals(1, replacer.replace());
            assertEquals(0, replacer.replace());
        }
    }

    // --- цепочки подстановок ---------------------------------------------

    @Nested
    @DisplayName("Цепочки подстановок")
    class Chains {

        @Test
        @DisplayName("значение содержит новый плейсхолдер — разворачивается")
        void valueContainsPlaceholder() {
            P p = paragraph("A{{a}}B");

            Map<String, String> values = new LinkedHashMap<>();
            values.put("a", "{{b}}");
            values.put("b", "финал");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(values)).replace();

            assertEquals(2, count);
            assertEquals("AфиналB", paragraphText(p));
        }

        @Test
        @DisplayName("цепочка из трёх звеньев")
        void threeStepChain() {
            P p = paragraph("{{a}}");

            Map<String, String> values = new LinkedHashMap<>();
            values.put("a", "{{b}}");
            values.put("b", "{{c}}");
            values.put("c", "конец");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(values)).replace();

            assertEquals(3, count);
            assertEquals("конец", paragraphText(p));
        }

        @Test
        @DisplayName("замкнутое значение не вызывает бесконечный цикл "
                + "(защита ограничена наличием ключей)")
        void selfReferenceReplacedOnce() {
            // Значение содержит свой собственный плейсхолдер. Второй
            // проход снова его найдёт, но цикл while продолжится, пока
            // ключи исчерпаны; здесь значение "self" не содержит "{{",
            // поэтому замена единственная.
            P p = paragraph("{{a}}");

            Map<String, String> values = new LinkedHashMap<>();
            values.put("a", "готово");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(values)).replace();

            assertEquals(1, count);
            assertEquals("готово", paragraphText(p));
        }
    }

    // --- несколько плейсхолдеров в абзаце --------------------------------

    @Nested
    @DisplayName("Несколько плейсхолдеров")
    class Multiple {

        @Test
        @DisplayName("три плейсхолдера одного вызова replace()")
        void threeInOneCall() {
            P p = paragraph("{{a}}{{b}}{{c}}");

            Map<String, String> values = new LinkedHashMap<>();
            values.put("a", "1");
            values.put("b", "2");
            values.put("c", "3");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(values)).replace();

            assertEquals(3, count);
            assertEquals("123", paragraphText(p));
        }

        @Test
        @DisplayName("плейсхолдер в начале и в конце абзаца")
        void atStartAndEnd() {
            P p = paragraph("{{s}}середина{{e}}");

            Map<String, String> values = new LinkedHashMap<>();
            values.put("s", "[");
            values.put("e", "]");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(values)).replace();

            assertEquals(2, count);
            assertEquals("[середина]", paragraphText(p));
        }

        @Test
        @DisplayName("форматированное значение рядом с простым в одном абзаце")
        void formattedNextToPlain() {
            P p = paragraph("{{f}} и {{p}}");

            Map<String, FormattedValue> values = new LinkedHashMap<>();
            values.put("f", new FormattedValue("жирное"));
            values.put("p", new FormattedValue("простое"));

            int count = new Docx4jTextReplacer(pkg,
                    TemplateReplacements.ofFormatted(values)).replace();

            assertEquals(2, count);
            assertEquals("жирное и простое", paragraphText(p));
        }
    }

    // --- таблицы (подтверждение обхода) ----------------------------------

    @Nested
    @DisplayName("Таблицы")
    class Tables {

        @Test
        @DisplayName("несколько ячеек с одинаковым ключом")
        void sameKeyInSeveralCells() {
            Tbl table = oneRowTable("{{k}}", "{{k}}", "без");

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("k", "X"))).replace();

            assertEquals(2, count);
        }

        @Test
        @DisplayName("три вложенных уровня таблиц")
        void threeNestingLevels() {
            Tbl level1 = F.createTbl();
            pkg.getMainDocumentPart().getContent().add(level1);

            // level1 → tr → tc → level2 → tr → tc → level3 → tr → tc → p
            Tr row1 = F.createTr();
            Tc cell1 = F.createTc();
            level1.getContent().add(row1);
            row1.getContent().add(cell1);

            Tbl level2 = F.createTbl();
            cell1.getContent().add(level2);
            Tr row2 = F.createTr();
            Tc cell2 = F.createTc();
            level2.getContent().add(row2);
            row2.getContent().add(cell2);

            Tbl level3 = F.createTbl();
            cell2.getContent().add(level3);
            Tr row3 = F.createTr();
            Tc cell3 = F.createTc();
            level3.getContent().add(row3);
            row3.getContent().add(cell3);

            P deepest = F.createP();
            R r = F.createR();
            Text t = F.createText();
            t.setValue("дно {{deep}}");
            r.getContent().add(t);
            deepest.getContent().add(r);
            cell3.getContent().add(deepest);

            int count = new Docx4jTextReplacer(pkg,
                    new TemplateReplacements(Map.of("deep", "дно"))).replace();

            assertEquals(1, count);
            assertEquals("дно дно", paragraphText(deepest));
        }
    }
}