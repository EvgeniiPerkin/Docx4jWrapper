package ru.dev.docx4j_wrapper.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.MarginSettings;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.SectionSettings;
import ru.dev.docx4j_wrapper.settings.ValidationSettings;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.SectionBreak;
import ru.dev.docx4j_wrapper.settings.enums.ValidationMode;
import ru.dev.docx4j_wrapper.validation.LayoutValidator;
import ru.dev.docx4j_wrapper.validation.ValidationResult;

/**
 * Имитация внешнего клиентского кода: используется только публичный API.
 *
 * <p>Тест размещён в отдельном пакете {@code ru.dev.docx4j_wrapper.client}
 * и не имеет доступа к package-private членам библиотеки. Если любой из
 * типов или методов публичного контракта ({@link LayoutValidator},
 * {@link ValidationResult}, классы настроек) не является {@code public},
 * тест не скомпилируется.</p>
 *
 * <p>Модель собирается напрямую из публичных классов настроек — без
 * билдеров и docx4j. Это второй путь клиента получить
 * {@code List<SectionSettings>} (первый — {@code DocumentBuilder.getSections()}).</p>
 */
@DisplayName("Публичный контракт валидатора (имитация клиента)")
class ClientApiContractTest {

    @Test
    @DisplayName("Валидирует модель и возвращает результат через публичный API")
    void shouldValidateModelThroughPublicApi() {

        // Корректная секция: A4 portrait, поля 2 см
        PageSettings validPage = new PageSettings(
                PageFormat.A4,
                Orientation.PORTRAIT,
                new PageSizeSettings(PageFormat.A4, 21.0, 29.7),
                new MarginSettings(2.0, 2.0, 2.0, 2.0, false),
                null, null, null, null);
        SectionSettings validSection = new SectionSettings(
                "valid-section", null, SectionBreak.NEXT_PAGE, 1, validPage);

        // Секция с логическим противоречием:
        // верхнее + нижнее поле = 30 см > 29.7 см высоты A4
        PageSettings invalidPage = new PageSettings(
                PageFormat.A4,
                Orientation.PORTRAIT,
                new PageSizeSettings(PageFormat.A4, 21.0, 29.7),
                new MarginSettings(15.0, 15.0, 2.0, 2.0, false),
                null, null, null, null);
        SectionSettings invalidSection = new SectionSettings(
                "invalid-section", null, SectionBreak.NEXT_PAGE, 2, invalidPage);

        ValidationResult result = new LayoutValidator().validate(
                List.of(validSection, invalidSection),
                new ValidationSettings(ValidationMode.STRICT));

        assertFalse(result.isValid(),
                "STRICT-режим с ошибкой должен дать невалидный результат");
        assertEquals(1, result.getErrors().size(),
                "Ожидалась ровно одна ошибка (поля второй секции)");
        assertTrue(result.getErrors().get(0).contains("invalid-section"),
                "Ошибка должна указывать на секцию: "
                        + result.getErrors().get(0));
        assertTrue(result.getWarnings().isEmpty(),
                "Предупреждений быть не должно: " + result.getWarnings());
    }
}
