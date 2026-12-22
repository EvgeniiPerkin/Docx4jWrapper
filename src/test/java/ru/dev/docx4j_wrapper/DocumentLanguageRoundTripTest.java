package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.CTLanguage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.DocumentLanguage;

/**
 * Round-trip тест языка документа:
 * DocumentBuilder.language() -> apply() -> сохранение DOCX ->
 * повторное открытие и проверка w:lang в docDefaults styles.xml.
 */
@DisplayName("Язык документа round-trip тест")
class DocumentLanguageRoundTripTest {

    private CTLanguage docDefaultsLang(WordprocessingMLPackage pkg) {
        return pkg.getMainDocumentPart().getStyleDefinitionsPart()
                .getJaxbElement().getDocDefaults()
                .getRPrDefault().getRPr().getLang();
    }

    @Test
    @DisplayName("Язык ru-RU доходит до файла и переживает перезагрузку")
    void russianLanguageSurvivesRoundTrip(@TempDir File tmp) throws Exception {
        DocumentContext ctx = DocumentFactory.create();
        DocumentBuilder b = new DocumentBuilder(ctx);
        b.language(new DocumentLanguage("ru-RU"));
        b.content().add(new ParagraphBuilder()
                .text("Пример русского текста").build());
        b.apply();

        File f = new File(tmp, "language.docx");
        ctx.getWordPackage().save(f);
        WordprocessingMLPackage pkg = WordprocessingMLPackage.load(f);

        CTLanguage lang = docDefaultsLang(pkg);
        assertEquals("ru-RU", lang.getVal());
    }

    @Test
    @DisplayName("Все три слота w:lang доходят до файла")
    void allSlotsSurviveRoundTrip(@TempDir File tmp) throws Exception {
        DocumentContext ctx = DocumentFactory.create();
        DocumentBuilder b = new DocumentBuilder(ctx);
        b.language(new DocumentLanguage("ru-RU", "zh-CN", "ar-SA"));
        b.apply();

        File f = new File(tmp, "language-slots.docx");
        ctx.getWordPackage().save(f);
        WordprocessingMLPackage pkg = WordprocessingMLPackage.load(f);

        CTLanguage lang = docDefaultsLang(pkg);
        assertEquals("ru-RU", lang.getVal());
        assertEquals("zh-CN", lang.getEastAsia());
        assertEquals("ar-SA", lang.getBidi());
    }

    @Test
    @DisplayName("Без языка документа сохраняется поведение docx4j по умолчанию (en-US)")
    void defaultLanguageUnchangedWhenNotSet(@TempDir File tmp) throws Exception {
        DocumentContext ctx = DocumentFactory.create();
        DocumentBuilder b = new DocumentBuilder(ctx);
        b.content().add(new ParagraphBuilder()
                .text("Текст без задания языка").build());
        b.apply();

        File f = new File(tmp, "language-default.docx");
        ctx.getWordPackage().save(f);
        WordprocessingMLPackage pkg = WordprocessingMLPackage.load(f);

        assertEquals("en-US", docDefaultsLang(pkg).getVal());
    }
}