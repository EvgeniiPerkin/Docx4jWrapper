package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.docx4j.wml.P;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.content.ParagraphContent;

/**
 * Тесты семантики {@code registeredStyleIds = null} у
 * {@link Docx4jParagraphApplier}.
 *
 * <p>{@code null} означает <b>отключение проверки</b> ссылок на стили:
 * произвольный {@code styleId} записывается в {@code w:pStyle} как есть.
 * Это не то же самое, что пустой реестр: пустое множество включает
 * строгую проверку, и любой стиль отклоняется.</p>
 */
@DisplayName("Семантика null-реестра стилей в Docx4jParagraphApplier")
class Docx4jParagraphApplierNullRegistryTest {

    private static ParagraphContent paragraphWithStyle(String styleId) {
        return new ParagraphBuilder()
                .text("текст")
                .style(styleId)
                .build();
    }

    @Test
    @DisplayName("registeredStyleIds = null: незарегистрированный styleId пишется в w:pStyle без исключения")
    void nullRegistry_writesUnregisteredStyleIdWithoutException() {
        // (numberingApplier = null, registeredStyleIds = null) —
        // проверка ссылок на стили отключена.
        Docx4jParagraphApplier applier = new Docx4jParagraphApplier(null, null);

        P paragraph = assertDoesNotThrow(
                () -> applier.apply(paragraphWithStyle("UnregisteredStyle")),
                "При null-реестре исключение не должно выбрасываться");

        assertNotNull(paragraph.getPPr(), "У абзаца должен быть PPr");
        assertNotNull(paragraph.getPPr().getPStyle(),
                "При null-реестре w:pStyle должен быть записан");
        assertEquals("UnregisteredStyle",
                paragraph.getPPr().getPStyle().getVal(),
                "w:pStyle должен содержать исходный styleId без проверки");
    }

    @Test
    @DisplayName("Пустой реестр — строгая проверка: styleId отклоняется (контраст с null)")
    void emptyRegistry_isStrictAndRejectsAnyStyle() {
        // Пустое множество — НЕ то же самое, что null:
        // проверка включена, и стиль не зарегистрирован.
        Docx4jParagraphApplier applier = new Docx4jParagraphApplier(null, Set.of());

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> applier.apply(paragraphWithStyle("UnregisteredStyle")),
                "Пустой реестр должен включать строгую проверку");
        assertTrue(ex.getMessage().contains("UnregisteredStyle"),
                "Сообщение должно содержать отклонённый styleId");
    }
}