package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigInteger;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.NumberingFormat;

@DisplayName("NumberingReference тесты")
public class NumberingReferenceTest {

    // =====================================================================
    // 1. Null-проверки
    // =====================================================================

    @Test
    @DisplayName("Конструктор не принимает null вместо definition")
    void constructor_rejectsNullDefinition() {
        assertThrows(NullPointerException.class,
                () -> new NumberingReference(null, 0));
    }

    // =====================================================================
    // 2. Диапазон level
    // =====================================================================

    @Test
    @DisplayName("Отклоняет отрицательный level")
    void shouldRejectNegativeLevel() {
        assertThrows(IllegalArgumentException.class,
                () -> new NumberingReference(definition(9), -1));
    }

    @Test
    @DisplayName("Отклоняет level выше 8")
    void shouldRejectLevelAboveMax() {
        assertThrows(IllegalArgumentException.class,
                () -> new NumberingReference(definition(9), 9));
    }

    @Test
    @DisplayName("Принимает level 0 (нижняя граница)")
    void shouldAcceptLevelZero() {
        NumberingReference ref = new NumberingReference(definition(9), 0);

        assertEquals(0, ref.getLevel());
    }

    @Test
    @DisplayName("Принимает level 8 (верхняя граница)")
    void shouldAcceptLevelEight() {
        NumberingReference ref = new NumberingReference(definition(9), 8);

        assertEquals(8, ref.getLevel());
    }

    // =====================================================================
    // 3. level не превышает количество уровней в definition
    // =====================================================================

    @Test
    @DisplayName("Отклоняет level, превышающий количество уровней в definition")
    void shouldRejectLevelExceedingDefinitionSize() {
        // Определение с тремя уровнями: допустимы только 0, 1, 2
        NumberingDefinition def = definition(3);

        assertThrows(IllegalArgumentException.class,
                () -> new NumberingReference(def, 3));
    }

    @Test
    @DisplayName("Принимает level, равный последнему индексу definition")
    void shouldAcceptLevelEqualToLastIndex() {
        // Определение с тремя уровнями: level 2 — последний допустимый
        NumberingReference ref = new NumberingReference(definition(3), 2);

        assertEquals(2, ref.getLevel());
    }

    // =====================================================================
    // 4. Сохранение значений и неизменяемость
    // =====================================================================

    @Test
    @DisplayName("Сохраняет definition и level")
    void shouldStoreDefinitionAndLevel() {
        NumberingDefinition def = definition(3);

        NumberingReference ref = new NumberingReference(def, 1);

        assertSame(def, ref.getDefinition());
        assertEquals(1, ref.getLevel());
    }

    @Test
    @DisplayName("Все поля модели final (неизменяемость)")
    void shouldHaveAllFinalFields() {
        for (Field field : NumberingReference.class.getDeclaredFields()) {
            assertTrue(
                    Modifier.isFinal(field.getModifiers()),
                    "Поле " + field.getName() + " должно быть final");
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private NumberingDefinition definition(int levelCount) {
        NumberingLevel[] levels = new NumberingLevel[levelCount];
        for (int i = 0; i < levelCount; i++) {
            levels[i] = new NumberingLevel(
                    NumberingFormat.DECIMAL,
                    "%" + (i + 1) + ".",
                    1,
                    BigInteger.valueOf(720),
                    BigInteger.valueOf(1080),
                    null,
                    null);
        }
        return new NumberingDefinition(List.of(levels));
    }
}
