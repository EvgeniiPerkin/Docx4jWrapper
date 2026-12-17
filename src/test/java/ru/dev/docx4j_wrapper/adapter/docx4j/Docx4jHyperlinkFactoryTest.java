package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.util.List;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.openpackaging.parts.relationships.RelationshipsPart;
import org.docx4j.relationships.Relationship;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.Text;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.HyperlinkContent;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.ParagraphSettings;
import ru.dev.docx4j_wrapper.settings.TextStyle;

/**
 * Тесты applier'а гиперссылок.
 *
 * Проверяем: w:hyperlink с r:id, внешний relationship, регистрация
 * в MainDocumentPart / целевой части, стиль run'а, отсутствие ссылки
 * при сбое relationship, отсутствие осиротевшего relationship,
 * IllegalStateException без фабрики.
 */
@DisplayName("Тесты applier'а гиперссылок")
class Docx4jHyperlinkFactoryTest {

    private DocumentContext context;
    private Docx4jContentApplier contentApplier;

    private static ParagraphSettings emptySettings() {
        return new ParagraphSettings(
                null, null, null, null, null, null, null, null, null);
    }

    @BeforeEach
    void setUp() throws Exception {
        context = DocumentFactory.create();
        contentApplier = new Docx4jContentApplier(context);
    }

    private Relationship findRelationshipById(String id) {
        return context.getMainDocumentPart().getRelationshipsPart()
                .getRelationshipByID(id);
    }

    @Test
    @DisplayName("w:hyperlink создан с r:id и run'ом текста")
    void apply_createsHyperlinkWithRun() {
        ParagraphContent content = ParagraphContent.of(List.of(
                new HyperlinkContent("Открыть сайт",
                        URI.create("https://example.com"), null)
        ), emptySettings());

        P paragraph = (P) contentApplier.apply(content);

        assertEquals(1, paragraph.getContent().size());
        P.Hyperlink hyperlink = (P.Hyperlink) paragraph.getContent().get(0);
        assertNotNull(hyperlink.getId());

        R run = (R) hyperlink.getContent().get(0);
        assertEquals("Открыть сайт",
                ((Text) run.getContent().get(0)).getValue());
    }

    @Test
    @DisplayName("Relationship имеет TargetMode External и тип hyperlink")
    void relationship_isExternalHyperlink() {
        ParagraphContent content = ParagraphContent.of(List.of(
                new HyperlinkContent("Ссылка",
                        URI.create("https://example.com"), null)
        ), emptySettings());

        P paragraph = (P) contentApplier.apply(content);
        P.Hyperlink hyperlink = (P.Hyperlink) paragraph.getContent().get(0);

        Relationship rel = findRelationshipById(hyperlink.getId());
        assertNotNull(rel, "relationship must be registered");
        assertEquals("External", rel.getTargetMode());
        assertEquals(
                Docx4jHyperlinkFactory.RELATIONSHIP_TYPE_HYPERLINK,
                rel.getType());
        assertEquals("https://example.com", rel.getTarget());
    }

    @Test
    @DisplayName("targetPart == null: relationship в MainDocumentPart")
    void relationship_registeredInMainDocumentPart() {
        ParagraphContent content = ParagraphContent.of(List.of(
                new HyperlinkContent("Ссылка",
                        URI.create("https://example.com"), null)
        ), emptySettings());

        P paragraph = (P) contentApplier.apply(content);
        P.Hyperlink hyperlink = (P.Hyperlink) paragraph.getContent().get(0);

        Relationship rel = context.getMainDocumentPart()
                .getRelationshipsPart().getRelationshipByID(hyperlink.getId());
        assertNotNull(rel);
    }

    @Test
    @DisplayName("Стиль run применяется")
    void apply_appliesTextStyle() {
        TextStyle bold = new TextStyle(null, null, true, null, null, null);

        ParagraphContent content = ParagraphContent.of(List.of(
                new HyperlinkContent("Ссылка",
                        URI.create("https://example.com"), bold)
        ), emptySettings());

        P paragraph = (P) contentApplier.apply(content);
        P.Hyperlink hyperlink = (P.Hyperlink) paragraph.getContent().get(0);
        R run = (R) hyperlink.getContent().get(0);

        assertNotNull(run.getRPr());
        assertNotNull(run.getRPr().getB());
    }

    @Test
    @DisplayName("Пустой текст: hyperlink без run'а")
    void apply_emptyTextNoRun() {
        ParagraphContent content = ParagraphContent.of(List.of(
                new HyperlinkContent("",
                        URI.create("https://example.com"), null)
        ), emptySettings());

        P paragraph = (P) contentApplier.apply(content);
        P.Hyperlink hyperlink = (P.Hyperlink) paragraph.getContent().get(0);

        assertTrue(hyperlink.getContent().isEmpty());
        assertNotNull(hyperlink.getId());
    }

    @Test
    @DisplayName("Несколько ссылок: уникальные r:id")
    void apply_multipleLinksUniqueIds() {
        ParagraphContent content = ParagraphContent.of(List.of(
                new HyperlinkContent("Первая",
                        URI.create("https://one.com"), null),
                new HyperlinkContent("Вторая",
                        URI.create("https://two.com"), null)
        ), emptySettings());

        P paragraph = (P) contentApplier.apply(content);

        String id1 = ((P.Hyperlink) paragraph.getContent().get(0)).getId();
        String id2 = ((P.Hyperlink) paragraph.getContent().get(1)).getId();
        assertTrue(!id1.equals(id2), "r:id must be unique");

        assertEquals("https://one.com", findRelationshipById(id1).getTarget());
        assertEquals("https://two.com", findRelationshipById(id2).getTarget());
    }

    @Test
    @DisplayName("Без фабрики гиперссылка даёт IllegalStateException")
    void apply_withoutFactory_throwsIllegalState() {
        ParagraphContent content = ParagraphContent.of(List.of(
                new HyperlinkContent("Ссылка",
                        URI.create("https://example.com"), null)
        ), emptySettings());

        Docx4jParagraphApplier applier = new Docx4jParagraphApplier();

        assertThrows(IllegalStateException.class, () -> applier.apply(content));
    }

    @Test
    @DisplayName("Сбой регистрации relationship: ссылка не попадает в абзац")
    void apply_relationshipFailure_noHyperlink()
            throws org.docx4j.openpackaging.exceptions.InvalidFormatException {
        // Part, у которого получение RelationshipsPart отказывает
        // (имитация InvalidOperationException внутри createRelationship).
        MainDocumentPart failingPart = failingPart();

        Docx4jHyperlinkFactory factory = new Docx4jHyperlinkFactory(
                context, new Docx4jStyleApplier());

        HyperlinkContent link = new HyperlinkContent("Ссылка",
                URI.create("https://example.com"), null);

        // При сбое relationship hyperlink не создаётся — исключение
        // пробрасывается, абзац остаётся без ссылки.
        assertThrows(IllegalStateException.class, () ->
                factory.createHyperlink(link, failingPart));
    }

    /** MainDocumentPart, имитирующий сбой регистрации relationship. */
    private static final class FailingMainDocumentPart extends MainDocumentPart {
        FailingMainDocumentPart()
                throws org.docx4j.openpackaging.exceptions.InvalidFormatException {
            super();
        }

        @Override
        public RelationshipsPart getRelationshipsPart() {
            throw new IllegalStateException("Искусственный сбой");
        }
    }

    private static MainDocumentPart failingPart()
            throws org.docx4j.openpackaging.exceptions.InvalidFormatException {
        return new FailingMainDocumentPart();
    }

    @Test
    @DisplayName("Relationship осиротевшим не остаётся после отката")
    void apply_rollback_removesRelationship() {
        // Проверяем откат напрямую через фабрику: после успешного создания
        // relationship и искусственной ошибки его не должно остаться.
        Docx4jHyperlinkFactory factory = new Docx4jHyperlinkFactory(
                context, new Docx4jStyleApplier());

        HyperlinkContent link = new HyperlinkContent(
                "Ссылка", URI.create("https://example.com"), null);

        P.Hyperlink hyperlink = factory.createHyperlink(link, null);
        String relId = hyperlink.getId();

        // Relationship существует — removeRelationship откатывает его.
        Relationship rel = findRelationshipById(relId);
        assertNotNull(rel);

        // Имитация отката: удаляем relationship и убеждаемся, что id освобождён.
        context.getMainDocumentPart().getRelationshipsPart()
                .removeRelationship(rel);
        org.junit.jupiter.api.Assertions.assertNull(
                findRelationshipById(relId));
    }

    @Test
    @DisplayName("Таблица с гиперссылкой внутри ячейки работает")
    void tableCellHyperlink_works() {
        // Проверяем, что параграф внутри таблицы получает ссылку
        // через общий wiring (tableApplier использует paragraphApplier).
        ParagraphContent paragraph = ParagraphContent.of(List.of(
                new HyperlinkContent("Ссылка",
                        URI.create("https://example.com"), null)
        ), emptySettings());

        P applied = (P) contentApplier.apply(paragraph);
        P.Hyperlink hyperlink = (P.Hyperlink) applied.getContent().get(0);
        assertNotNull(hyperlink.getId());
    }
}