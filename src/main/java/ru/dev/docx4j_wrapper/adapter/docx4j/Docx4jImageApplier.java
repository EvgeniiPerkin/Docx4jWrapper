package ru.dev.docx4j_wrapper.adapter.docx4j;

import org.docx4j.dml.CTBlipFillProperties;
import org.docx4j.dml.CTBlip;
import org.docx4j.dml.CTNonVisualDrawingProps;
import org.docx4j.dml.CTGeomGuideList;
import org.docx4j.dml.CTNonVisualGraphicFrameProperties;
import org.docx4j.dml.CTNonVisualPictureProperties;
import org.docx4j.dml.CTPositiveSize2D;
import org.docx4j.dml.CTPresetGeometry2D;
import org.docx4j.dml.CTPoint2D;
import org.docx4j.dml.CTShapeProperties;
import org.docx4j.dml.CTStretchInfoProperties;
import org.docx4j.dml.CTTransform2D;
import org.docx4j.dml.Graphic;
import org.docx4j.dml.GraphicData;
import org.docx4j.dml.STShapeType;
import org.docx4j.dml.picture.CTPictureNonVisual;
import org.docx4j.dml.picture.Pic;
import org.docx4j.dml.wordprocessingDrawing.Anchor;
import org.docx4j.dml.wordprocessingDrawing.CTEffectExtent;
import org.docx4j.dml.wordprocessingDrawing.CTPosH;
import org.docx4j.dml.wordprocessingDrawing.CTPosV;
import org.docx4j.dml.wordprocessingDrawing.CTWrapSquare;
import org.docx4j.dml.wordprocessingDrawing.CTWrapThrough;
import org.docx4j.dml.wordprocessingDrawing.CTWrapTight;
import org.docx4j.dml.wordprocessingDrawing.CTWrapTopBottom;
import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.docx4j.dml.wordprocessingDrawing.STRelFromH;
import org.docx4j.dml.wordprocessingDrawing.STRelFromV;
import org.docx4j.openpackaging.parts.WordprocessingML.BinaryPartAbstractImage;
import org.docx4j.wml.Drawing;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;

import ru.dev.docx4j_wrapper.content.ImageContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.settings.enums.ImagePlacement;
import ru.dev.docx4j_wrapper.settings.enums.WrapType;

/**
 * Превращает {@link ImageContent} в wml-структуру docx4j.
 *
 * <p>Порядок:</p>
 * <ol>
 *   <li>{@code ImageContent} — модель с {@code byte[]}, размерами в EMU,
 *       именем и alt-текстом;</li>
 *   <li>создание {@code ImagePart} через
 *       {@code BinaryPartAbstractImage.createImagePart} — docx4j сам
 *       определяет формат (PNG/JPG), добавляет part в пакет
 *       ({@code word/media/imageN.ext}) и регистрирует relationship;</li>
 *   <li>создание {@code wp:inline} штатным API docx4j
 *       ({@code createImageInline}) с {@code r:embed} из relationship;</li>
 *   <li>обёртывание в {@code w:r} и {@code w:p}.</li>
 * </ol>
 *
 * <p>Поддерживается INLINE ({@code wp:inline}) и FLOATING
 * ({@code wp:anchor} с позиционированием относительно страницы).</p>
 *
 * <p><b>Идентификаторы.</b> {@code wp:docPr@id} и {@code pic:cNvPr@id}
 * генерируются счётчиком внутри {@link Docx4jInlineImageFactory};
 * при одном экземпляре фабрики на документ идентификаторы уникальны и
 * не конфликтуют между изображениями.</p>
 */
public final class Docx4jImageApplier {

    private final ObjectFactory factory = new ObjectFactory();
    private final Docx4jInlineImageFactory imageFactory;

    /**
     * Создаёт applier.
     *
     * @param context контекст документа; не {@code null}
     * @throws NullPointerException если {@code context} — {@code null}
     */
    public Docx4jImageApplier(DocumentContext context) {
        if (context == null) {
            throw new NullPointerException("Context must not be null");
        }
        this.imageFactory = new Docx4jInlineImageFactory(context);
    }

    /**
     * Создаёт applier с внешней фабрикой inline-изображений
     * (общий счётчик id для applier'ов документа).
     */
    Docx4jImageApplier(Docx4jInlineImageFactory imageFactory) {
        if (imageFactory == null) {
            throw new NullPointerException("Image factory must not be null");
        }
        this.imageFactory = imageFactory;
    }

    /**
     * Применяет изображение к документу: создаёт image part,
     * relationship, inline drawing и возвращает готовый абзац
     * со структурой {@code w:p > w:r > w:drawing > wp:inline}.
     *
     * @param content модель изображения; не {@code null}
     * @return абзац {@code w:p} с изображением
     * @throws NullPointerException     если {@code content} — {@code null}
     * @throws IllegalArgumentException если {@code content} не поддерживает
     *                                  INLINE-размещение
     * @throws IllegalStateException    если создание image part или inline
     *                                  завершилось ошибкой
     */
    public P apply(ImageContent content) {
        return apply(content, null);
    }

    /**
     * Применяет изображение; {@code targetPart} — владелец
     * relationship изображения (например {@code HeaderPart});
     * {@code null} — MainDocumentPart.
     */
    public P apply(ImageContent content,
            org.docx4j.openpackaging.parts.Part targetPart) {
        if (content == null) {
            throw new NullPointerException("Content must not be null");
        }

        try {
            // Метаданные и идентификаторы.
            String name = content.getName() != null
                    ? content.getName()
                    : "image";
            String altText = content.getAltText() != null
                    ? content.getAltText()
                    : name;

            int docPrId = imageFactory.nextId();

            if (content.getPlacement() == ImagePlacement.FLOATING) {
                // ImagePart + relationship (docx4j определяет формат сам).
                BinaryPartAbstractImage imagePart =
                        imageFactory.createImagePart(
                                content.getData(), targetPart);
                return buildFloatingParagraph(content, imagePart,
                        name, altText, docPrId);
            }

            // INLINE: image part создаётся внутри фабрики.
            return buildInlineParagraph(content,
                    name, altText, docPrId, targetPart);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to apply image to document", e);
        }
    }

    /** INLINE: wp:inline через общую фабрику. */
    private P buildInlineParagraph(ImageContent content,
            String name, String altText, int docPrId,
            org.docx4j.openpackaging.parts.Part targetPart) {
        Inline inline = imageFactory.createInline(
                content.getData(),
                name, altText,
                content.getWidthEmu(),
                content.getHeightEmu(),
                docPrId, targetPart);

        Drawing drawing = factory.createDrawing();
        drawing.getAnchorOrInline().add(inline);

        R run = factory.createR();
        run.getContent().add(factory.createRDrawing(drawing));
        P paragraph = factory.createP();
        paragraph.getContent().add(run);
        return paragraph;
    }

    /**
     * FLOATING: {@code wp:anchor}, собранный штатными JAXB-классами
     * docx4j 17.3.5. Координаты — относительно страницы, EMU.
     * Графика {@code pic:pic} повторяет структуру, создаваемую
     * {@code BinaryPartAbstractImage.createImageInline}, но с
     * relationship id из созданного image part.
     */
    private P buildFloatingParagraph(ImageContent content,
            BinaryPartAbstractImage imagePart,
            String name, String altText, int docPrId) {
        Anchor anchor = new Anchor();
        anchor.setDistT(0L);
        anchor.setDistB(0L);
        anchor.setDistL(114300L);
        anchor.setDistR(114300L);
        anchor.setSimplePosAttr(false);
        anchor.setRelativeHeight(2);
        anchor.setLayoutInCell(true);
        anchor.setAllowOverlap(true);

        // Обязательные по схеме CT_Anchor элементы simplePos и
        // effectExtent — без них Word отклоняет документ.
        CTPoint2D simplePos = new CTPoint2D();
        simplePos.setX(0L);
        simplePos.setY(0L);
        anchor.setSimplePos(simplePos);

        CTEffectExtent effectExtent = new CTEffectExtent();
        effectExtent.setL(0L);
        effectExtent.setT(0L);
        effectExtent.setR(0L);
        effectExtent.setB(0L);
        anchor.setEffectExtent(effectExtent);

        // Позиционирование относительно страницы.
        CTPosH posH = new CTPosH();
        posH.setRelativeFrom(STRelFromH.PAGE);
        posH.setPosOffset(content.getHorizontalPositionEmu().intValue());
        anchor.setPositionH(posH);

        CTPosV posV = new CTPosV();
        posV.setRelativeFrom(STRelFromV.PAGE);
        posV.setPosOffset(content.getVerticalPositionEmu().intValue());
        anchor.setPositionV(posV);

        // Размеры.
        CTPositiveSize2D extent = new CTPositiveSize2D();
        extent.setCx(content.getWidthEmu());
        extent.setCy(content.getHeightEmu());
        anchor.setExtent(extent);

        // Обтекание: ровно один wrap-элемент; behindDoc только
        // для BEHIND_TEXT.
        WrapType wrap = content.getWrapType();
        boolean behind = wrap == WrapType.BEHIND_TEXT;
        anchor.setBehindDoc(behind);
        switch (wrap) {
            case SQUARE -> {
                CTWrapSquare square = new CTWrapSquare();
                square.setWrapText(org.docx4j.dml.wordprocessingDrawing.STWrapText.BOTH_SIDES);
                square.setDistT(0L);
                square.setDistB(0L);
                square.setDistL(0L);
                square.setDistR(0L);
                anchor.setWrapSquare(square);
            }
            case TIGHT -> {
                CTWrapTight tight = new CTWrapTight();
                tight.setWrapText(org.docx4j.dml.wordprocessingDrawing.STWrapText.BOTH_SIDES);
                tight.setWrapPolygon(buildWrapPolygon(
                        content.getWidthEmu(), content.getHeightEmu()));
                anchor.setWrapTight(tight);
            }
            case TOP_AND_BOTTOM -> {
                anchor.setWrapTopAndBottom(new CTWrapTopBottom());
            }
            case BEHIND_TEXT, IN_FRONT_OF_TEXT -> {
                // В OOXML обтекание «сзади/спереди» выражается
                // через wp:wrapThrough + behindDoc.
                CTWrapThrough through = new CTWrapThrough();
                through.setWrapText(org.docx4j.dml.wordprocessingDrawing.STWrapText.BOTH_SIDES);
                through.setWrapPolygon(buildWrapPolygon(
                        content.getWidthEmu(), content.getHeightEmu()));
                anchor.setWrapThrough(through);
            }
        }

        anchor.setDocPr(createDocPr(name, altText, docPrId));

        CTNonVisualGraphicFrameProperties framePr =
                new CTNonVisualGraphicFrameProperties();
        org.docx4j.dml.CTGraphicalObjectFrameLocking locks =
                new org.docx4j.dml.CTGraphicalObjectFrameLocking();
        locks.setNoChangeAspect(true);
        framePr.setGraphicFrameLocks(locks);
        anchor.setCNvGraphicFramePr(framePr);

        anchor.setGraphic(buildPictureGraphic(imagePart,
                name, docPrId, content.getWidthEmu(),
                content.getHeightEmu()));

        Drawing drawing = factory.createDrawing();
        drawing.getAnchorOrInline().add(anchor);

        R run = factory.createR();
        run.getContent().add(factory.createRDrawing(drawing));
        P paragraph = factory.createP();
        paragraph.getContent().add(run);
        return paragraph;
    }

    /**
     * Прямоугольный контур обтекания для wrapTight/wrapThrough.
     * Word не открывает документ, если у этих обтеканий нет
     * {@code wp:wrapPolygon}; координаты — в EMU, как у extent.
     */
    private org.docx4j.dml.wordprocessingDrawing.CTWrapPath buildWrapPolygon(
            long widthEmu, long heightEmu) {
        org.docx4j.dml.wordprocessingDrawing.CTWrapPath polygon =
                new org.docx4j.dml.wordprocessingDrawing.CTWrapPath();
        polygon.setEdited(false);
        org.docx4j.dml.CTPoint2D start = new org.docx4j.dml.CTPoint2D();
        start.setX(0L);
        start.setY(0L);
        polygon.setStart(start);
        long[][] points = {
                {0L, heightEmu},
                {widthEmu, heightEmu},
                {widthEmu, 0L},
                {0L, 0L},
        };
        java.util.List<org.docx4j.dml.CTPoint2D> lineTo = new java.util.ArrayList<>();
        for (long[] p : points) {
            org.docx4j.dml.CTPoint2D pt = new org.docx4j.dml.CTPoint2D();
            pt.setX(p[0]);
            pt.setY(p[1]);
            lineTo.add(pt);
        }
        polygon.getLineTo().addAll(lineTo);
        return polygon;
    }

    /** {@code wp:docPr}: id, name, descr. */
    private CTNonVisualDrawingProps createDocPr(
            String name, String altText, int docPrId) {
        CTNonVisualDrawingProps docPr = new CTNonVisualDrawingProps();
        docPr.setId(docPrId);
        docPr.setName(name);
        docPr.setDescr(altText);
        return docPr;
    }

    /** {@code a:graphic > a:graphicData > pic:pic} со ссылкой на
     * relationship созданного image part. */
    private Graphic buildPictureGraphic(BinaryPartAbstractImage imagePart,
            String name, int picId, long cx, long cy) {
        String relId = imagePart.getRelLast().getId();

        CTBlip blip = new CTBlip();
        blip.setEmbed(relId);
        CTStretchInfoProperties stretch = new CTStretchInfoProperties();
        stretch.setFillRect(new org.docx4j.dml.CTRelativeRect());

        CTBlipFillProperties blipFill = new CTBlipFillProperties();
        blipFill.setBlip(blip);
        blipFill.setStretch(stretch);

        CTPoint2D off = new CTPoint2D();
        off.setX(0L);
        off.setY(0L);
        CTPositiveSize2D ext = new CTPositiveSize2D();
        ext.setCx(cx);
        ext.setCy(cy);
        CTTransform2D xfrm = new CTTransform2D();
        xfrm.setOff(off);
        xfrm.setExt(ext);

        CTPresetGeometry2D prstGeom = new CTPresetGeometry2D();
        prstGeom.setPrst(STShapeType.RECT);
        prstGeom.setAvLst(new CTGeomGuideList());

        CTShapeProperties spPr = new CTShapeProperties();
        spPr.setXfrm(xfrm);
        spPr.setPrstGeom(prstGeom);

        CTPictureNonVisual nvPicPr = new CTPictureNonVisual();
        CTNonVisualDrawingProps cnvPr = new CTNonVisualDrawingProps();
        cnvPr.setId(picId);
        cnvPr.setName(name);
        nvPicPr.setCNvPr(cnvPr);
        nvPicPr.setCNvPicPr(new CTNonVisualPictureProperties());

        Pic pic = new Pic();
        pic.setNvPicPr(nvPicPr);
        pic.setBlipFill(blipFill);
        pic.setSpPr(spPr);

        GraphicData graphicData = new GraphicData();
        graphicData.setUri(
                "http://schemas.openxmlformats.org/drawingml/2006/picture");
        graphicData.getAny().add(pic);

        Graphic graphic = new Graphic();
        graphic.setGraphicData(graphicData);
        return graphic;
    }
}