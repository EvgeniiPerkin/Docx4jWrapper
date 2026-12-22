package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.Objects;

import org.docx4j.openpackaging.exceptions.InvalidFormatException;
import org.docx4j.openpackaging.parts.WordprocessingML.StyleDefinitionsPart;
import org.docx4j.wml.CTLanguage;
import org.docx4j.wml.DocDefaults;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.RPr;
import org.docx4j.wml.Styles;

import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.settings.DocumentLanguage;

/**
 * Применяет язык документа к {@code w:docDefaults} в {@code styles.xml}
 * ({@code w:lang}).
 *
 * <p>Записывает {@code w:lang} в цепочку
 * {@code w:docDefaults → w:rPrDefault → w:rPr}: если элемент уже существует
 * (в стилях docx4j по умолчанию там стоит {@code en-US}), его значения
 * перезаписываются; если цепочка отсутствует — создаётся. Язык из
 * {@code docDefaults} используется Word для проверки правописания всего
 * документа, если run или стиль не задают собственный язык.</p>
 *
 * <p>Создаёт или получает {@link StyleDefinitionsPart} документа —
 * та же схема, что у {@link Docx4jStyleRegistryApplier}.</p>
 */
public final class Docx4jLanguageApplier {

    private final ObjectFactory factory = new ObjectFactory();

    /**
     * Применяет язык документа к {@code docDefaults} контекста.
     *
     * @param language описание языка; {@code null} запрещён
     * @param context контекст документа
     */
    public void apply(DocumentLanguage language, DocumentContext context) {

        Objects.requireNonNull(language,
                "DocumentLanguage must not be null");
        Objects.requireNonNull(context,
                "DocumentContext must not be null");

        Styles styles = getOrCreateStyles(context);

        DocDefaults docDefaults = styles.getDocDefaults();
        if (docDefaults == null) {
            docDefaults = factory.createDocDefaults();
            styles.setDocDefaults(docDefaults);
        }

        DocDefaults.RPrDefault rPrDefault = docDefaults.getRPrDefault();
        if (rPrDefault == null) {
            rPrDefault = factory.createDocDefaultsRPrDefault();
            docDefaults.setRPrDefault(rPrDefault);
        }

        RPr rPr = rPrDefault.getRPr();
        if (rPr == null) {
            rPr = factory.createRPr();
            rPrDefault.setRPr(rPr);
        }

        CTLanguage lang = rPr.getLang();
        if (lang == null) {
            lang = factory.createCTLanguage();
            rPr.setLang(lang);
        }

        // Явный тег языка перезаписываем; eastAsia/bidi с null-семантикой:
        // null = «не задано» — существующий атрибут w:lang не трогаем.
        lang.setVal(language.getVal());

        if (language.getEastAsia() != null) {
            lang.setEastAsia(language.getEastAsia());
        }

        if (language.getBidi() != null) {
            lang.setBidi(language.getBidi());
        }
    }

    private Styles getOrCreateStyles(DocumentContext context) {
        StyleDefinitionsPart part =
                context.getMainDocumentPart().getStyleDefinitionsPart();

        if (part == null) {
            try {
                part = new StyleDefinitionsPart();
                context.getMainDocumentPart().addTargetPart(part);
            } catch (InvalidFormatException e) {
                throw new IllegalStateException(
                        "Failed to add styles part", e);
            }
        }

        Styles styles = part.getJaxbElement();

        if (styles == null) {
            styles = factory.createStyles();
            part.setJaxbElement(styles);
        }

        return styles;
    }
}