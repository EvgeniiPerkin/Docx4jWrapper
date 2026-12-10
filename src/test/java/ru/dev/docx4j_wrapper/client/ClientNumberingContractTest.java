package ru.dev.docx4j_wrapper.client;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.NumberingDefinition;
import ru.dev.docx4j_wrapper.settings.NumberingLevel;
import ru.dev.docx4j_wrapper.settings.NumberingReference;
import ru.dev.docx4j_wrapper.settings.ParagraphSettings;
import ru.dev.docx4j_wrapper.settings.enums.LevelJustification;
import ru.dev.docx4j_wrapper.settings.enums.NumberSuffix;
import ru.dev.docx4j_wrapper.settings.enums.NumberingFormat;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;

/**
 * Имитация внешнего клиентского кода: публичный контракт модели нумерации.
 *
 * <p>Тест размещён в отдельном пакете {@code ru.dev.docx4j_wrapper.client}
 * и не имеет доступа к package-private членам библиотеки. Если любой из
 * типов цепочки ({@link NumberingLevel}, {@link NumberingDefinition},
 * {@link NumberingReference}, {@link ParagraphSettings}) или методов не
 * является {@code public}, тест не скомпилируется.</p>
 *
 * <p>Подтверждает, что клиент может собрать всю цепочку нумерации
 * напрямую из публичных классов — без билдеров и docx4j.</p>
 */
@DisplayName("Публичный контракт модели нумерации (имитация клиента)")
class ClientNumberingContractTest {

    @Test
    @DisplayName("Собирает цепочку нумерации и читает её через ParagraphSettings")
    void shouldBuildAndReadNumberingChain() {

        // 1. Уровень
        NumberingLevel level = new NumberingLevel(
                NumberingFormat.DECIMAL,
                "%1.",
                1,
                BigInteger.valueOf(720),
                BigInteger.valueOf(1080),
                NumberSuffix.TAB,
                LevelJustification.LEFT);

        // 2. Определение (один уровень)
        NumberingDefinition definition = new NumberingDefinition(
                List.of(level));

        // 3. Ссылка на уровень 0
        NumberingReference reference = new NumberingReference(definition, 0);

        // 4. Передаём в ParagraphSettings
        ParagraphSettings settings = new ParagraphSettings(
                ParagraphAlignment.LEFT,
                null, null, null, null, null, null,
                reference);

        // 5. Читаем getNumbering() и проверяем уровень и определение
        NumberingReference readBack = settings.getNumbering();
        assertNotNull(readBack, "numbering не должен быть null");
        assertEquals(0, readBack.getLevel(),
                "Уровень должен сохраниться");
        assertSame(definition, readBack.getDefinition(),
                "Определение должно сохраниться");
        assertEquals(1, readBack.getDefinition().getLevels().size(),
                "Определение должно содержать один уровень");
        assertEquals(NumberingFormat.DECIMAL,
                readBack.getDefinition().getLevels().get(0).getNumFormat(),
                "Формат уровня должен сохраниться");
    }
}
