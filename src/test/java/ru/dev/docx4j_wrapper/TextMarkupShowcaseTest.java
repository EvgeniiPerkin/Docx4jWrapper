package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;

/**
 * Витрина всех возможностей разметки {@code textMarkup}:
 * теги форматирования, вложенность, именованные спецсимволы
 * (включая {@code {nbhyph}}), юникод-escape {@code {u+XXXX}},
 * экранирование скобок. Документ сохраняется в
 * {@code target/test-docs/text-markup-showcase.docx} для
 * визуального контроля в Word.
 */
@DisplayName("Витрина разметки textMarkup")
class TextMarkupShowcaseTest {

    @Test
    @DisplayName("документ со всеми возможностями разметки сохраняется в target/test-docs")
    void showcase() throws Exception {
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        // Заголовок
        builder.content().add(new ParagraphBuilder()
                .text("Витрина разметки textMarkup",
                        new TextStyleBuilder().fontSize(20).bold().build())
                .build());

        // 1. Теги форматирования
        builder.content().add(new ParagraphBuilder()
                .textMarkup(
                        "1. Теги: {+b}жирный{/b}, {+i}курсив{/i}, "
                                + "{+u}подчёркнутый{/u}, {+s}зачёркнутый{/s}, "
                                + "H{+sub}2{/sub}O, x{+sup}2{/sup}, "
                                + "{+color=FF0000}красный{/color}, "
                                + "{+size=16}крупный{/size}")
                .build());

        // 2. Вложенность и комбинации
        builder.content().add(new ParagraphBuilder()
                .textMarkup(
                        "2. Вложенность: {+b}жирный {+color=0070C0}синим{/color}"
                                + " снова жирный{/b}; "
                                + "{+b}{+i}{+u}все сразу{/u}{/i}{/b}")
                .build());

        // 3. Именованные спецсимволы
        builder.content().add(new ParagraphBuilder()
                .textMarkup(
                        "3. Спецсимволы: неразрывный{nbsp}пробел{nbsp}не"
                                + " разрывается; неразрывный{nbhyph}дефис"
                                + " не даёт переноса слова; длинное{mdash}тире,"
                                + " короткое{ndash}тире; широкий{emsp}пробел,"
                                + " полукегельный{ensp}пробел,"
                                + " тонкий{thinsp}пробел")
                .build());

        // 4. Юникод-escape {u+XXXX}
        builder.content().add(new ParagraphBuilder()
                .textMarkup(
                        "4. Юникод-escape: мягкий перенос сло{u+00AD}во "
                                + "(невидим, перенос по требованию); "
                                + "невидимый пробел текст{u+200B}без "
                                + "пробела; символ вне BMP: {u+1F600}; "
                                + "латиница с ударением caf{u+E9}; "
                                + "тот же неразрывный дефис через escape: "
                                + "не{u+2011}разрывный")
                .build());

        // 5. Экранирование скобок
        builder.content().add(new ParagraphBuilder()
                .textMarkup(
                        "5. Экранирование: литеральные скобки {{так}} и "
                                + "одиночная } — текст; плейсхолдер шаблона "
                                + "{{contract}} виден как есть")
                .build());

        builder.apply();

        // Сохранение в target/test-docs
        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Path file = targetDir.resolve("text-markup-showcase.docx");
        try (FileOutputStream out = new FileOutputStream(file.toFile())) {
            context.getWordPackage().save(out);
        }

        assertTrue(Files.size(file) > 0,
                "Файл витрины должен быть непустым");
    }
}