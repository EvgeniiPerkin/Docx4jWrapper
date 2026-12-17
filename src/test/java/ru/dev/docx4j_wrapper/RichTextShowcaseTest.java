package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTextReplacer;
import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.TextStyleBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.SpecialCharacter;
import ru.dev.docx4j_wrapper.settings.enums.TextVerticalAlignment;
import ru.dev.docx4j_wrapper.settings.enums.UnderlineType;
import ru.dev.docx4j_wrapper.template.FormattedValue;
import ru.dev.docx4j_wrapper.template.TemplateReplacements;

/**
 * Витрина всего нового функционала (этапы 1–4): символьное
 * форматирование, спецсимволы, разметка textMarkup. Документ
 * сохраняется в target/test-docs/richtext-showcase.docx для
 * визуального просмотра.
 */
@DisplayName("Витрина символьного форматирования")
class RichTextShowcaseTest {

    private static String nbsp() {
        return new String(Character.toChars(
                SpecialCharacter.NON_BREAKING_SPACE.getCodePoint()));
    }

    private static TextStyle style() {
        return new TextStyleBuilder().fontSize(12).build();
    }

    @Test
    @DisplayName("документ со всеми возможностями сохраняется в target/test-docs")
    void showcase() throws Exception {
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        // Заголовок
        builder.content().add(new ParagraphBuilder()
                .text("Витрина символьного форматирования",
                        new TextStyleBuilder().fontSize(20).bold().build())
                .build());

        // Этап 1: символьное форматирование
        builder.content().add(new ParagraphBuilder()
                .text("1. Свойства run: ",
                        new TextStyleBuilder().fontSize(12).bold().build())
                .text("зачёркивание",
                        new TextStyleBuilder().fontSize(12)
                                .strikethrough().build())
                .text(nbsp())
                .text("двойное зачёркивание",
                        new TextStyleBuilder().fontSize(12)
                                .doubleStrikethrough().build())
                .text(nbsp())
                .text("выделение",
                        new TextStyleBuilder().fontSize(12)
                                .highlight("yellow").build())
                .text(nbsp())
                .text("подчёркивание типом",
                        new TextStyleBuilder().fontSize(12)
                                .underlineType(UnderlineType.DOUBLE).build())
                .text(nbsp())
                .text("нижний",
                        new TextStyleBuilder().fontSize(12)
                                .verticalAlignment(TextVerticalAlignment.SUBSCRIPT)
                                .build())
                .text(nbsp())
                .text("верхний",
                        new TextStyleBuilder().fontSize(12)
                                .verticalAlignment(TextVerticalAlignment.SUPERSCRIPT)
                                .build())
                .build());

        // Этап 2: спецсимволы
        builder.content().add(new ParagraphBuilder()
                .text("2. Спецсимволы: ",
                        new TextStyleBuilder().fontSize(12).bold().build())
                .text("NBSP между", style())
                .addSpecialCharacter(SpecialCharacter.NON_BREAKING_SPACE)
                .text("слов — неразрывно; ")
                .text("тире", style())
                .addSpecialCharacter(SpecialCharacter.EM_DASH)
                .text(" ")
                .text("среднее тре", style())
                .addSpecialCharacter(SpecialCharacter.EN_DASH)
                .text("; ")
                .text("узкий пробел", style())
                .addSpecialCharacter(SpecialCharacter.THIN_SPACE)
                .addSpecialCharacter(SpecialCharacter.NON_BREAKING_SPACE)
                .text("здесь")
                .build());

        // Этап 4: декларативная разметка
        builder.content().add(new ParagraphBuilder()
                .text("3. Разметка: ")
                .textMarkup(
                        "Обычный, {+b}жирный{/b}, {+i}курсив{/i}, "
                                + "{+b}{+i}жирно-курсивный{/i}{/b}, "
                                + "{+color=FF0000}красный{/color}, "
                                + "{+u}подчёркнутый{/u}, "
                                + "{+size=16}крупный{/size}, "
                                + "цена {{не тег}}, символ {mdash} в тексте")
                .build());

        // Вложенность в разметке
        builder.content().add(new ParagraphBuilder()
                .text("4. Вложенность: ")
                .textMarkup("{+b}жирный {+color=0070C0}синим{/color}"
                        + " снова жирный{/b}")
                .build());

        // Плейсхолдеры: два форматированных значения и одна простая
        // замена (этап 3)
        builder.content().add(new ParagraphBuilder()
                .text("5. Плейсхолдер: договор № ")
                .text("{{contract}}")
                .text(" от ")
                .text("{{date}}")
                .text(", покупатель — ")
                .text("{{customer}}")
                .build());

        builder.apply();

        int replacements = new Docx4jTextReplacer(
                context.getWordPackage(),
                TemplateReplacements.ofFormatted(new java.util.LinkedHashMap<String,
                        FormattedValue>() {{
                    put("contract", new FormattedValue("125-А",
                            new TextStyleBuilder().fontSize(12)
                                    .bold().build()));
                    // Простая замена без стиля
                    put("date", new FormattedValue("17.12.2026", null));
                    put("customer", new FormattedValue("Иванов И.И.",
                            new TextStyleBuilder().fontSize(12)
                                    .color("0070C0").italic().build()));
                }}))
                .replace();
        assertTrue(replacements == 3,
                "Ожидалось 3 замены, выполнено: " + replacements);

        // Сохранение в target/test-docs
        Path targetDir = Path.of("target", "test-docs");
        Files.createDirectories(targetDir);
        Path file = targetDir.resolve("richtext-showcase.docx");
        try (FileOutputStream out = new FileOutputStream(file.toFile())) {
            context.getWordPackage().save(out);
        }

        assertTrue(Files.size(file) > 0,
                "Файл витрины должен быть непустым");
    }
}