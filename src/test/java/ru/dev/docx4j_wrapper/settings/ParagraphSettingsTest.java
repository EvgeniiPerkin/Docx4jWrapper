package ru.dev.docx4j_wrapper.settings;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.settings.enums.NumberingFormat;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;

@DisplayName("ParagraphSettings тесты")
public class ParagraphSettingsTest {

    // =====================================================================
    // 1. Обратная совместимость: старый конструктор даёт numbering == null
    // =====================================================================

    @Test
    @DisplayName("Старый 7-аргументный конструктор даёт numbering == null")
    void oldConstructor_givesNullNumbering() {
        ParagraphSettings settings = new ParagraphSettings(
                ParagraphAlignment.LEFT,
                BigInteger.valueOf(100),
                BigInteger.valueOf(200),
                BigInteger.valueOf(300),
                BigInteger.valueOf(400),
                BigInteger.valueOf(500),
                true);

        assertNull(settings.getNumbering(),
                "Старый конструктор не должен задавать нумерацию");
    }

    // =====================================================================
    // 2. Новый конструктор сохраняет NumberingReference
    // =====================================================================

    @Test
    @DisplayName("Новый конструктор сохраняет переданный NumberingReference")
    void newConstructor_storesNumbering() {
        NumberingReference numbering = createNumberingReference();

        ParagraphSettings settings = new ParagraphSettings(
                ParagraphAlignment.LEFT,
                BigInteger.valueOf(100),
                BigInteger.valueOf(200),
                BigInteger.valueOf(300),
                BigInteger.valueOf(400),
                BigInteger.valueOf(500),
                true,
                numbering);

        assertSame(numbering, settings.getNumbering());
    }

    // =====================================================================
    // 3. getNumbering() возвращает тот же объект
    // =====================================================================

    @Test
    @DisplayName("getNumbering() возвращает тот же объект (по ссылке)")
    void getNumbering_returnsSameInstance() {
        NumberingReference numbering = createNumberingReference();

        ParagraphSettings settings = new ParagraphSettings(
                null, null, null, null, null, null, null, numbering);

        assertSame(numbering, settings.getNumbering());
        assertSame(settings.getNumbering(), settings.getNumbering());
    }

    // =====================================================================
    // 4. Остальные поля не изменились
    // =====================================================================

    @Test
    @DisplayName("Новый конструктор сохраняет остальные поля без изменений")
    void newConstructor_preservesOtherFields() {
        NumberingReference numbering = createNumberingReference();

        ParagraphSettings settings = new ParagraphSettings(
                ParagraphAlignment.CENTER,
                BigInteger.valueOf(111),
                BigInteger.valueOf(222),
                BigInteger.valueOf(333),
                BigInteger.valueOf(444),
                BigInteger.valueOf(555),
                false,
                numbering);

        assertEquals(ParagraphAlignment.CENTER, settings.getAlignment());
        assertEquals(BigInteger.valueOf(111), settings.getLeftIndent());
        assertEquals(BigInteger.valueOf(222), settings.getRightIndent());
        assertEquals(BigInteger.valueOf(333), settings.getFirstLineIndent());
        assertEquals(BigInteger.valueOf(444), settings.getSpacingBefore());
        assertEquals(BigInteger.valueOf(555), settings.getSpacingAfter());
        assertEquals(Boolean.FALSE, settings.getKeepNext());
    }

    @Test
    @DisplayName("Старый конструктор сохраняет остальные поля без изменений")
    void oldConstructor_preservesOtherFields() {
        ParagraphSettings settings = new ParagraphSettings(
                ParagraphAlignment.RIGHT,
                BigInteger.valueOf(111),
                BigInteger.valueOf(222),
                BigInteger.valueOf(333),
                BigInteger.valueOf(444),
                BigInteger.valueOf(555),
                true);

        assertEquals(ParagraphAlignment.RIGHT, settings.getAlignment());
        assertEquals(BigInteger.valueOf(111), settings.getLeftIndent());
        assertEquals(BigInteger.valueOf(222), settings.getRightIndent());
        assertEquals(BigInteger.valueOf(333), settings.getFirstLineIndent());
        assertEquals(BigInteger.valueOf(444), settings.getSpacingBefore());
        assertEquals(BigInteger.valueOf(555), settings.getSpacingAfter());
        assertEquals(Boolean.TRUE, settings.getKeepNext());
    }

    // =====================================================================
    // 5. styleId
    // =====================================================================

    @Test
    @DisplayName("Новый конструктор сохраняет styleId")
    void newConstructor_preservesStyleId() {
        ParagraphSettings settings = new ParagraphSettings(
                null, null, null, null, null, null, null, null, "Heading1");

        assertEquals("Heading1", settings.getStyleId());
    }

    @Test
    @DisplayName("Старый конструктор — styleId = null")
    void oldConstructor_styleIdNull() {
        ParagraphSettings settings = new ParagraphSettings(
                ParagraphAlignment.LEFT, null, null, null, null, null, null);

        assertNull(settings.getStyleId());
    }

    @Test
    @DisplayName("Конструктор с numbering — styleId = null")
    void numberingConstructor_styleIdNull() {
        ParagraphSettings settings = new ParagraphSettings(
                null, null, null, null, null, null, null,
                createNumberingReference());

        assertNull(settings.getStyleId());
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private NumberingReference createNumberingReference() {
        NumberingLevel level = new NumberingLevel(
                NumberingFormat.DECIMAL,
                "%1.",
                1,
                BigInteger.valueOf(720),
                BigInteger.valueOf(1080),
                null,
                null);
        NumberingDefinition definition = new NumberingDefinition(
                List.of(level));
        return new NumberingReference(definition, 0);
    }
}
