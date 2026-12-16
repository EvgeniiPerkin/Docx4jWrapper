package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.List;
import java.util.Set;

import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.NumberingDefinitionsPart;
import org.docx4j.wml.Numbering;
import org.docx4j.wml.P;
import org.docx4j.wml.PPrBase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.FooterBuilder;
import ru.dev.docx4j_wrapper.builder.HeaderBuilder;
import ru.dev.docx4j_wrapper.builder.NumberingBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.content.FooterContent;
import ru.dev.docx4j_wrapper.content.HeaderContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.NumberingDefinition;
import ru.dev.docx4j_wrapper.settings.NumberingReference;
import ru.dev.docx4j_wrapper.settings.enums.NumberingFormat;
import ru.dev.docx4j_wrapper.settings.enums.NumberSuffix;

/**
 * Тесты нумерации в колонтитулах.
 *
 * <p>Applier собирается через {@link Docx4jDocumentWiring} — тот же
 * wiring, что создаёт {@code DocumentBuilder}. Проверяем не только
 * наличие {@code w:numPr} в абзаце колонтитула, но и разрешимость
 * {@code w:numId} через {@code NumberingDefinitionsPart}: определение
 * нумерации действительно зарегистрировано общим
 * {@code Docx4jNumberingApplier}, а не только записана ссылка.</p>
 */
@DisplayName("Нумерация в колонтитулах")
class Docx4jHeaderFooterNumberingTest {

    private DocumentContext context;
    private Docx4jDocumentWiring wiring;

    @BeforeEach
    void setUp() throws Exception {
        context = DocumentFactory.create();

        // Пустой реестр стилей — как у DocumentBuilder без addStyle.
        wiring = new Docx4jDocumentWiring(context, Set.of());
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private NumberingDefinition decimalList() {
        return NumberingBuilder.create()
                .level(0)
                    .numFormat(NumberingFormat.DECIMAL)
                    .suffix(NumberSuffix.TAB)
                .build();
    }

    private PartName headerPartName() {
        try {
            return new PartName("/word/header1.xml");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create PartName", e);
        }
    }

    private PartName footerPartName() {
        try {
            return new PartName("/word/footer1.xml");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create PartName", e);
        }
    }

    private PartName numberingPartName() {
        try {
            return new PartName("/word/numbering.xml");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create PartName", e);
        }
    }

    /** Первый абзац {@code w:p} из содержимого части колонтитула. */
    private static P firstParagraph(List<Object> content) {
        assertEquals(1, content.size(), "Часть колонтитула должна содержать один блок");
        assertTrue(content.get(0) instanceof P, "Блок должен быть абзацем");
        return (P) content.get(0);
    }

    /**
     * Проверяет разрешимость {@code numId}: в {@code NumberingDefinitionsPart}
     * существует {@code w:num} с таким id, и он ссылается на существующий
     * {@code w:abstractNum}.
     */
    private void assertNumberingResolvable(BigInteger numId) {
        assertNotNull(numId, "w:numId абзаца должен быть установлен");

        NumberingDefinitionsPart numberingPart = (NumberingDefinitionsPart)
                context.getWordPackage().getParts().get(numberingPartName());
        assertNotNull(numberingPart,
                "NumberingDefinitionsPart должна быть зарегистрирована в пакете");

        Numbering numbering = numberingPart.getJaxbElement();
        assertNotNull(numbering, "w:numbering не должен быть пустым");

        Numbering.Num num = numbering.getNum().stream()
                .filter(n -> numId.equals(n.getNumId()))
                .findFirst()
                .orElse(null);
        assertNotNull(num,
                "w:num с numId=" + numId + " должен существовать в numbering part");

        // Разрешимость до конца: w:num → w:abstractNum.
        BigInteger abstractNumId = num.getAbstractNumId().getVal();
        assertNotNull(abstractNumId, "w:num должен ссылаться на abstractNumId");

        boolean abstractExists = numbering.getAbstractNum().stream()
                .anyMatch(a -> abstractNumId.equals(a.getAbstractNumId()));
        assertTrue(abstractExists,
                "w:abstractNum с abstractNumId=" + abstractNumId
                        + ", на который ссылается w:num, должен существовать");
    }

    // ---------------------------------------------------------------------
    // Тесты
    // ---------------------------------------------------------------------

    @Test
    @DisplayName("Нумерованный список в header → w:numPr + разрешимый numId")
    void header_numberedParagraph_hasNumPrResolvableInNumberingPart() {
        HeaderContent content = new HeaderBuilder()
                .add(new ParagraphBuilder()
                        .text("Пункт списка")
                        .numbering(new NumberingReference(decimalList(), 0))
                        .build())
                .build();

        HeaderPart part = new Docx4jHeaderFooterApplier(wiring.contentApplier())
                .createHeaderPart(content, headerPartName());

        P paragraph = firstParagraph(part.getJaxbElement().getContent());

        assertNotNull(paragraph.getPPr(), "У абзаца должен быть PPr");
        PPrBase.NumPr numPr = paragraph.getPPr().getNumPr();
        assertNotNull(numPr, "У абзаца должен быть w:numPr");
        assertEquals(BigInteger.ZERO, numPr.getIlvl().getVal(),
                "Уровень нумерации должен быть 0");

        assertNumberingResolvable(numPr.getNumId().getVal());
    }

    @Test
    @DisplayName("Нумерованный список в footer → w:numPr + разрешимый numId")
    void footer_numberedParagraph_hasNumPrResolvableInNumberingPart() {
        FooterContent content = new FooterBuilder()
                .add(new ParagraphBuilder()
                        .text("Пункт списка")
                        .numbering(new NumberingReference(decimalList(), 0))
                        .build())
                .build();

        FooterPart part = new Docx4jHeaderFooterApplier(wiring.contentApplier())
                .createFooterPart(content, footerPartName());

        P paragraph = firstParagraph(part.getJaxbElement().getContent());

        assertNotNull(paragraph.getPPr(), "У абзаца должен быть PPr");
        PPrBase.NumPr numPr = paragraph.getPPr().getNumPr();
        assertNotNull(numPr, "У абзаца должен быть w:numPr");
        assertEquals(BigInteger.ZERO, numPr.getIlvl().getVal(),
                "Уровень нумерации должен быть 0");

        assertNumberingResolvable(numPr.getNumId().getVal());
    }
}