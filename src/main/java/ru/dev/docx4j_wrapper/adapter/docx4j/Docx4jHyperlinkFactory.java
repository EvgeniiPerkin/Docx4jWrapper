package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.Objects;

import org.docx4j.openpackaging.exceptions.InvalidOperationException;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.relationships.Relationship;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.RPr;
import org.docx4j.wml.Text;

import ru.dev.docx4j_wrapper.content.HyperlinkContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;

/**
 * Фабрика внешних гиперссылок: создаёт {@code w:hyperlink} с внешним
 * relationship типа HYPERLINK ({@code TargetMode="External"}) и run'ом
 * текста с индивидуальным форматированием.
 *
 * <p>Гарантия атомарности: relationship создаётся и регистрируется в
 * целевой части ДО формирования гиперссылки; если регистрация
 * relationship завершилась ошибкой, hyperlink в документ не попадает.
 * Если после регистрации relationship произошла ошибка формирования
 * run'а, созданный relationship удаляется, чтобы не оставлять
 * осиротевшую связь в части.</p>
 *
 * <p>Relationship регистрируется в части-владельце абзаца: при
 * {@code targetPart == null} — в {@code MainDocumentPart}, иначе — в
 * переданную часть ({@code HeaderPart}/{@code FooterPart}). Аналогия —
 * {@link Docx4jInlineImageFactory}.</p>
 */
final class Docx4jHyperlinkFactory {

    /**
     * Тип relationship гиперссылки (ECMA-376 Part 2).
     */
    static final String RELATIONSHIP_TYPE_HYPERLINK =
            "http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink";

    /**
     * Значение {@code TargetMode} внешнего relationship.
     */
    static final String TARGET_MODE_EXTERNAL = "External";

    private final DocumentContext context;
    private final ObjectFactory factory;
    private final Docx4jStyleApplier styleApplier;
    // id назначает RelationshipsPart.getNextId().

    Docx4jHyperlinkFactory(
            DocumentContext context,
            Docx4jStyleApplier styleApplier) {

        Objects.requireNonNull(context, "DocumentContext must not be null");
        Objects.requireNonNull(
                styleApplier, "StyleApplier must not be null");

        this.context = context;
        this.factory = org.docx4j.jaxb.Context.getWmlObjectFactory();
        this.styleApplier = styleApplier;
    }

    /**
     * Создаёт {@code w:hyperlink} с внешним relationship.
     *
     * @param link       модель гиперссылки; обязательна
     * @param targetPart часть-владелец relationship (например
     *                   {@code HeaderPart}); {@code null} —
     *                   {@code MainDocumentPart}
     * @return {@code P.Hyperlink} с присвоенным {@code r:id}
     * @throws IllegalStateException если не удалось создать или
     *         зарегистрировать relationship
     */
    P.Hyperlink createHyperlink(HyperlinkContent link, Part targetPart) {
        Objects.requireNonNull(link, "HyperlinkContent must not be null");

        Part effectivePart = resolveTargetPart(targetPart);

        // 1. Сначала relationship: если он не создан — гиперссылки нет.
        Relationship relationship;
        try {
            relationship = createRelationship(
                    link.getUri().toString(), effectivePart);
        } catch (RuntimeException e) {
            throw e;
        }

        // 2. Формируем гиперссылку; при ошибке — откатываем relationship.
        P.Hyperlink hyperlink;
        try {
            hyperlink = factory.createPHyperlink();
            hyperlink.setId(relationship.getId());

            String text = link.getText();
            if (!text.isEmpty()) {
                hyperlink.getContent().add(createTextRun(text, link));
            }
        } catch (RuntimeException e) {
            removeRelationship(effectivePart, relationship);
            throw e;
        }

        return hyperlink;
    }

    /**
     * Создаёт и регистрирует внешний relationship в целевой части.
     * Id генерирует RelationshipsPart.getNextId(), чтобы не коллидировать
     * с существующими relationship.
     */
    private Relationship createRelationship(String target, Part targetPart) {
        Relationship relationship = new Relationship();
        relationship.setType(RELATIONSHIP_TYPE_HYPERLINK);
        relationship.setTarget(target);
        relationship.setTargetMode(TARGET_MODE_EXTERNAL);
        // id=null → RelationshipsPart назначит уникальный id.

        if (targetPart.getPackage() == null) {
            // Часть колонтитула может быть ещё не привязана к пакету;
            // для создания её relationshipsPart пакет нужен.
            targetPart.setPackage(context.getWordPackage());
        }

        try {
            targetPart.getRelationshipsPart().addRelationship(relationship);
        } catch (InvalidOperationException e) {
            throw new IllegalStateException(
                    "Не удалось зарегистрировать relationship гиперссылки: "
                            + target, e);
        }

        return relationship;
    }

    /**
     * Удаляет relationship из части (откат при ошибке формирования run'а).
     */
    private void removeRelationship(Part part, Relationship relationship) {
        try {
            part.getRelationshipsPart().removeRelationship(relationship);
        } catch (RuntimeException e) {
            // Осиротевший relationship не должен ломать основной поток.
        }
    }

    /**
     * Создаёт run с текстом ссылки и индивидуальным форматированием.
     */
    private R createTextRun(String text, HyperlinkContent link) {
        R run = factory.createR();

        if (link.getStyle() != null) {
            RPr rPr = factory.createRPr();
            styleApplier.applyTextStyle(link.getStyle(), rPr);
            run.setRPr(rPr);
        }

        Text t = factory.createText();
        t.setValue(text);
        t.setSpace("preserve");
        run.getContent().add(t);

        return run;
    }

    /**
     * Возвращает часть-владелец relationship: {@code targetPart} или
     * {@code MainDocumentPart}, если {@code targetPart == null}.
     */
    private Part resolveTargetPart(Part targetPart) {
        if (targetPart != null) {
            return targetPart;
        }
        MainDocumentPart mainPart = context.getMainDocumentPart();
        Objects.requireNonNull(mainPart,
                "MainDocumentPart must not be null");
        return mainPart;
    }
}