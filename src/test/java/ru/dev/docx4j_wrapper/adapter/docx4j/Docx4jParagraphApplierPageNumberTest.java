package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.docx4j.wml.FldChar;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.RPr;
import org.docx4j.wml.STFldCharType;
import org.docx4j.wml.Text;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.PageNumberRun;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.ParagraphContentElement;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.ParagraphSettings;
import ru.dev.docx4j_wrapper.settings.TextStyle;

/**
 * Тесты применения {@link PageNumberRun} в {@link Docx4jParagraphApplier}.
 *
 * Проверяем: структуру run'а поля {@code PAGE} (fldChar BEGIN →
 * instrText → SEPARATE → кэш → END), индивидуальное форматирование
 * через {@code w:rPr}, nullable-семантику style и порядок элементов
 * «text → поле → text».
 */
@DisplayName("Тесты применения PageNumberRun")
class Docx4jParagraphApplierPageNumberTest {

    private Docx4jParagraphApplier applier;

    private static ParagraphSettings emptySettings() {
        return new ParagraphSettings(
                null, null, null, null, null, null, null, null, null);
    }

    @BeforeEach
    void setUp() {
        applier = new Docx4jParagraphApplier();
    }

    private static ParagraphContent paragraph(ParagraphContentElement... elements) {
        return ParagraphContent.of(List.of(elements), emptySettings());
    }

    /** Извлекает run'а поля PAGE из Children абзаца. */
    private static R pageNumberRunOf(P paragraph) {
        for (Object child : paragraph.getContent()) {
            if (child instanceof R run && runHasPageField(run)) {
                return run;
            }
        }
        throw new AssertionError("PAGE field run not found");
    }

    private static boolean runHasPageField(R run) {
        return run.getContent().stream().anyMatch(c ->
                c instanceof FldChar fc
                        && fc.getFldCharType() == STFldCharType.BEGIN);
    }

    @Test
    @DisplayName("PageNumberRun создаёт run с полным циклом поля PAGE")
    void applyPageNumberRun_createsCompleteFieldStructure() {
        P paragraph = applier.apply(paragraph(new PageNumberRun(null)));

        R run = pageNumberRunOf(paragraph);
        List<Object> children = run.getContent();
        assertEquals(5, children.size(),
                "field run must contain BEGIN, instrText, SEPARATE, cache, END");

        assertEquals(STFldCharType.BEGIN,
                ((FldChar) children.get(0)).getFldCharType());

        Text instruction = (Text)
                ((jakarta.xml.bind.JAXBElement<?>) children.get(1)).getValue();
        assertEquals(" PAGE ", instruction.getValue());

        assertEquals(STFldCharType.SEPARATE,
                ((FldChar) children.get(2)).getFldCharType());

        Text cached = (Text)
                ((jakarta.xml.bind.JAXBElement<?>) children.get(3)).getValue();
        assertEquals("1", cached.getValue());

        assertEquals(STFldCharType.END,
                ((FldChar) children.get(4)).getFldCharType());
    }

    @Test
    @DisplayName("Style применяется к w:rPr run'а поля")
    void applyPageNumberRun_withStyle_appliesRPr() {
        TextStyle boldItalic = new TextStyle(
                null, null, true, true, null, null);

        P paragraph = applier.apply(
                paragraph(new PageNumberRun(boldItalic)));

        R run = pageNumberRunOf(paragraph);
        RPr rPr = run.getRPr();
        assertNotNull(rPr, "styled field run must have w:rPr");
        assertNotNull(rPr.getB(), "bold must be applied");
        assertNotNull(rPr.getI(), "italic must be applied");
    }

    @Test
    @DisplayName("Без style у run'а поля нет w:rPr")
    void applyPageNumberRun_withoutStyle_noRPr() {
        P paragraph = applier.apply(paragraph(new PageNumberRun(null)));

        R run = pageNumberRunOf(paragraph);
        assertNull(run.getRPr(),
                "null style must mean no individual formatting");
    }

    @Test
    @DisplayName("Порядок элементов сохраняется: text → поле → text")
    void applyPageNumberRun_preservesOrder() {
        ParagraphContent content = ParagraphContent.of(List.of(
                new TextRun("Страница ", null),
                new PageNumberRun(null),
                new TextRun(" из 10", null)
        ), emptySettings());

        P paragraph = applier.apply(content);

        List<Object> children = paragraph.getContent();
        assertEquals(3, children.size());
        assertInstanceOf(R.class, children.get(0));
        assertTrue(runHasPageField((R) children.get(1)));
        assertInstanceOf(R.class, children.get(2));
    }
}
