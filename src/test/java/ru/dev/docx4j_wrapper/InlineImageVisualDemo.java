package ru.dev.docx4j_wrapper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.ContentBuilder;
import ru.dev.docx4j_wrapper.builder.ImageContentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.ImagePlacement;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;
import ru.dev.docx4j_wrapper.settings.enums.WrapType;

/**
 * Временный визуальный тест: создаёт demo-images.docx со всеми
 * вариантами добавления изображений для ручной проверки человеком.
 */
@DisplayName("Визуальное демо всех вариантов inline-изображений")
class InlineImageVisualDemo {

    @Test
    void createDemoDocument() throws Exception {
        DocumentContext context = DocumentFactory.create();
        ContentBuilder content = new ContentBuilder(context);

        byte[] red = png(Color.RED, 200, 100);
        byte[] blue = png(Color.BLUE, 150, 150);
        Path workDir = java.nio.file.Path.of("target", "test-docs");
        Files.createDirectories(workDir);
        Path pngFile = workDir.resolve("demo-green.png");
        Files.write(pngFile, png(new Color(0, 160, 0), 300, 80));

        TextStyle bold = new TextStyle(null, null, true, null, null, null);

        // 1. Text → inline image → text в одном абзаце
        content.add(new ParagraphBuilder()
                .addText("1. Текст ")
                .addImage(red, 1800000L, 900000L)
                .addText(" — текст после изображения")
                .build());

        // 2. Несколько изображений в абзаце
        content.add(new ParagraphBuilder()
                .addText("2. ")
                .addImage(blue, 900000L, 900000L)
                .addText(" и ")
                .addImage(red, 900000L, 900000L)
                .addText(" и ")
                .addImage(blue, 900000L, 900000L)
                .build());

        // 3. addImage(byte[], w, h) + стили текста до/после
        content.add(new ParagraphBuilder()
                .addText("3. Жирный ", bold)
                .addImage(pngFile, 2400000L, 640000L)
                .addText(" и курсив ", new TextStyle(null, null, null, true, null, null))
                .alignment(ParagraphAlignment.CENTER)
                .build());

        // 4. addImage(InputStream, w, h)
        content.add(new ParagraphBuilder()
                .addText("4. Из InputStream: ")
                .addImage(new ByteArrayInputStream(blue), 1200000L, 600000L)
                .build());

        // 5. addImage(Path, w, h)
        content.add(new ParagraphBuilder()
                .addText("5. Из Path: ")
                .addImage(pngFile, 1500000L, 400000L)
                .build());

        // 6. addImage(ImageContent, INLINE) — старый API
        content.add(new ParagraphBuilder()
                .addText("6. Из ImageContent(INLINE): ")
                .addImage(ImageContentBuilder.create()
                        .data(red).name("old.png").altText("Старый API")
                        .widthEmu(1200000L).heightEmu(600000L)
                        .build())
                .build());

        // 7. Standalone INLINE через ContentBuilder.add
        content.add(ImageContentBuilder.create()
                .data(blue).name("standalone-inline.png")
                .altText("Standalone INLINE")
                .widthEmu(1000000L).heightEmu(1000000L)
                .build());

        // 8-12. Standalone FLOATING со всеми WrapType
        float y = 3500000f;
        for (WrapType wrap : WrapType.values()) {
            content.add(ImageContentBuilder.create()
                    .data(red).name("floating-" + wrap.name().toLowerCase() + ".png")
                    .altText("FLOATING " + wrap)
                    .widthEmu(900000L).heightEmu(450000L)
                    .placement(ImagePlacement.FLOATING)
                    .horizontalPositionEmu(3000000L)
                    .verticalPositionEmu(Math.round(y))
                    .wrapType(wrap)
                    .build());
            y += 1500000f;
        }

        Path out = workDir.resolve("demo-images.docx");
        context.getWordPackage().save(out.toFile());
        System.out.println("Visual demo document: " + out);
    }

    private static byte[] png(Color color, int w, int h) throws IOException {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }
}