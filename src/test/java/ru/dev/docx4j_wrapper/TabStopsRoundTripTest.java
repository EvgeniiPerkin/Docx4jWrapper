package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.CTTabStop;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.STTabJc;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.enums.TabAlignment;

/**
 * Round-trip тест табуляторов: абзац «Начальник отдела ——— Перкин В.В.»
 * (правый табулятор + подчёркнутый tab-run) проходит полный цикл
 * «создать → сохранить → загрузить».
 *
 * <p>Проверяется, что после сохранения и перезагрузки DOCX-файла в
 * {@code w:pPr} присутствует {@code w:tabs} с позицией и выравниванием,
 * а подчёркнутый tab-run ({@code w:rPr/w:u} + {@code w:tab}) сохранён
 * в правильном порядке элементов.</p>
 */
@DisplayName("Round-trip: табуляторы абзаца")
class TabStopsRoundTripTest {

    @Test
    @DisplayName("w:tabs и подчёркнутый tab-run переживают сохранение и загрузку DOCX")
    void tabStopsSurviveSaveAndReload(@TempDir Path tempDir)
            throws Exception {

        // 1. Создаём документ: строка «должность ——— ФИО» на всю ширину.
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        builder.content().add(new ParagraphBuilder()
                .tabStop(BigInteger.valueOf(9350), TabAlignment.RIGHT)
                .text("Начальник отдела")
                .addTab(new TextStyleBuilder().underline().build())
                .text("Перкин В.В.")
                .build());

        // Контрольный абзац без табуляторов.
        builder.content().add(new ParagraphBuilder()
                .text("Обычный абзац без табуляторов")
                .build());

        builder.apply();

        // 2. Сохраняем DOCX.
        File file = tempDir.resolve("tab-stops.docx").toFile();
        context.getWordPackage().save(file);

        // Копия в target/test-docs для визуального просмотра в Word.
        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Files.copy(
                file.toPath(),
                targetDir.resolve("tab-stops.docx"),
                StandardCopyOption.REPLACE_EXISTING);

        // 3. Загружаем DOCX заново.
        WordprocessingMLPackage reloaded = WordprocessingMLPackage.load(file);
        List<P> paragraphs = reloaded.getMainDocumentPart()
                .getJaxbElement().getBody().getContent().stream()
                .filter(P.class::isInstance)
                .map(P.class::cast)
                .toList();

        assertEquals(2, paragraphs.size());

        // 4. Проверяем w:tabs первого абзаца.
        P tabParagraph = paragraphs.get(0);
        assertNotNull(tabParagraph.getPPr());
        assertNotNull(tabParagraph.getPPr().getTabs(),
                "w:tabs must survive save/reload");

        List<CTTabStop> tabs = tabParagraph.getPPr().getTabs().getTab();
        assertEquals(1, tabs.size());
        assertEquals(STTabJc.RIGHT, tabs.get(0).getVal());
        assertEquals(BigInteger.valueOf(9350), tabs.get(0).getPos());

        // 5. Проверяем порядок элементов: текст → tab-run → текст.
        List<Object> content = tabParagraph.getContent();
        assertEquals(3, content.size());

        R first = (R) content.get(0);
        assertTrue(textOf(first).startsWith("Начальник отдела"),
                "first run must contain the position text");

        R tabRun = (R) content.get(1);
        assertNotNull(tabRun.getRPr());
        assertNotNull(tabRun.getRPr().getU(),
                "tab run must keep its underline");
        assertEquals(1, tabRun.getContent().size());
        assertTrue(unwrap(tabRun.getContent().get(0)) instanceof R.Tab,
                "second run must contain w:tab");

        R last = (R) content.get(2);
        assertTrue(textOf(last).startsWith("Перкин В.В."),
                "third run must contain the name text");

        // 6. Абзац без табуляторов не получил w:tabs.
        org.docx4j.wml.PPr plainPPr = paragraphs.get(1).getPPr();
        assertTrue(plainPPr == null || plainPPr.getTabs() == null,
                "plain paragraph must not get w:tabs");
    }

    private static String textOf(R run) {
        StringBuilder text = new StringBuilder();
        for (Object child : run.getContent()) {
            if (unwrap(child) instanceof org.docx4j.wml.Text t) {
                text.append(t.getValue());
            }
        }
        return text.toString();
    }

    /** Снимает JAXBElement-обёртку: после перезагрузки дети run'ов
     *  ({@code w:t}, {@code w:tab}) приходят в JAXBElement-обёртках. */
    private static Object unwrap(Object value) {
        if (value instanceof jakarta.xml.bind.JAXBElement<?> element) {
            return element.getValue();
        }
        return value;
    }
}