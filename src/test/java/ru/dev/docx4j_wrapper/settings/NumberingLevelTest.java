package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.LevelJustification;
import ru.dev.docx4j_wrapper.settings.enums.NumberSuffix;
import ru.dev.docx4j_wrapper.settings.enums.NumberingFormat;

@DisplayName("NumberingLevel тесты")
public class NumberingLevelTest {

    // =====================================================================
    // 1. Сохранение значений
    // =====================================================================

    @Test
    @DisplayName("Сохраняет все семь полей")
    void shouldStoreAllFields() {
        NumberingLevel level = new NumberingLevel(
                NumberingFormat.DECIMAL,
                "%1.",
                1,
                BigInteger.valueOf(720),
                BigInteger.valueOf(1080),
                NumberSuffix.TAB,
                LevelJustification.LEFT);

        assertEquals(NumberingFormat.DECIMAL, level.getNumFormat());
        assertEquals("%1.", level.getLevelText());
        assertEquals(Integer.valueOf(1), level.getStart());
        assertEquals(BigInteger.valueOf(720), level.getNumberPosition());
        assertEquals(BigInteger.valueOf(1080), level.getTextIndent());
        assertEquals(NumberSuffix.TAB, level.getSuffix());
        assertEquals(LevelJustification.LEFT, level.getJustification());
    }

    // =====================================================================
    // 2. Null для необязательных полей
    // =====================================================================

    @Test
    @DisplayName("Допускает null для всех полей независимо")
    void shouldSupportNullForAllFields() {
        NumberingLevel level = new NumberingLevel(
                null, null, null, null, null, null, null);

        assertNull(level.getNumFormat());
        assertNull(level.getLevelText());
        assertNull(level.getStart());
        assertNull(level.getNumberPosition());
        assertNull(level.getTextIndent());
        assertNull(level.getSuffix());
        assertNull(level.getJustification());
    }

    @Test
    @DisplayName("Допускает частичную спецификацию (только часть полей)")
    void shouldSupportPartialSpecification() {
        NumberingLevel level = new NumberingLevel(
                NumberingFormat.BULLET,
                "•",
                null,
                BigInteger.valueOf(720),
                null,
                null,
                null);

        assertEquals(NumberingFormat.BULLET, level.getNumFormat());
        assertEquals("•", level.getLevelText());
        assertNull(level.getStart());
        assertEquals(BigInteger.valueOf(720), level.getNumberPosition());
        assertNull(level.getTextIndent());
        assertNull(level.getSuffix());
        assertNull(level.getJustification());
    }

    // =====================================================================
    // 3. Неизменяемость
    // =====================================================================

    @Test
    @DisplayName("Все поля модели final (неизменяемость)")
    void shouldHaveAllFinalFields() {
        for (Field field : NumberingLevel.class.getDeclaredFields()) {
            assertTrue(
                    Modifier.isFinal(field.getModifiers()),
                    "Поле " + field.getName() + " должно быть final");
        }
    }
}
