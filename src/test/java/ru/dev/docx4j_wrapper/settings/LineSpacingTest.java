package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.LineSpacingRule;

@DisplayName("LineSpacing тесты")
public class LineSpacingTest {

    @Test
    @DisplayName("multiple вычисляет значение как round(factor * 240)")
    void multipleComputesValue() {
        assertEquals(BigInteger.valueOf(240), LineSpacing.multiple(1.0).getValue());
        assertEquals(BigInteger.valueOf(360), LineSpacing.multiple(1.5).getValue());
        assertEquals(BigInteger.valueOf(480), LineSpacing.multiple(2.0).getValue());
        assertEquals(BigInteger.valueOf(276), LineSpacing.multiple(1.15).getValue());
    }

    @Test
    @DisplayName("multiple всегда задаёт правило AUTO")
    void multipleUsesAutoRule() {
        assertEquals(LineSpacingRule.AUTO, LineSpacing.multiple(1.5).getRule());
    }

    @Test
    @DisplayName("multiple отклоняет неположительные и неконечные значения")
    void multipleRejectsInvalidFactors() {
        assertThrows(IllegalArgumentException.class, () -> LineSpacing.multiple(0.0));
        assertThrows(IllegalArgumentException.class, () -> LineSpacing.multiple(-1.0));
        assertThrows(IllegalArgumentException.class, () -> LineSpacing.multiple(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> LineSpacing.multiple(Double.POSITIVE_INFINITY));
    }

    @Test
    @DisplayName("exact хранит значение и правило EXACT")
    void exactStoresValue() {
        LineSpacing spacing = LineSpacing.exact(BigInteger.valueOf(300));
        assertEquals(BigInteger.valueOf(300), spacing.getValue());
        assertEquals(LineSpacingRule.EXACT, spacing.getRule());
    }

    @Test
    @DisplayName("atLeast хранит значение и правило AT_LEAST")
    void atLeastStoresValue() {
        LineSpacing spacing = LineSpacing.atLeast(BigInteger.valueOf(400));
        assertEquals(BigInteger.valueOf(400), spacing.getValue());
        assertEquals(LineSpacingRule.AT_LEAST, spacing.getRule());
    }

    @Test
    @DisplayName("exact и atLeast отклоняют неположительные и null значения")
    void fixedRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class,
                () -> LineSpacing.exact(BigInteger.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> LineSpacing.exact(BigInteger.valueOf(-1)));
        assertThrows(NullPointerException.class, () -> LineSpacing.exact(null));
        assertThrows(IllegalArgumentException.class,
                () -> LineSpacing.atLeast(BigInteger.ZERO));
        assertThrows(NullPointerException.class, () -> LineSpacing.atLeast(null));
    }

    @Test
    @DisplayName("equals и hashCode учитывают значение и правило")
    void equalsAndHashCode() {
        assertEquals(LineSpacing.multiple(1.5), LineSpacing.multiple(1.5));
        assertEquals(LineSpacing.exact(BigInteger.valueOf(300)),
                LineSpacing.exact(BigInteger.valueOf(300)));
        assertNotEquals(LineSpacing.exact(BigInteger.valueOf(300)),
                LineSpacing.atLeast(BigInteger.valueOf(300)));
        assertEquals(LineSpacing.multiple(1.5).hashCode(),
                LineSpacing.multiple(1.5).hashCode());
    }

    @Test
    @DisplayName("toString содержит правило и значение")
    void toStringContainsRuleAndValue() {
        String text = LineSpacing.multiple(1.5).toString();
        assertEquals(true, text.contains("AUTO"));
        assertEquals(true, text.contains("360"));
    }
}