package ru.dev.docx4j_wrapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;

import org.docx4j.openpackaging.parts.WordprocessingML.NumberingDefinitionsPart;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.Numbering;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.PPrBase;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.NumberingBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.NumberingDefinition;
import ru.dev.docx4j_wrapper.settings.NumberingReference;
import ru.dev.docx4j_wrapper.settings.enums.NumberingFormat;
import ru.dev.docx4j_wrapper.settings.enums.NumberSuffix;

/**
 * Интеграционный тест: нумерованный абзац → DOCX → перезагрузка →
 * проверка {@code w:numPr} и {@code NumberingDefinitionsPart}.
 */
class NumberingIntegrationTest {

    @Test
    void numberedParagraph_roundTrip() throws Exception {
        // 1. Создаём определение нумерации
        NumberingDefinition definition = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .suffix(NumberSuffix.TAB)
                .build();

        NumberingReference reference =
                new NumberingReference(definition, 0);

        // 2. Создаём абзац с нумерацией
        ParagraphContent content = new ParagraphBuilder()
                .text("Первый пункт")
                .numbering(reference)
                .build();

        // 3. Строим документ
        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);
        builder.content().add(content);

        // 4. Сохраняем
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        context.getWordPackage().save(out);
        byte[] bytes = out.toByteArray();
        assertTrue(bytes.length > 0);

        // 5. Перезагружаем
        WordprocessingMLPackage reloaded =
                WordprocessingMLPackage.load(new ByteArrayInputStream(bytes));

        // 6. Проверяем NumberingDefinitionsPart
        PartName pn = new PartName("/word/numbering.xml");
        NumberingDefinitionsPart numberingPart =
                (NumberingDefinitionsPart) reloaded.getParts().get(pn);
        assertNotNull(numberingPart,
                "NumberingDefinitionsPart must exist after reload");

        Numbering numbering = numberingPart.getJaxbElement();
        assertNotNull(numbering, "Numbering element must not be null");
        assertEquals(1, numbering.getAbstractNum().size(),
                "Expected 1 abstractNum");
        assertEquals(1, numbering.getNum().size(),
                "Expected 1 num");

        // 7. Проверяем w:numPr в абзаце
        P paragraph = findFirstParagraph(reloaded);
        assertNotNull(paragraph, "Paragraph must exist");
        PPr pPr = paragraph.getPPr();
        assertNotNull(pPr, "PPr must exist");
        PPrBase.NumPr numPr = pPr.getNumPr();
        assertNotNull(numPr, "NumPr must exist");

        assertEquals(BigInteger.ZERO, numPr.getIlvl().getVal(),
                "ilvl must be 0");
        assertNotNull(numPr.getNumId(), "numId must exist");
        assertEquals(BigInteger.ONE, numPr.getNumId().getVal(),
                "numId must be 1");
    }

    @Test
    void multipleNumberedParagraphs_sameList() throws Exception {
        NumberingDefinition definition = NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .suffix(NumberSuffix.TAB)
                .build();

        NumberingReference reference =
                new NumberingReference(definition, 0);

        DocumentContext context = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(context);

        ParagraphContent p1 = new ParagraphBuilder()
                .text("Первый")
                .numbering(reference)
                .build();
        ParagraphContent p2 = new ParagraphBuilder()
                .text("Второй")
                .numbering(reference)
                .build();

        builder.content().add(p1);
        builder.content().add(p2);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        context.getWordPackage().save(out);
        byte[] bytes = out.toByteArray();

        WordprocessingMLPackage reloaded =
                WordprocessingMLPackage.load(new ByteArrayInputStream(bytes));

        // Оба абзаца должны ссылаться на один numId
        java.util.List<P> numberedParagraphs = findNumberedParagraphs(reloaded);
        assertEquals(2, numberedParagraphs.size(),
                "Expected 2 numbered paragraphs");

        BigInteger firstNumId = numberedParagraphs.get(0)
                .getPPr().getNumPr().getNumId().getVal();
        BigInteger secondNumId = numberedParagraphs.get(1)
                .getPPr().getNumPr().getNumId().getVal();

        assertEquals(firstNumId, secondNumId,
                "Both paragraphs must reference the same numId");
    }

    private static P findFirstParagraph(WordprocessingMLPackage pkg) {
        for (Object obj : pkg.getMainDocumentPart()
                .getJaxbElement().getBody().getContent()) {
            if (obj instanceof P) {
                P p = (P) obj;
                if (p.getPPr() != null && p.getPPr().getNumPr() != null) {
                    return p;
                }
            }
        }
        return null;
    }

    private static java.util.List<P> findNumberedParagraphs(
            WordprocessingMLPackage pkg) {
        java.util.List<P> result = new java.util.ArrayList<>();
        for (Object obj : pkg.getMainDocumentPart()
                .getJaxbElement().getBody().getContent()) {
            if (obj instanceof P) {
                P p = (P) obj;
                if (p.getPPr() != null && p.getPPr().getNumPr() != null) {
                    result.add(p);
                }
            }
        }
        return result;
    }
}
