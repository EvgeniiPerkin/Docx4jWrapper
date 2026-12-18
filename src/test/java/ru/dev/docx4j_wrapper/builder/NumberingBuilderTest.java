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

    // =====================================================================
    // Отступы в сантиметрах (numberPositionCm / textIndentCm / listIndentation)
    // =====================================================================

    @Test
    @DisplayName("numberPositionCm/textIndentCm конвертируют см в twips")
    void cmMethods_convertToTwips() {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .numberPositionCm(0.5)
                    .textIndentCm(1.25)
                .build();

        NumberingLevel level = def.getLevels().get(0);
        assertEquals(BigInteger.valueOf(283), level.getNumberPosition(),
                "0.5 cm should be 283 twips");
        assertEquals(BigInteger.valueOf(709), level.getTextIndent(),
                "1.25 cm should be 709 twips");
    }

    @Test
    @DisplayName("listIndentation задаёт положение номера и отступ текста")
    void listIndentation_setsBothValues() {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .listIndentation(0.5, 1.25)
                .build();

        NumberingLevel level = def.getLevels().get(0);
        assertEquals(BigInteger.valueOf(283), level.getNumberPosition());
        assertEquals(BigInteger.valueOf(709), level.getTextIndent());
    }

    @Test
    @DisplayName("Отрицательные сантиметры отклоняются")
    void negativeCm_throws() {
        NumberingBuilder.LevelBuilder level =
                NumberingBuilder.create().level(0);

        assertThrows(IllegalArgumentException.class,
                () -> level.numberPositionCm(-0.1));
        assertThrows(IllegalArgumentException.class,
                () -> level.textIndentCm(-1.0));
        assertThrows(IllegalArgumentException.class,
                () -> level.listIndentation(-1.0, 2.0));
        assertThrows(IllegalArgumentException.class,
                () -> level.listIndentation(0.5, -1.0));
    }

    @Test
    @DisplayName("NaN и Infinity отклоняются")
    void nonFiniteCm_throws() {
        NumberingBuilder.LevelBuilder level =
                NumberingBuilder.create().level(0);

        assertThrows(IllegalArgumentException.class,
                () -> level.numberPositionCm(Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> level.textIndentCm(Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class,
                () -> level.numberPositionCm(Double.NEGATIVE_INFINITY));
    }

    @Test
    @DisplayName("Cm-отступы: textIndent < numberPosition отклоняется в build()")
    void cmTextIndentLessThanNumberPosition_throws() {
        NumberingBuilder.LevelBuilder level =
                NumberingBuilder.create().level(0);
        level.numberPositionCm(1.0);
        level.textIndentCm(0.5);

        assertThrows(IllegalStateException.class, level::build);
    }

    @Test
    @DisplayName("Последний вызов выигрывает при смешении см и twips")
    void mixingUnits_lastCallWins() {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numberPositionCm(0.5)
                    .numberPosition(BigInteger.valueOf(400))
                    .textIndentCm(1.25)
                .build();

        NumberingLevel level = def.getLevels().get(0);
        assertEquals(BigInteger.valueOf(400), level.getNumberPosition(),
                "twips value should win over earlier cm value");
        assertEquals(BigInteger.valueOf(709), level.getTextIndent(),
                "cm value should be kept when twips is not set");
    }

    @Test
    @DisplayName("Настройки разных уровней независимы")
    void differentLevels_independentSettings() {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .listIndentation(0.5, 1.25)
                .level(1)
                    .listIndentation(1.0, 2.0)
                .build();

        assertEquals(BigInteger.valueOf(283),
                def.getLevels().get(0).getNumberPosition());
        assertEquals(BigInteger.valueOf(709),
                def.getLevels().get(0).getTextIndent());
        assertEquals(BigInteger.valueOf(567),
                def.getLevels().get(1).getNumberPosition());
        assertEquals(BigInteger.valueOf(1134),
                def.getLevels().get(1).getTextIndent());
    }

    @Test
    @DisplayName("Старый BigInteger API сохраняет семантику twips")
    void oldBigIntegerApi_unchanged() {
        NumberingDefinition def = NumberingBuilder.create()
                .level(0)
                    .numberPosition(BigInteger.valueOf(720))
                    .textIndent(BigInteger.valueOf(1080))
                .build();

        NumberingLevel level = def.getLevels().get(0);
        assertEquals(BigInteger.valueOf(720), level.getNumberPosition());
        assertEquals(BigInteger.valueOf(1080), level.getTextIndent());
    }
}
