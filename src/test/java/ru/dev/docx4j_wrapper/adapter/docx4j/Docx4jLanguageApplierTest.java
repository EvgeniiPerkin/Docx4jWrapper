package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.docx4j.wml.Styles;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.DocumentLanguage;

@DisplayName("Docx4jLanguageApplier тесты")
class Docx4jLanguageApplierTest {

    private Docx4jLanguageApplier applier;

    @BeforeEach
    void setUp() {
        applier = new Docx4jLanguageApplier();
    }

    private org.docx4j.wml.CTLanguage langOf(DocumentContext context) {
        Styles styles = context.getMainDocumentPart()
                .getStyleDefinitionsPart().getJaxbElement();
        return styles.getDocDefaults().getRPrDefault()
                .getRPr().getLang();
    }

    @Test
    @DisplayName("Перезаписывает язык en-US по умолчанию на переданный")
    void shouldOverrideDefaultLanguage() throws Exception {
        DocumentContext context = DocumentFactory.create();

        // В дефолтных стилях docx4j docDefaults содержит w:lang="en-US"
        applier.apply(new DocumentLanguage("ru-RU"), context);

        assertEquals("ru-RU", langOf(context).getVal());
    }

    @Test
    @DisplayName("Устанавливает все три слота w:lang")
    void shouldSetAllSlots() throws Exception {
        DocumentContext context = DocumentFactory.create();

        applier.apply(
                new DocumentLanguage("ru-RU", "zh-CN", "ar-SA"), context);

        org.docx4j.wml.CTLanguage lang = langOf(context);
        assertEquals("ru-RU", lang.getVal());
        assertEquals("zh-CN", lang.getEastAsia());
        assertEquals("ar-SA", lang.getBidi());
    }

    @Test
    @DisplayName("При null-слотах сохраняет существующие значения w:lang")
    void shouldKeepExistingSlotsWhenNull() throws Exception {
        DocumentContext context = DocumentFactory.create();

        // Дефолтные стили docx4j: w:lang val="en-US" eastAsia="en-US"
        applier.apply(new DocumentLanguage("ru-RU"), context);

        org.docx4j.wml.CTLanguage lang = langOf(context);
        assertEquals("ru-RU", lang.getVal());
        assertEquals("en-US", lang.getEastAsia());
    }

    @Test
    @DisplayName("Создаёт цепочку docDefaults → rPrDefault → rPr → lang при отсутствии")
    void shouldCreateChainWhenMissing() throws Exception {
        DocumentContext context = DocumentFactory.create();

        // Убираем существующий docDefaults, чтобы проверить создание с нуля
        Styles styles = context.getMainDocumentPart()
                .getStyleDefinitionsPart().getJaxbElement();
        styles.setDocDefaults(null);

        applier.apply(new DocumentLanguage("ru-RU"), context);

        assertNotNull(styles.getDocDefaults());
        assertNotNull(styles.getDocDefaults().getRPrDefault());
        assertNotNull(styles.getDocDefaults().getRPrDefault().getRPr());
        assertEquals("ru-RU", langOf(context).getVal());
    }

    @Test
    @DisplayName("Отвергает null-язык и null-контекст")
    void shouldRejectNullArguments() throws Exception {
        DocumentContext context = DocumentFactory.create();

        assertThrows(NullPointerException.class,
                () -> applier.apply(null, context));
        assertThrows(NullPointerException.class,
                () -> applier.apply(new DocumentLanguage("ru-RU"), null));
    }

    @Test
    @DisplayName("Повторное применение перезаписывает язык")
    void shouldBeIdempotentOnRepeat() throws Exception {
        DocumentContext context = DocumentFactory.create();

        applier.apply(new DocumentLanguage("ru-RU"), context);
        applier.apply(new DocumentLanguage("en-US"), context);

        assertEquals("en-US", langOf(context).getVal());
    }
}