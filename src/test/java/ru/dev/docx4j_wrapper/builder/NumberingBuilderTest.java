package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.NumberingDefinition;
import ru.dev.docx4j_wrapper.settings.NumberingLevel;
import ru.dev.docx4j_wrapper.settings.enums.LevelJustification;
import ru.dev.docx4j_wrapper.settings.enums.NumberSuffix;
import ru.dev.docx4j_wrapper.settings.enums.NumberingFormat;

@DisplayName("NumberingBuilder тесты")
public class NumberingBuilderTest {

    // =====================================================================
    // 1. create()
    // =====================================================================

    @Test
    @DisplayName("create() возвращает builder")
    void create_returnsBuilder() {
        NumberingBuilder builder = NumberingBuilder.create();
        assertNotNull(builder);
    }

    // =====================================================================
    // 2. build() — один уровень со всеми свойствами
    // =====================================================================

    @Test
    @DisplayName("build() возвращает NumberingDefinition с одним уровнем")
    void build_singleLevel() {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .levelText("%1.")
                    .start(1)
                    .numberPosition(BigInteger.valueOf(720))
                    .textIndent(BigInteger.valueOf(1080))
                    .suffix(NumberSuffix.TAB)
                    .justification(LevelJustification.LEFT)
                .build();

        assertEquals(1, def.getLevels().size());
        NumberingLevel level = def.getLevels().get(0);
        assertEquals(NumberingFormat.DECIMAL, level.getNumFormat());
        assertEquals("%1.", level.getLevelText());
        assertEquals(Integer.valueOf(1), level.getStart());
        assertEquals(BigInteger.valueOf(720), level.getNumberPosition());
        assertEquals(BigInteger.valueOf(1080), level.getTextIndent());
        assertEquals(NumberSuffix.TAB, level.getSuffix());
        assertEquals(LevelJustification.LEFT, level.getJustification());
    }

    // =====================================================================
    // 3. build() — несколько уровней
    // =====================================================================

    @Test
    @DisplayName("build() возвращает NumberingDefinition с двумя уровнями")
    void build_multipleLevels() {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .levelText("%1.")
                    .numberPosition(BigInteger.valueOf(720))
                    .textIndent(BigInteger.valueOf(1080))
                    .suffix(NumberSuffix.TAB)
                .level(1)
                    .numFormat(NumberingFormat.DECIMAL)
                    .levelText("%1.%2.")
                    .numberPosition(BigInteger.valueOf(1440))
                    .textIndent(BigInteger.valueOf(1800))
                    .suffix(NumberSuffix.TAB)
                .build();

        assertEquals(2, def.getLevels().size());

        NumberingLevel level0 = def.getLevels().get(0);
        assertEquals("%1.", level0.getLevelText());
        assertEquals(BigInteger.valueOf(720), level0.getNumberPosition());

        NumberingLevel level1 = def.getLevels().get(1);
        assertEquals("%1.%2.", level1.getLevelText());
        assertEquals(BigInteger.valueOf(1440), level1.getNumberPosition());
        assertNull(level1.getStart(), "Незаданное свойство должно быть null");
    }

    // =====================================================================
    // 4. Повторный level(n) — возврат к уже выбранному уровню
    // =====================================================================

    @Test
    @DisplayName("Повторный level(n) возвращает к тому же уровню и сохраняет свойства")
    void repeatedLevel_returnsToSameLevel() {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .levelText("%1.")
                .level(1)
                    .numFormat(NumberingFormat.LOWER_LETTER)
                .level(0)
                    .start(5)
                    .suffix(NumberSuffix.SPACE)
                .build();

        assertEquals(2, def.getLevels().size());

        NumberingLevel level0 = def.getLevels().get(0);
        assertEquals(NumberingFormat.DECIMAL, level0.getNumFormat());
        assertEquals("%1.", level0.getLevelText());
        assertEquals(Integer.valueOf(5), level0.getStart());
        assertEquals(NumberSuffix.SPACE, level0.getSuffix());

        NumberingLevel level1 = def.getLevels().get(1);
        assertEquals(NumberingFormat.LOWER_LETTER, level1.getNumFormat());
    }

    // =====================================================================
    // 5. Пропущенные уровни запрещены
    // =====================================================================

    @Test
    @DisplayName("build() отклоняет пропущенные уровни (0 и 2 без 1)")
    void skippedLevel_throws() {
        assertThrows(IllegalStateException.class,
                () -> NumberingBuilder.create()
                        .level(0)
                            .numFormat(NumberingFormat.DECIMAL)
                        .level(2)
                            .numFormat(NumberingFormat.LOWER_LETTER)
                        .build());
    }

    @Test
    @DisplayName("build() отклоняет уровень, не начиная с 0")
    void levelNotStartingFromZero_throws() {
        assertThrows(IllegalStateException.class,
                () -> NumberingBuilder.create()
                        .level(1)
                            .numFormat(NumberingFormat.DECIMAL)
                        .build());
    }

    // =====================================================================
    // 6. Ограничения на количество уровней
    // =====================================================================

    @Test
    @DisplayName("build() отклоняет пустой билдер (нет уровней)")
    void noLevels_throws() {
        assertThrows(IllegalStateException.class,
                () -> NumberingBuilder.create().build());
    }

    @Test
    @DisplayName("build() принимает 9 уровней")
    void nineLevels_ok() {
        NumberingBuilder builder = NumberingBuilder.create();
        for (int i = 0; i < 9; i++) {
            builder.level(i).numFormat(NumberingFormat.DECIMAL);
        }

        NumberingDefinition def = builder.build();

        assertEquals(9, def.getLevels().size());
    }

    @Test
    @DisplayName("level(9) отклоняется (индекс вне диапазона 0–8)")
    void levelIndexAboveMax_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> NumberingBuilder.create().level(9));
    }

    @Test
    @DisplayName("level(-1) отклоняется (индекс вне диапазона 0–8)")
    void levelIndexNegative_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> NumberingBuilder.create().level(-1));
    }

    // =====================================================================
    // 7. Валидация отступов
    // =====================================================================

    @Test
    @DisplayName("build() отклоняет textIndent < numberPosition")
    void textIndentLessThanNumberPosition_throws() {
        assertThrows(IllegalStateException.class,
                () -> NumberingBuilder.create()
                        .level(0)
                            .numFormat(NumberingFormat.DECIMAL)
                            .numberPosition(BigInteger.valueOf(1080))
                            .textIndent(BigInteger.valueOf(720))
                        .build());
    }

    @Test
    @DisplayName("build() допускает textIndent == numberPosition")
    void textIndentEqualsNumberPosition_ok() {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .numberPosition(BigInteger.valueOf(720))
                    .textIndent(BigInteger.valueOf(720))
                .build();

        assertEquals(1, def.getLevels().size());
        assertEquals(BigInteger.valueOf(720),
                def.getLevels().get(0).getTextIndent());
    }

    @Test
    @DisplayName("build() допускает textIndent > numberPosition")
    void textIndentGreaterThanNumberPosition_ok() {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .numberPosition(BigInteger.valueOf(720))
                    .textIndent(BigInteger.valueOf(1080))
                .build();

        assertEquals(1, def.getLevels().size());
    }

    @Test
    @DisplayName("build() допускает частичную спецификацию: только textIndent")
    void onlyTextIndent_ok() {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .textIndent(BigInteger.valueOf(1080))
                .build();

        NumberingLevel level = def.getLevels().get(0);
        assertEquals(BigInteger.valueOf(1080), level.getTextIndent());
        assertNull(level.getNumberPosition());
    }

    @Test
    @DisplayName("build() допускает частичную спецификацию: только numberPosition")
    void onlyNumberPosition_ok() {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .numberPosition(BigInteger.valueOf(720))
                .build();

        NumberingLevel level = def.getLevels().get(0);
        assertEquals(BigInteger.valueOf(720), level.getNumberPosition());
        assertNull(level.getTextIndent());
    }

    // =====================================================================
    // 8. Null-проверки свойств
    // =====================================================================

    @Test
    @DisplayName("Свойства не принимают null")
    void nullProperty_throws() {
        NumberingBuilder.LevelBuilder level =
                NumberingBuilder.create().level(0);

        assertThrows(NullPointerException.class,
                () -> level.numFormat(null));
        assertThrows(NullPointerException.class,
                () -> level.levelText(null));
        assertThrows(NullPointerException.class,
                () -> level.numberPosition(null));
        assertThrows(NullPointerException.class,
                () -> level.textIndent(null));
        assertThrows(NullPointerException.class,
                () -> level.suffix(null));
        assertThrows(NullPointerException.class,
                () -> level.justification(null));
    }
}
