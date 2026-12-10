package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.NumberingFormat;

@DisplayName("NumberingDefinition тесты")
public class NumberingDefinitionTest {

    // =====================================================================
    // 1. Граничные значения количества уровней
    // =====================================================================

    @Test
    @DisplayName("Принимает один уровень (нижняя граница)")
    void shouldAcceptOneLevel() {
        NumberingDefinition def = new NumberingDefinition(
                List.of(createLevel()));

        assertEquals(1, def.getLevels().size());
    }

    @Test
    @DisplayName("Принимает девять уровней (верхняя граница)")
    void shouldAcceptNineLevels() {
        NumberingDefinition def = new NumberingDefinition(
                List.of(levels(9)));

        assertEquals(9, def.getLevels().size());
    }

    @Test
    @DisplayName("Отклоняет пустой список (0 уровней)")
    void shouldRejectEmptyList() {
        assertThrows(IllegalArgumentException.class,
                () -> new NumberingDefinition(List.of()));
    }

    @Test
    @DisplayName("Отклоняет список из десяти уровней")
    void shouldRejectTenLevels() {
        assertThrows(IllegalArgumentException.class,
                () -> new NumberingDefinition(List.of(levels(10))));
    }

    // =====================================================================
    // 2. Null-проверки
    // =====================================================================

    @Test
    @DisplayName("Конструктор не принимает null вместо списка")
    void constructor_rejectsNullList() {
        assertThrows(NullPointerException.class,
                () -> new NumberingDefinition(null));
    }

    @Test
    @DisplayName("Конструктор не принимает null внутри списка")
    void constructor_rejectsNullElements() {
        List<NumberingLevel> levels = new ArrayList<>();
        levels.add(createLevel());
        levels.add(null);

        assertThrows(IllegalArgumentException.class,
                () -> new NumberingDefinition(levels));
    }

    // =====================================================================
    // 3. Защитное копирование и неизменяемость
    // =====================================================================

    @Test
    @DisplayName("Изменение исходного списка не меняет модель")
    void originalListModification_doesNotAffectModel() {
        List<NumberingLevel> levels = new ArrayList<>();
        levels.add(createLevel());

        NumberingDefinition def = new NumberingDefinition(levels);

        // Меняем исходный список после создания модели
        levels.add(createLevel());
        levels.remove(0);

        assertEquals(1, def.getLevels().size(),
                "Модель не должна зависеть от исходного списка");
    }

    @Test
    @DisplayName("Через геттер нельзя изменить список")
    void getter_returnsUnmodifiableList() {
        NumberingDefinition def = new NumberingDefinition(
                List.of(createLevel()));

        assertThrows(UnsupportedOperationException.class,
                () -> def.getLevels().add(createLevel()));
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private NumberingLevel createLevel() {
        return new NumberingLevel(
                NumberingFormat.DECIMAL,
                "%1.",
                1,
                BigInteger.valueOf(720),
                BigInteger.valueOf(1080),
                null,
                null);
    }

    private NumberingLevel[] levels(int count) {
        NumberingLevel[] result = new NumberingLevel[count];
        for (int i = 0; i < count; i++) {
            result[i] = createLevel();
        }
        return result;
    }
}
