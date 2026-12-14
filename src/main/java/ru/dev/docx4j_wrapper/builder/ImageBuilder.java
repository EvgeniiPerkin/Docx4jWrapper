package ru.dev.docx4j_wrapper.builder;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.docx4j.XmlUtils;
import org.docx4j.dml.wordprocessingDrawing.Anchor;
import org.docx4j.dml.wordprocessingDrawing.CTWrapNone;
import org.docx4j.dml.wordprocessingDrawing.CTWrapSquare;
import org.docx4j.dml.wordprocessingDrawing.CTWrapTight;
import org.docx4j.dml.wordprocessingDrawing.CTWrapThrough;
import org.docx4j.dml.wordprocessingDrawing.CTWrapTopBottom;
import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.docx4j.dml.wordprocessingDrawing.STWrapText;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.WordprocessingML.BinaryPartAbstractImage;
import org.docx4j.wml.Drawing;
import org.docx4j.wml.P;
import org.docx4j.wml.R;

import jakarta.xml.bind.JAXBElement;

/**
 * Builder для вставки изображений (JPG, PNG) в DOCX-документ.
 *
 * Результат — абзац {@code w:p} с одним run'ом {@code w:r},
 * содержащим {@code w:drawing} с inline-изображением.
 *
 * Пример:
 * <pre>
 *   ImageBuilder builder = new ImageBuilder(wordMLPackage);
 *   P paragraph = builder
 *           .addImage(new File("image.png"), 3810000, 2857500)
 *           .build();
 *   mainDocumentPart.getContent().add(paragraph);
 * </pre>
 * @deprecated Старое API вне {@code ContentBlock}-паттерна: работает с
 * {@code docx4j} напрямую и возвращает {@code w:p}. Используйте
 * {@link ImageContentBuilder} + {@code Docx4jImageApplier}.
 */
@Deprecated
public final class ImageBuilder {

    private final WordprocessingMLPackage wordMLPackage;

    private final P paragraph;
    private final R run;
    private final Drawing drawing;

    // Счётчик уникальных id для wp:docPr/@id и pic:cNvPr/@id.
    // Статический, чтобы id не повторялись между разными
    // экземплярами ImageBuilder в одном документе.
    private static int nextDocId = 1;

    // Тип обтекания текстом для плавающего изображения.
    // Значение по умолчанию — SQUARE (как в Word для новых фигур).
    private TextWrap textWrap = TextWrap.SQUARE;

    // Последний созданный anchor. Хранится, чтобы textWrap(...)
    // можно было вызывать и после addFloatingImage — обтекание
    // применится к уже созданному anchor.
    private Anchor lastAnchor;

    @Deprecated
    public ImageBuilder(WordprocessingMLPackage wordMLPackage) {
        this.wordMLPackage = Objects.requireNonNull(wordMLPackage, "wordMLPackage");

        // Структура: w:p -> w:r -> w:drawing -> wp:inline
        this.paragraph = new P();
        this.run = new R();
        this.drawing = new Drawing();

        this.run.getContent().add(drawing);
        this.paragraph.getContent().add(run);
    }

    /**
     * Добавляет изображение из файла.
     *
     * Поддерживаются JPG и PNG — формат определяется docx4j
     * по содержимому файла, MIME-тип задавать не нужно.
     *
     * @param imageFile файл изображения (JPG или PNG)
     * @param widthEmu  ширина в EMU (914400 EMU = 1 дюйм)
     * @param heightEmu высота в EMU (914400 EMU = 1 дюйм)
     */
    public ImageBuilder addImage(File imageFile, long widthEmu, long heightEmu) {
        Objects.requireNonNull(imageFile, "imageFile");

        try {
            // 1. Создаём ImagePart из файла.
            // docx4j сам определяет формат (PNG/JPG) по содержимому,
            // добавляет part в пакет и создаёт relationship
            // к основному документу (word/media/imageN.png).
            BinaryPartAbstractImage imagePart =
                    BinaryPartAbstractImage.createImagePart(wordMLPackage, imageFile);

            // 2. Создаём элемент wp:inline.
            // Атрибут r:embed берётся из relationship,
            // созданного на шаге 1 (imagePart.getRelLast()).
            // cx/cy — размеры в EMU.
            Inline inline = imagePart.createImageInline(
                    imageFile.getName(), // имя (wp:docPr/@name)
                    imageFile.getName(), // alt-текст (wp:docPr/@descr)
                    nextDocId,           // wp:docPr/@id
                    nextDocId,           // pic:cNvPr/@id
                    widthEmu,            // ширина в EMU
                    heightEmu,           // высота в EMU
                    false                // false = встроить, а не ссылка
            );

            // 3. Помещаем wp:inline внутрь w:drawing
            drawing.getAnchorOrInline().add(inline);

            nextDocId++;
            return this;
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Не удалось добавить изображение: " + imageFile, e);
        }
    }

    /**
     * Задаёт тип обтекания текстом для плавающего изображения.
     *
     * Можно вызывать до или после {@link #addFloatingImage} —
     * результат один и тот же: обтекание применяется к создаваемому
     * (или уже созданному) anchor.
     *
     * @param wrap тип обтекания; по умолчанию — {@link TextWrap#SQUARE}
     */
    public ImageBuilder textWrap(TextWrap wrap) {
        this.textWrap = Objects.requireNonNull(wrap, "wrap");
        // Если anchor уже создан — применяем обтекание к нему.
        if (lastAnchor != null) {
            applyWrap(lastAnchor, wrap);
        }
        return this;
    }

    /**
     * Добавляет плавающее изображение с обтеканием текстом.
     *
     * В отличие от {@link #addImage}, создаёт элемент {@code wp:anchor}
     * (а не {@code wp:inline}), поэтому изображение «плавает», а текст
     * обтекает его согласно типу {@link TextWrap}, заданному методом
     * {@link #textWrap(TextWrap)} (по умолчанию — {@link TextWrap#SQUARE}).
     *
     * Позиция — в левом верхнем углу страницы
     * ({@code relativeFrom="page"}, смещение 0).
     *
     * @param imageFile файл изображения (JPG или PNG)
     * @param widthEmu  ширина в EMU (914400 EMU = 1 дюйм)
     * @param heightEmu высота в EMU (914400 EMU = 1 дюйм)
     */
    public ImageBuilder addFloatingImage(File imageFile, long widthEmu, long heightEmu) {
        Objects.requireNonNull(imageFile, "imageFile");

        if (widthEmu <= 0 || heightEmu <= 0) {
            throw new IllegalArgumentException("Размеры изображения должны быть положительными");
        }

        try {
            BinaryPartAbstractImage imagePart =
                    BinaryPartAbstractImage.createImagePart(wordMLPackage, imageFile);

            String name = imageFile.getName();
            String alt = name;
            String rEmbedId = imagePart.getRelLast().getId();

            Map<String, String> mappings = new HashMap<>();
            mappings.put("cx", Long.toString(widthEmu));
            mappings.put("cy", Long.toString(heightEmu));
            mappings.put("name", XmlUtils.escapeForTemplate(name));
            mappings.put("alt", XmlUtils.escapeForTemplate(alt));
            mappings.put("rEmbedId", rEmbedId);

            // ID должны быть уникальными в пределах документа.
            int docPrId = nextDocId++;
            int picId = nextDocId++;

            mappings.put("id1", Integer.toString(docPrId));
            mappings.put("id2", Integer.toString(picId));

            String wrap = wrapXml(textWrap);
            mappings.put("wrapXml",
                    wrap == null || wrap.isBlank()
                            ? "<wp:wrapNone/>"
                            : wrap);

            String ml =
                    "<wp:anchor"
                    + " xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\""
                    + " xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\""
                    + " xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\""
                    + " xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\""
                    + " distT=\"0\" distB=\"0\" distL=\"114300\" distR=\"114300\""
                    + " simplePos=\"0\" relativeHeight=\"2\""
                    + " behindDoc=\"0\" locked=\"0\""
                    + " layoutInCell=\"1\" allowOverlap=\"1\">"

                    + "<wp:simplePos x=\"0\" y=\"0\"/>"

                    + "<wp:positionH relativeFrom=\"page\">"
                    + "<wp:posOffset>0</wp:posOffset>"
                    + "</wp:positionH>"

                    + "<wp:positionV relativeFrom=\"page\">"
                    + "<wp:posOffset>0</wp:posOffset>"
                    + "</wp:positionV>"

                    + "<wp:extent cx=\"${cx}\" cy=\"${cy}\"/>"
                    + "<wp:effectExtent l=\"0\" t=\"0\" r=\"0\" b=\"0\"/>"

                    + "${wrapXml}"

                    + "<wp:docPr id=\"${id1}\" name=\"${name}\" descr=\"${alt}\"/>"

                    + "<wp:cNvGraphicFramePr>"
                    + "<a:graphicFrameLocks noChangeAspect=\"1\"/>"
                    + "</wp:cNvGraphicFramePr>"

                    + "<a:graphic>"
                    + "<a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">"
                    + "<pic:pic>"

                    + "<pic:nvPicPr>"
                    + "<pic:cNvPr id=\"${id2}\" name=\"${name}\"/>"
                    + "<pic:cNvPicPr/>"
                    + "</pic:nvPicPr>"

                    + "<pic:blipFill>"
                    + "<a:blip r:embed=\"${rEmbedId}\"/>"
                    + "<a:stretch><a:fillRect/></a:stretch>"
                    + "</pic:blipFill>"

                    + "<pic:spPr>"
                    + "<a:xfrm>"
                    + "<a:off x=\"0\" y=\"0\"/>"
                    + "<a:ext cx=\"${cx}\" cy=\"${cy}\"/>"
                    + "</a:xfrm>"
                    + "<a:prstGeom prst=\"rect\">"
                    + "<a:avLst/>"
                    + "</a:prstGeom>"
                    + "</pic:spPr>"

                    + "</pic:pic>"
                    + "</a:graphicData>"
                    + "</a:graphic>"
                    + "</wp:anchor>";

            Object result = XmlUtils.unmarshallFromTemplate(ml, mappings);

            Anchor anchor;

            if (result instanceof JAXBElement<?>) {
                anchor = (Anchor) ((JAXBElement<?>) result).getValue();
            } else {
                anchor = (Anchor) result;
            }

            // Добавляем Anchor в w:drawing.
            drawing.getAnchorOrInline().add(anchor);

            this.lastAnchor = anchor;

            return this;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Не удалось добавить плавающее изображение: " + imageFile, e);
        }
    }


    /**
     * Возвращает готовый абзац с изображением.
     */
    public P build() {
        return paragraph;
    }

    /**
     * Возвращает XML-строку wrap-элемента для заданного типа обтекания.
     * В anchor должен быть ровно один wrap-элемент.
     */
    private static String wrapXml(TextWrap wrap) {
        return switch (wrap) {
            case NONE -> "<wp:wrapNone/>";
            case SQUARE -> "<wp:wrapSquare wrapText=\"both\" distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\"/>";
            case TIGHT -> "<wp:wrapTight wrapText=\"both\" distL=\"0\" distR=\"0\"/>";
            case THROUGH -> "<wp:wrapThrough wrapText=\"both\" distL=\"0\" distR=\"0\"/>";
            case TOP_AND_BOTTOM -> "<wp:wrapTopAndBottom distT=\"0\" distB=\"0\"/>";
        };
    }

    /**
     * Применяет тип обтекания к уже созданному anchor:
     * сбрасывает все wrap-элементы и выставляет нужный.
     */
    private static void applyWrap(Anchor anchor, TextWrap wrap) {
        // В anchor может быть только один wrap-элемент — сбрасываем все.
        anchor.setWrapNone(null);
        anchor.setWrapSquare(null);
        anchor.setWrapTight(null);
        anchor.setWrapThrough(null);
        anchor.setWrapTopAndBottom(null);

        switch (wrap) {
            case NONE -> anchor.setWrapNone(new CTWrapNone());
            case SQUARE -> {
                CTWrapSquare w = new CTWrapSquare();
                w.setWrapText(STWrapText.BOTH_SIDES);
                w.setDistT(0L);
                w.setDistB(0L);
                w.setDistL(0L);
                w.setDistR(0L);
                anchor.setWrapSquare(w);
            }
            case TIGHT -> {
                CTWrapTight w = new CTWrapTight();
                w.setWrapText(STWrapText.BOTH_SIDES);
                w.setDistL(0L);
                w.setDistR(0L);
                anchor.setWrapTight(w);
            }
            case THROUGH -> {
                CTWrapThrough w = new CTWrapThrough();
                w.setWrapText(STWrapText.BOTH_SIDES);
                w.setDistL(0L);
                w.setDistR(0L);
                anchor.setWrapThrough(w);
            }
            case TOP_AND_BOTTOM -> {
                CTWrapTopBottom w = new CTWrapTopBottom();
                w.setDistT(0L);
                w.setDistB(0L);
                anchor.setWrapTopAndBottom(w);
            }
        }
    }

    /**
     * Тип обтекания текстом для плавающего изображения.
     * Соответствует параметру «Обтекание текстом» в Word.
     */
    public enum TextWrap {
        /** Без обтекания — текст не обтекает изображение. */
        NONE,
        /** Текст обтекает изображение по прямоугольнику (по умолчанию). */
        SQUARE,
        /** Текст обтекает изображение по контуру. */
        TIGHT,
        /** Текст обтекает изображение, включая «дыры» внутри контура. */
        THROUGH,
        /** Текст только сверху и снизу изображения. */
        TOP_AND_BOTTOM
    }
}
