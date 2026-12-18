package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.settings.LineSpacing;
import ru.dev.docx4j_wrapper.settings.enums.LineSpacingRule;

@DisplayName("ParagraphBuilder lineSpacing тесты")
public class ParagraphBuilderLineSpacingTest {

    @Test
    @DisplayName("lineSpacing сохраняет переданную модель в настройках")
    void shouldStoreLineSpacing() {
        LineSpacing spacing = LineSpacing.multiple(1.5);

        ParagraphContent content = new ParagraphBuilder()
                .lineSpacing(spacing)
                .text("текст")
                .build();

        assertEquals(spacing, content.getSettings().getLineSpacing());
    }

    @Test
    @DisplayName("lineSpacing(null) сбрасывает настройку")
    void nullResetsLineSpacing() {
        ParagraphContent content = new ParagraphBuilder()
                .lineSpacing(LineSpacing.multiple(2.0))
                .lineSpacing(null)
                .text("текст")
                .build();

        assertNull(content.getSettings().getLineSpacing());
    }

    @Test
    @DisplayName("lineSpacingMultiple задаёт правило AUTO")
    void multipleUsesAutoRule() {
        ParagraphContent content = new ParagraphBuilder()
                .lineSpacingMultiple(1.15)
                .text("текст")
                .build();

        LineSpacing spacing = content.getSettings().getLineSpacing();
        assertEquals(BigInteger.valueOf(276), spacing.getValue());
        assertEquals(LineSpacingRule.AUTO, spacing.getRule());
    }

    @Test
    @DisplayName("lineSpacingExact конвертирует pt в twips и задаёт EXACT")
    void exactConvertsPtToTwips() {
        ParagraphContent content = new ParagraphBuilder()
                .lineSpacingExact(14.0)
                .text("текст")
                .build();

        LineSpacing spacing = content.getSettings().getLineSpacing();
        assertEquals(BigInteger.valueOf(280), spacing.getValue());
        assertEquals(LineSpacingRule.EXACT, spacing.getRule());
    }

    @Test
    @DisplayName("lineSpacingAtLeast конвертирует pt в twips и задаёт AT_LEAST")
    void atLeastConvertsPtToTwips() {
        ParagraphContent content = new ParagraphBuilder()
                .lineSpacingAtLeast(10.5)
                .text("текст")
                .build();

        LineSpacing spacing = content.getSettings().getLineSpacing();
        assertEquals(BigInteger.valueOf(210), spacing.getValue());
        assertEquals(LineSpacingRule.AT_LEAST, spacing.getRule());
    }

    @Test
    @DisplayName("lineSpacingMultiple отклоняет неположительный коэффициент")
    void multipleRejectsNonPositive() {
        assertThrows(IllegalArgumentException.class,
                () -> new ParagraphBuilder().lineSpacingMultiple(0.0));
    }

    @Test
    @DisplayName("результат build() не зависит от последующих изменений билдера")
    void buildIsIndependentOfBuilder() {
        ParagraphBuilder builder = new ParagraphBuilder().text("текст");
        builder.lineSpacingMultiple(1.0);
        ParagraphContent first = builder.build();
        builder.lineSpacingMultiple(2.0);
        ParagraphContent second = builder.build();

        assertEquals(BigInteger.valueOf(240),
                first.getSettings().getLineSpacing().getValue());
        assertEquals(BigInteger.valueOf(480),
                second.getSettings().getLineSpacing().getValue());
    }
}