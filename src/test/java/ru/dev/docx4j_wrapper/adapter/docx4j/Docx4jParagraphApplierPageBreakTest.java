package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.docx4j.wml.Br;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.STBrType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.PageBreakRun;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.ParagraphContentElement;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.settings.ParagraphSettings;

/**
 * Тесты применения {@link PageBreakRun} в {@link Docx4jParagraphApplier}.
 *
 * Проверяем: создание run'а {@code w:r} с вложенным {@code w:br}
 * и типом {@code page}, отсутствие {@code w:rPr} и {@code w:sectPr}
 * у разрыва и сохранение порядка элементов «text → разрыв → text».
 */
@DisplayName("Тесты применения PageBreakRun")
class Docx4jParagraphApplierPageBreakTest {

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

    /** Извлекает run с разрывом страницы из Children абзаца. */
    private static R pageBreakRunOf(P paragraph) {
        for (Object child : paragraph.getContent()) {
            if (child instanceof R run && runHasPageBreak(run)) {
                return run;
            }
        }
        throw new AssertionError("page break run not found");
    }

    /** Проверяет, что run содержит {@code w:br} с типом {@code page}. */
    private static boolean runHasPageBreak(R run) {
        return run.getContent().stream()
                .filter(Br.class::isInstance)
                .map(Br.class::cast)
                .anyMatch(br -> br.getType() == STBrType.PAGE);
    }

    @Test
    @DisplayName("PageBreakRun создаёт run с вложенным w:br type=page")
    void applyPageBreakRun_createsRunWithPageBreak() {
        P paragraph = applier.apply(paragraph(new PageBreakRun()));

        R run = pageBreakRunOf(paragraph);

        List<Object> children = run.getContent();
        assertEquals(1, children.size(),
                "page break run must contain exactly one child");
        assertInstanceOf(Br.class, children.get(0));
        assertEquals(STBrType.PAGE, ((Br) children.get(0)).getType(),
                "w:br must have type=page");
    }

    @Test
    @DisplayName("У run'а разрыва нет w:rPr")
    void applyPageBreakRun_noRPr() {
        P paragraph = applier.apply(paragraph(new PageBreakRun()));

        R run = pageBreakRunOf(paragraph);

        assertNull(run.getRPr(),
                "page break run must not have individual formatting");
    }

    @Test
    @DisplayName("Разрыв не создаёт w:sectPr")
    void applyPageBreakRun_noSectPr() {
        P paragraph = applier.apply(paragraph(new PageBreakRun()));

        assertNull(paragraph.getPPr() == null
                        ? null : paragraph.getPPr().getSectPr(),
                "page break must not create w:sectPr");
        assertTrue(paragraph.getContent().stream()
                        .filter(R.class::isInstance)
                        .map(R.class::cast)
                        .filter(Docx4jParagraphApplierPageBreakTest::runHasPageBreak)
                        .allMatch(run -> run.getContent().size() == 1
                                && run.getContent().get(0) instanceof Br),
                "page break run must contain only w:br, no w:sectPr");
    }

    @Test
    @DisplayName("Порядок элементов сохраняется: text → разрыв → text")
    void applyPageBreakRun_preservesOrder() {
        ParagraphContent content = ParagraphContent.of(List.of(
                new TextRun("До разрыва", null),
                new PageBreakRun(),
                new TextRun("После разрыва", null)
        ), emptySettings());

        P paragraph = applier.apply(content);

        List<Object> children = paragraph.getContent();
        assertEquals(3, children.size());
        assertInstanceOf(R.class, children.get(0));
        assertTrue(runHasPageBreak((R) children.get(1)),
                "middle element must be the page break run");
        assertInstanceOf(R.class, children.get(2));

        assertNotNull(pageBreakRunOf(paragraph));
    }
}
