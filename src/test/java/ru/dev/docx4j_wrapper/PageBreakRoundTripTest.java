package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.Br;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.STBrType;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.Tc;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.TableBuilder;
import ru.dev.docx4j_wrapper.builder.TableCellBuilder;
import ru.dev.docx4j_wrapper.builder.TableRowBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;

/**
 * Round-trip тест: разрыв страницы ({@code w:br type="page"}) проходит
 * полный цикл «создать → сохранить → загрузить».
 *
 * <p>Проверяется, что после сохранения и перезагрузки DOCX-файла в теле
 * документа присутствует run с {@code w:br} и типом {@code page},
 * порядок текста до и после разрыва сохранён, а разрыв внутри ячейки
 * таблицы выживает после перезагрузки.</p>
 */
@DisplayName("Round-trip: разрыв страницы")
class PageBreakRoundTripTest {

    @Test
    @DisplayName("Разрыв страницы между текстами сохраняется и загружается заново")
    void pageBreakSurvivesSaveAndReload(@TempDir Path tempDir)
            throws Exception {

        // 1. Создаём документ: абзац «До разрыва <PAGE BREAK> После разрыва».
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.content().add(new ParagraphBuilder()
                .text("До разрыва")
                .addPageBreak()
                .text("После разрыва")
                .build());
        builder.apply();

        // 2. Сохраняем DOCX.
        File file = tempDir.resolve("page-break.docx").toFile();
        context.getWordPackage().save(file);

        // Копия в target/test-docs для визуального просмотра.
        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Files.copy(
                file.toPath(),
                targetDir.resolve("page-break.docx"),
                StandardCopyOption.REPLACE_EXISTING);

        // 3. Загружаем DOCX заново.
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        P paragraph = reloaded.getMainDocumentPart()
                .getJaxbElement().getBody().getContent().stream()
                .filter(o -> o instanceof P)
                .map(o -> (P) o)
                .filter(PageBreakRoundTripTest::hasPageBreak)
                .findFirst()
                .orElse(null);
        assertNotNull(paragraph,
                "paragraph with page break should exist after reload");

        // 4. Проверяем наличие w:br с типом PAGE и порядок элементов.
        assertEquals(1, countPageBreaks(paragraph),
                "paragraph must contain exactly one page break");
        assertEquals("До разрыва", textBeforePageBreak(paragraph),
                "text before the break must be preserved");
        assertEquals("После разрыва", textAfterPageBreak(paragraph),
                "text after the break must be preserved");
    }

    @Test
    @DisplayName("Разрыв страницы внутри ячейки таблицы сохраняется")
    void pageBreakInTableCellSurvivesSaveAndReload(@TempDir Path tempDir)
            throws Exception {

        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.content().add(new TableBuilder()
                .add(new TableRowBuilder()
                        .add(new TableCellBuilder()
                                .add(new ParagraphBuilder()
                                        .text("До")
                                        .addPageBreak()
                                        .text("После")
                                        .build())
                                .build())
                        .build())
                .build());
        builder.apply();

        File file = tempDir.resolve("page-break-in-table.docx").toFile();
        context.getWordPackage().save(file);

        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        Tbl table = reloaded.getMainDocumentPart()
                .getJaxbElement().getBody().getContent().stream()
                .map(org.docx4j.XmlUtils::unwrap)
                .filter(Tbl.class::isInstance)
                .map(Tbl.class::cast)
                .findFirst()
                .orElse(null);
        assertNotNull(table, "table must exist after reload");

        List<P> cellParagraphs = table.getContent().stream()
                .map(org.docx4j.XmlUtils::unwrap)
                .filter(org.docx4j.wml.Tr.class::isInstance)
                .map(o -> (org.docx4j.wml.Tr) o)
                .flatMap(tr -> tr.getContent().stream())
                .map(org.docx4j.XmlUtils::unwrap)
                .filter(Tc.class::isInstance)
                .map(o -> (Tc) o)
                .flatMap(tc -> tc.getContent().stream())
                .map(org.docx4j.XmlUtils::unwrap)
                .filter(P.class::isInstance)
                .map(o -> (P) o)
                .toList();

        assertTrue(cellParagraphs.stream().anyMatch(PageBreakRoundTripTest::hasPageBreak),
                "paragraph inside table cell must keep the page break after reload");
    }

    /** Проверяет наличие в абзаце хотя бы одного {@code w:br type=page}. */
    private static boolean hasPageBreak(P paragraph) {
        return countPageBreaks(paragraph) > 0;
    }

    /** Считает количество {@code w:br type=page} в абзаце. */
    private static int countPageBreaks(P paragraph) {
        int count = 0;
        for (Object child : paragraph.getContent()) {
            if (child instanceof R run) {
                for (Object grandChild : run.getContent()) {
                    Object element = grandChild;
                    if (element instanceof jakarta.xml.bind.JAXBElement<?> jaxb) {
                        element = jaxb.getValue();
                    }
                    if (element instanceof Br br
                            && br.getType() == STBrType.PAGE) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    /** Собирает текст run'ов, идущих до разрыва. */
    private static String textBeforePageBreak(P paragraph) {
        return textAroundPageBreak(paragraph, true);
    }

    /** Собирает текст run'ов, идущих после разрыва. */
    private static String textAfterPageBreak(P paragraph) {
        return textAroundPageBreak(paragraph, false);
    }

    private static String textAroundPageBreak(P paragraph, boolean before) {
        List<String> parts = new ArrayList<>();
        boolean breakSeen = false;
        for (Object child : paragraph.getContent()) {
            if (child instanceof R run) {
                if (runContainsPageBreak(run)) {
                    breakSeen = true;
                    continue;
                }
                if (breakSeen != before) {
                    for (Object grandChild : run.getContent()) {
                        Object element = grandChild;
                        if (element instanceof jakarta.xml.bind.JAXBElement<?> jaxb) {
                            element = jaxb.getValue();
                        }
                        if (element instanceof org.docx4j.wml.Text text
                                && text.getValue() != null) {
                            parts.add(text.getValue());
                        }
                    }
                }
            }
        }
        return String.join("", parts);
    }

    /** Проверяет, содержит ли run {@code w:br type=page}. */
    private static boolean runContainsPageBreak(R run) {
        return run.getContent().stream()
                .map(org.docx4j.XmlUtils::unwrap)
                .anyMatch(o -> o instanceof Br br
                        && br.getType() == STBrType.PAGE);
    }
}
