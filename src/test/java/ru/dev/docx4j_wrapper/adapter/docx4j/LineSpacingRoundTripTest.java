package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.OutputStream;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.P;
import org.docx4j.wml.PPrBase;
import org.docx4j.wml.STLineSpacingRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;

/**
 * Round-trip тест межстрочного интервала: сохранение абзаца
 * с {@code w:line}/{@code w:lineRule}, перезагрузка DOCX и
 * проверка значений в JAXB-модели.
 */
@DisplayName("Round-trip: межстрочный интервал")
class LineSpacingRoundTripTest {

    @Test
    @DisplayName("AUTO, EXACT и AT_LEAST переживают сохранение и загрузку DOCX")
    void lineSpacing_roundTrip() throws Exception {
        DocumentContext context = DocumentFactory.create();
        Docx4jDocumentWiring wiring =
                new Docx4jDocumentWiring(context, Set.of());

        addParagraph(context, wiring, "auto-1.5",
                new ParagraphBuilder().lineSpacingMultiple(1.5));
        addParagraph(context, wiring, "auto-1.15",
                new ParagraphBuilder().lineSpacingMultiple(1.15));
        addParagraph(context, wiring, "exact",
                new ParagraphBuilder().lineSpacingExact(14.0));
        addParagraph(context, wiring, "atLeast",
                new ParagraphBuilder().lineSpacingAtLeast(12.0));
        addParagraph(context, wiring, "plain", new ParagraphBuilder());

        Path file = Paths.get("target", "test-docs",
                "line-spacing-roundtrip.docx");
        Files.createDirectories(file.getParent());
        Files.deleteIfExists(file);
        try (OutputStream out = Files.newOutputStream(file)) {
            context.getWordPackage().save(out);
        }

        WordprocessingMLPackage reloaded =
                WordprocessingMLPackage.load(file.toFile());

        assertEquals(BigInteger.valueOf(360),
                spacingOf(reloaded, "auto-1.5").getLine());
        assertEquals(STLineSpacingRule.AUTO,
                spacingOf(reloaded, "auto-1.5").getLineRule());

        // 1.15 * 240 = 276 — произвольный коэффициент сохраняется точно.
        assertEquals(BigInteger.valueOf(276),
                spacingOf(reloaded, "auto-1.15").getLine());
        assertEquals(STLineSpacingRule.AUTO,
                spacingOf(reloaded, "auto-1.15").getLineRule());

        // 14 pt = 280 twips.
        assertEquals(BigInteger.valueOf(280),
                spacingOf(reloaded, "exact").getLine());
        assertEquals(STLineSpacingRule.EXACT,
                spacingOf(reloaded, "exact").getLineRule());

        // 12 pt = 240 twips.
        assertEquals(BigInteger.valueOf(240),
                spacingOf(reloaded, "atLeast").getLine());
        assertEquals(STLineSpacingRule.AT_LEAST,
                spacingOf(reloaded, "atLeast").getLineRule());

        // Без интервала — Spacing отсутствует.
        assertNull(spacingOf(reloaded, "plain"));
    }

    private static void addParagraph(
            DocumentContext context, Docx4jDocumentWiring wiring,
            String marker, ParagraphBuilder builder) {

        Object paragraph = wiring.contentApplier()
                .apply(builder.text(marker).build());

        context.getMainDocumentPart().getJaxbElement()
                .getBody().getContent().add(paragraph);
    }

    private static PPrBase.Spacing spacingOf(
            WordprocessingMLPackage reloaded, String marker) {

        for (Object object : reloaded.getMainDocumentPart()
                .getJaxbElement().getBody().getContent()) {

            if (!(object instanceof P)) {
                continue;
            }

            P paragraph = (P) object;
            String text = paragraph.getContent().stream()
                    .map(LineSpacingRoundTripTest::unwrap)
                    .filter(org.docx4j.wml.R.class::isInstance)
                    .map(org.docx4j.wml.R.class::cast)
                    .flatMap(r -> r.getContent().stream())
                    .map(LineSpacingRoundTripTest::unwrap)
                    .filter(org.docx4j.wml.Text.class::isInstance)
                    .map(org.docx4j.wml.Text.class::cast)
                    .map(org.docx4j.wml.Text::getValue)
                    .findFirst().orElse("");

            if (marker.equals(text)) {
                assertNotNull(paragraph.getPPr(),
                        "Абзац '" + marker + "' должен иметь PPr");
                return paragraph.getPPr().getSpacing();
            }
        }

        throw new AssertionError("Абзац с маркером '" + marker
                + "' не найден в теле документа");
    }

    /** Разворачивает {@code JAXBElement} в JAXB-объект. */
    private static Object unwrap(Object element) {
        if (element instanceof jakarta.xml.bind.JAXBElement<?>) {
            return ((jakarta.xml.bind.JAXBElement<?>) element).getValue();
        }
        return element;
    }
}