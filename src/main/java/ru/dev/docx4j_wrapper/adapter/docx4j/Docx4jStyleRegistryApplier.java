package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.List;

import org.docx4j.openpackaging.parts.WordprocessingML.StyleDefinitionsPart;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.Jc;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.PPr;
import org.docx4j.wml.PPrBase;
import org.docx4j.wml.Styles;
import org.docx4j.wml.Style;

import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.settings.ParagraphStyle;

/**
 * Регистрирует именованные абзацные стили в {@code styles.xml}.
 *
 * <p>Создаёт или получает {@link StyleDefinitionsPart} документа.
 * Для каждого {@link ParagraphStyle} создаёт {@code w:style} с {@code w:pPr}
 * и {@code w:rPr}. Повторное применение с дублирующимся {@code styleId}
 * вызывает ошибку (не заменяет и не пропускает).
 */
public final class Docx4jStyleRegistryApplier {

    private final ObjectFactory factory = new ObjectFactory();

    /**
     * Регистрирует стили в контексте документа.
     *
     * @param styles список стилей; {@code null} или пустой — no-op
     * @param context контекст документа
     * @throws IllegalArgumentException если стиль с таким {@code styleId}
     *         уже существует в {@code styles.xml}
     */
    public void applyStyles(List<ParagraphStyle> styles, DocumentContext context) {
        if (styles == null || styles.isEmpty()) {
            return;
        }

        StyleDefinitionsPart part = context.getMainDocumentPart().getStyleDefinitionsPart();

        if (part == null) {
            try {
                part = new StyleDefinitionsPart();
                context.getMainDocumentPart().addTargetPart(part);
            } catch (org.docx4j.openpackaging.exceptions.InvalidFormatException e) {
                throw new IllegalStateException("Failed to add styles part", e);
            }
        }

        Styles jaxbStyles = part.getJaxbElement();

        for (ParagraphStyle style : styles) {
            addStyleToDefinitions(jaxbStyles, style);
        }
    }

    private void addStyleToDefinitions(Styles styles, ParagraphStyle style) {
        // Повторная регистрация собственного стиля идемпотентна:
        // пропускаем, если styleId занят нашим же стилем с тем же именем.
        // Конфликт с чужим (например, встроенным) стилем — явная ошибка.
        for (Style existing : styles.getStyle()) {
            if (style.getId().equals(existing.getStyleId())) {
                if (existing.getName() != null
                        && style.getName().equals(existing.getName().getVal())) {
                    return;
                }
                throw new IllegalArgumentException(
                        "Style with id '" + style.getId() + "' already exists");
            }
        }

        Style newStyle = factory.createStyle();
        newStyle.setType("paragraph");
        newStyle.setStyleId(style.getId());
        Style.Name styleName = factory.createStyleName();
        styleName.setVal(style.getName());
        newStyle.setName(styleName);

        if (style.getBasedOn() != null) {
            Style.BasedOn basedOn = factory.createStyleBasedOn();
            basedOn.setVal(style.getBasedOn());
            newStyle.setBasedOn(basedOn);
        }

        if (style.getAlignment() != null ||
            style.getLeftIndent() != null ||
            style.getRightIndent() != null ||
            style.getFirstLineIndent() != null ||
            style.getSpacingBefore() != null ||
            style.getSpacingAfter() != null ||
            style.getKeepNext() != null) {

            PPr pPr = factory.createPPr();

            if (style.getAlignment() != null) {
                Jc jc = factory.createJc();
                jc.setVal(mapAlignment(style.getAlignment()));
                pPr.setJc(jc);
            }

            if (style.getLeftIndent() != null ||
                style.getRightIndent() != null ||
                style.getFirstLineIndent() != null) {

                PPrBase.Ind ind = factory.createPPrBaseInd();
                ind.setLeft(style.getLeftIndent());
                ind.setRight(style.getRightIndent());
                ind.setFirstLine(style.getFirstLineIndent());
                pPr.setInd(ind);
            }

            if (style.getSpacingBefore() != null ||
                style.getSpacingAfter() != null) {

                PPrBase.Spacing spacing = factory.createPPrBaseSpacing();
                spacing.setBefore(style.getSpacingBefore());
                spacing.setAfter(style.getSpacingAfter());
                pPr.setSpacing(spacing);
            }

            if (style.getKeepNext() != null) {
                BooleanDefaultTrue keepNext = factory.createBooleanDefaultTrue();
                keepNext.setVal(style.getKeepNext());
                pPr.setKeepNext(keepNext);
            }

            newStyle.setPPr(pPr);
        }

        if (style.getTextStyle() != null) {
            Docx4jStyleApplier styleApplier = new Docx4jStyleApplier();
            org.docx4j.wml.RPr rPr = factory.createRPr();
            styleApplier.applyTextStyle(style.getTextStyle(), rPr);
            newStyle.setRPr(rPr);
        }

        styles.getStyle().add(newStyle);
    }

    private JcEnumeration mapAlignment(ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment alignment) {
        switch (alignment) {
            case LEFT:
                return JcEnumeration.LEFT;
            case CENTER:
                return JcEnumeration.CENTER;
            case RIGHT:
                return JcEnumeration.RIGHT;
            case JUSTIFY:
                return JcEnumeration.BOTH;
            default:
                throw new IllegalArgumentException("Unsupported alignment: " + alignment);
        }
    }
}