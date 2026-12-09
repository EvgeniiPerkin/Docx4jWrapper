package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.PageLayoutBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.SectionSettings;
import ru.dev.docx4j_wrapper.settings.ValidationSettings;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.SectionBreak;
import ru.dev.docx4j_wrapper.settings.enums.ValidationMode;
import ru.dev.docx4j_wrapper.validation.LayoutValidator;
import ru.dev.docx4j_wrapper.validation.ValidationResult;

/**
 * Интеграционный тест: валидация макета через публичный API.
 *
 * <p>Проверяет, что пользователь может получить {@code List<SectionSettings>}
 * из {@link DocumentBuilder}, создать {@link ValidationSettings}, вызвать
 * {@link LayoutValidator} и получить {@link ValidationResult} — без обращения
 * к внутренним классам и docx4j.</p>
 *
 * <p>Сценарий демонстрирует разделение ответственности:</p>
 * <ul>
 *   <li>билдер (fail-fast) отклоняет отрицательные поля и неположительные
 *       размеры на этапе {@code apply()};</li>
 *   <li>валидатор (advisory) находит то, что билдер не проверяет — поля,
 *       не помещающиеся в страницу, и несогласованную ориентацию.</li>
 * </ul>
 */
class LayoutValidationIntegrationTest {

    @Test
    void validateLayoutThroughPublicApi() throws Exception {

        // -----------------------------------------------------------------
        // 1. Создание документа через публичный API
        // -----------------------------------------------------------------
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        // -----------------------------------------------------------------
        // 2. Секция 1: корректная (A4 portrait, поля 2 см)
        // -----------------------------------------------------------------
        builder.section()
                .id("section-1")
                .name("Титул")
                .pageSettings(PageLayoutBuilder.create()
                        .format(PageFormat.A4)
                        .orientation(Orientation.PORTRAIT)
                        .margins(2.0, 2.0, 2.0, 2.0)
                        .build())
                .apply();

        // -----------------------------------------------------------------
        // 3. Секция 2: поля не помещаются в страницу
        //    (top + bottom = 30 см > 29.7 см высоты A4)
        // -----------------------------------------------------------------
        builder.section()
                .id("section-2")
                .name("Основная часть")
                .sectionBreak(SectionBreak.NEXT_PAGE)
                .pageSettings(PageLayoutBuilder.create()
                        .format(PageFormat.A4)
                        .orientation(Orientation.PORTRAIT)
                        .margins(15.0, 15.0, 2.0, 2.0)
                        .build())
                .apply();

        // -----------------------------------------------------------------
        // 4. Получение модели через публичный API
        // -----------------------------------------------------------------
        List<SectionSettings> sections = builder.getSections();
        assertEquals(2, sections.size(),
                "Билдер должен содержать обе секции");

        // -----------------------------------------------------------------
        // 5. Валидация макета
        // -----------------------------------------------------------------
        ValidationSettings settings =
                new ValidationSettings(ValidationMode.STRICT);
        ValidationResult result =
                new LayoutValidator().validate(sections, settings);

        // -----------------------------------------------------------------
        // 6. Проверка результата
        // -----------------------------------------------------------------
        assertFalse(result.isValid(),
                "STRICT-режим с ошибкой должен дать невалидный результат");

        assertEquals(1, result.getErrors().size(),
                "Ожидалась ровно одна ошибка (поля секции 2)");
        assertTrue(result.getErrors().get(0).contains("высоты"),
                "Ошибка должна указывать на превышение высоты: "
                        + result.getErrors().get(0));
        assertTrue(result.getErrors().get(0).contains("section-2"),
                "Ошибка должна указывать на секцию section-2: "
                        + result.getErrors().get(0));

        // Секция 1 корректна — предупреждений быть не должно
        assertTrue(result.getWarnings().isEmpty(),
                "Предупреждений быть не должно: "
                        + result.getWarnings());
    }
}
