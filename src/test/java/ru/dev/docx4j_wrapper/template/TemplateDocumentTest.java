package ru.dev.docx4j_wrapper.template;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertSame;

class TemplateDocumentTest {

    @TempDir
    Path tempDir;

    @Test
    void loadRejectsNullPath() {
        assertThrows(NullPointerException.class,
                () -> TemplateDocument.load(null));
    }

    @Test
    void loadWrapsErrors() {
        Path missing = tempDir.resolve("missing.docx");

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> TemplateDocument.load(missing));

        assertNotNull(e.getMessage());
        assertNotNull(e.getCause());
    }

    @Test
    void replaceRejectsNull() {
        TemplateDocument doc = createSimpleDoc();

        assertThrows(NullPointerException.class, () -> doc.replace(null));
    }

    @Test
    void replaceReturnsSameInstance() {
        TemplateDocument doc = createSimpleDoc();
        TemplateReplacements r = new TemplateReplacements(Map.of("a", "1"));

        assertSame(doc, doc.replace(r));
    }

    @Test
    void saveRejectsNullPath() {
        TemplateDocument doc = createSimpleDoc();

        assertThrows(NullPointerException.class, () -> doc.save(null));
    }

    @Test
    void loadSaveRoundTrip() throws Exception {
        Path source = createSimpleDocFile();

        TemplateDocument doc = TemplateDocument.load(source);
        doc.replace(new TemplateReplacements(Map.of("x", "y")));

        Path out = tempDir.resolve("out.docx");
        doc.save(out);

        assertDoesNotThrow(() -> TemplateDocument.load(out));
        assertThrows(IllegalStateException.class,
                () -> TemplateDocument.load(tempDir.resolve("nope.docx")));
    }

    private TemplateDocument createSimpleDoc() {
        try {
            DocumentContext ctx = DocumentFactory.create();
            DocumentBuilder builder = new DocumentBuilder(ctx);
            builder.content().add(new ParagraphBuilder().text("Hello {{name}}").build());
            builder.apply();

            Path file = Files.createTempFile("tpl", ".docx");
            ctx.getWordPackage().save(file.toFile());
            file.toFile().deleteOnExit();

            return TemplateDocument.load(file);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private Path createSimpleDocFile() throws Exception {
        DocumentContext ctx = DocumentFactory.create();
        DocumentBuilder builder = new DocumentBuilder(ctx);
        builder.content().add(new ParagraphBuilder().text("Hello {{name}}").build());
        builder.apply();

        Path file = tempDir.resolve("tpl.docx");
        ctx.getWordPackage().save(file.toFile());
        return file;
    }
}