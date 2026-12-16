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
import org.docx4j.wml.FldChar;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.STFldCharType;
import org.docx4j.wml.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import jakarta.xml.bind.JAXBElement;
import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;

/**
 * Round-trip тест: поле {@code PAGE} внутри абзаца основного текста
 * проходит полный цикл «создать → сохранить → загрузить».
 *
 * <p>Проверяется, что после сохранения и перезагрузки DOCX-файла в теле
 * документа присутствует абзац с полным циклом поля {@code PAGE}
 * ({@code w:fldChar} BEGIN/SEPARATE/END + {@code w:instrText}).</p>
 */
@DisplayName("Round-trip: поле PAGE в абзаце")
class PageNumberInParagraphRoundTripTest {

    @Test
    @DisplayName("Поле PAGE в абзаце сохраняется и загружается заново")
    void pageNumberFieldSurvivesSaveAndReload(@TempDir Path tempDir)
            throws Exception {

        // 1. Создаём документ: абзац «Страница <PAGE>».
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.content().add(new ParagraphBuilder()
                .text("Страница ")
                .addPageNumber()
                .text(" из 10")
                .build());
        builder.apply();

        // 2. Сохраняем DOCX.
        File file = tempDir.resolve("page-number-in-paragraph.docx").toFile();
        context.getWordPackage().save(file);

        // Копия в target/test-docs для визуального просмотра.
        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Files.copy(
                file.toPath(),
                targetDir.resolve("page-number-in-paragraph.docx"),
                StandardCopyOption.REPLACE_EXISTING);

        // 3. Загружаем DOCX заново.
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        List<P> paragraphs = reloaded.getMainDocumentPart()
                .getJaxbElement().getBody().getContent().stream()
                .filter(o -> o instanceof P)
                .map(o -> (P) o)
                .toList();

        // 4. Находим абзац с полем PAGE и проверяем полный цикл поля.
        P withField = paragraphs.stream()
                .filter(PageNumberInParagraphRoundTripTest::hasPageField)
                .findFirst()
                .orElse(null);
        assertNotNull(withField,
                "paragraph with PAGE field should exist after reload");

        List<String> fieldInstructions = paragraphPageFieldInstructions(withField);
        assertEquals(List.of("PAGE"), fieldInstructions,
                "paragraph must contain exactly one PAGE field");
    }

    /** Проверяет наличие в абзаце поля с инструкцией PAGE. */
    private static boolean hasPageField(P paragraph) {
        return !paragraphPageFieldInstructions(paragraph).isEmpty();
    }

    /** Проверяет, что run содержит поле с инструкцией PAGE. */
    private static boolean isPageFieldRun(R run) {
        return runPageFieldInstructions(run).contains("PAGE");
    }

    /** Собирает инструкции всех полей PAGE абзаца (по w:instrText). */
    private static List<String> paragraphPageFieldInstructions(P paragraph) {
        List<String> instructions = new ArrayList<>();
        for (Object child : paragraph.getContent()) {
            if (child instanceof R run) {
                instructions.addAll(runPageFieldInstructions(run));
            }
        }
        return instructions;
    }

    /** Собирает инструкции всех полей PAGE в run'е (по w:instrText). */
    private static List<String> runPageFieldInstructions(R run) {
        List<String> instructions = new ArrayList<>();
        for (Object child : run.getContent()) {
            Object element = child;
            if (element instanceof JAXBElement<?> jaxb) {
                element = jaxb.getValue();
            }
            if (element instanceof Text text
                    && "PAGE".equals(text.getValue().trim())) {
                instructions.add("PAGE");
            }
        }
        return instructions;
    }

    @Test
    @DisplayName("После перезагрузки структура поля содержит BEGIN и END")
    void fieldStructureHasBeginAndEndAfterReload(@TempDir Path tempDir)
            throws Exception {

        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);
        builder.content().add(new ParagraphBuilder()
                .addPageNumber()
                .build());
        builder.apply();

        File file = tempDir.resolve("page-field-structure.docx").toFile();
        context.getWordPackage().save(file);

        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        R run = reloaded.getMainDocumentPart()
                .getJaxbElement().getBody().getContent().stream()
                .filter(o -> o instanceof P)
                .map(o -> (P) o)
                .flatMap(p -> p.getContent().stream())
                .filter(o -> o instanceof R)
                .map(o -> (R) o)
                .filter(PageNumberInParagraphRoundTripTest::isPageFieldRun)
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "PAGE field run not found after reload"));

        List<STFldCharType> types = run.getContent().stream()
                .map(org.docx4j.XmlUtils::unwrap)
                .filter(o -> o instanceof FldChar)
                .map(o -> ((FldChar) o).getFldCharType())
                .toList();

        assertTrue(types.contains(STFldCharType.BEGIN),
                "field must contain BEGIN fldChar");
        assertTrue(types.contains(STFldCharType.END),
                "field must contain END fldChar");
    }
}
