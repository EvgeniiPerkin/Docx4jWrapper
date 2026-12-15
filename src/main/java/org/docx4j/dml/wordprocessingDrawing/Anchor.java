// ВАЖНО: копия класса org.docx4j.dml.wordprocessingDrawing.Anchor из
// docx4j-core 17.3.5, помещённая в src/main/java, чтобы перекрыть класс из jar.
// Эмпирически (сверка с файлами, сохранёнными MS Word): Word сериализует
// wrap-* элемент сразу после effectExtent и ДО docPr, а не после graphic
// как предписывает схема ECMA-376 (CT_Anchor). Файлы с wrap-* после graphic
// Word не открывает. Порядок полей приведён к фактическому выводу Word.

package org.docx4j.dml.wordprocessingDrawing;

import jakarta.xml.bind.Unmarshaller;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlSchemaType;
import jakarta.xml.bind.annotation.XmlTransient;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.adapters.HexBinaryAdapter;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import org.docx4j.com.microsoft.schemas.office.word.x2010.wordprocessingDrawing.CTSizeRelH;
import org.docx4j.com.microsoft.schemas.office.word.x2010.wordprocessingDrawing.CTSizeRelV;
import org.docx4j.copy.Copyable;
import org.docx4j.dml.CTNonVisualDrawingProps;
import org.docx4j.dml.CTNonVisualGraphicFrameProperties;
import org.docx4j.dml.CTPoint2D;
import org.docx4j.dml.CTPositiveSize2D;
import org.docx4j.dml.Graphic;
import org.jvnet.jaxb.lang.Child;


/**
 * &lt;p&gt;Java class for CT_Anchor complex type&lt;/p&gt;.
 * 
 * &lt;p&gt;The following schema fragment specifies the expected content contained within this class.&lt;/p&gt;
 * 
 * &lt;pre&gt;{&#064;code
 * &lt;complexType name="CT_Anchor"&gt;
 *   &lt;complexContent&gt;
 *     &lt;restriction base="{http://www.w3.org/2001/XMLSchema}anyType"&gt;
 *       &lt;sequence&gt;
 *         &lt;element name="simplePos" type="{http://schemas.openxmlformats.org/drawingml/2006/main}CT_Point2D"/&gt;
 *         &lt;element name="positionH" type="{http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing}CT_PosH"/&gt;
 *         &lt;element name="positionV" type="{http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing}CT_PosV"/&gt;
 *         &lt;element name="extent" type="{http://schemas.openxmlformats.org/drawingml/2006/main}CT_PositiveSize2D"/&gt;
 *         &lt;element name="effectExtent" type="{http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing}CT_EffectExtent" minOccurs="0"/&gt;
 *         &lt;group ref="{http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing}EG_WrapType"/&gt;
 *         &lt;element name="docPr" type="{http://schemas.openxmlformats.org/drawingml/2006/main}CT_NonVisualDrawingProps"/&gt;
 *         &lt;element name="cNvGraphicFramePr" type="{http://schemas.openxmlformats.org/drawingml/2006/main}CT_NonVisualGraphicFrameProperties" minOccurs="0"/&gt;
 *         &lt;element ref="{http://schemas.openxmlformats.org/drawingml/2006/main}graphic"/&gt;
 *         &lt;element ref="{http://schemas.microsoft.com/office/word/2010/wordprocessingDrawing}sizeRelH" minOccurs="0"/&gt;
 *         &lt;element ref="{http://schemas.microsoft.com/office/word/2010/wordprocessingDrawing}sizeRelV" minOccurs="0"/&gt;
 *       &lt;/sequence&gt;
 *       &lt;attribute name="distT" type="{http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing}ST_WrapDistance" /&gt;
 *       &lt;attribute name="distB" type="{http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing}ST_WrapDistance" /&gt;
 *       &lt;attribute name="distL" type="{http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing}ST_WrapDistance" /&gt;
 *       &lt;attribute name="distR" type="{http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing}ST_WrapDistance" /&gt;
 *       &lt;attribute name="simplePos" type="{http://www.w3.org/2001/XMLSchema}boolean" /&gt;
 *       &lt;attribute name="relativeHeight" use="required" type="{http://www.w3.org/2001/XMLSchema}unsignedInt" /&gt;
 *       &lt;attribute name="behindDoc" use="required" type="{http://www.w3.org/2001/XMLSchema}boolean" /&gt;
 *       &lt;attribute name="locked" use="required" type="{http://www.w3.org/2001/XMLSchema}boolean" /&gt;
 *       &lt;attribute name="layoutInCell" use="required" type="{http://www.w3.org/2001/XMLSchema}boolean" /&gt;
 *       &lt;attribute name="hidden" type="{http://www.w3.org/2001/XMLSchema}boolean" /&gt;
 *       &lt;attribute name="allowOverlap" use="required" type="{http://www.w3.org/2001/XMLSchema}boolean" /&gt;
 *       &lt;attribute ref="{http://schemas.microsoft.com/office/word/2010/wordprocessingDrawing}anchorId"/&gt;
 *       &lt;attribute ref="{http://schemas.microsoft.com/office/word/2010/wordprocessingDrawing}editId"/&gt;
 *     &lt;/restriction&gt;
 *   &lt;/complexContent&gt;
 * &lt;/complexType&gt;
 * }&lt;/pre&gt;
 * 
 * 
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "CT_Anchor", propOrder = {
    "simplePos",
    "positionH",
    "positionV",
    "extent",
    "effectExtent",
    "wrapNone",
    "wrapSquare",
    "wrapTight",
    "wrapThrough",
    "wrapTopAndBottom",
    "docPr",
    "cNvGraphicFramePr",
    "graphic",
    "sizeRelH",
    "sizeRelV"
})
public class Anchor implements Copyable, Child
{

    /**
     * Simple Positioning Coordinates
     * 
     */
    @XmlElement(required = true)
    protected CTPoint2D simplePos;
    /**
     * Horizontal Positioning
     * 
     */
    @XmlElement(required = true)
    protected CTPosH positionH;
    /**
     * Vertical Positioning
     * 
     */
    @XmlElement(required = true)
    protected CTPosV positionV;
    /**
     * Inline Drawing Object Extents
     * 
     */
    @XmlElement(required = true)
    protected CTPositiveSize2D extent;
    protected CTEffectExtent effectExtent;
    /**
     * No Text Wrapping
     * 
     */
    protected CTWrapNone wrapNone;
    /**
     * Square Wrapping
     * 
     */
    protected CTWrapSquare wrapSquare;
    /**
     * Tight Wrapping
     * 
     */
    protected CTWrapTight wrapTight;
    /**
     * Through Wrapping
     * 
     */
    protected CTWrapThrough wrapThrough;
    /**
     * Top and Bottom Wrapping
     * 
     */
    protected CTWrapTopBottom wrapTopAndBottom;
    /**
     * Drawing Object Non-Visual Properties
     * 
     */
    @XmlElement(required = true)
    protected CTNonVisualDrawingProps docPr;
    protected CTNonVisualGraphicFrameProperties cNvGraphicFramePr;
    /**
     * Graphic Object
     * 
     */
    @XmlElement(namespace = "http://schemas.openxmlformats.org/drawingml/2006/main", required = true)
    protected Graphic graphic;
    @XmlElement(namespace = "http://schemas.microsoft.com/office/word/2010/wordprocessingDrawing")
    protected CTSizeRelH sizeRelH;
    @XmlElement(namespace = "http://schemas.microsoft.com/office/word/2010/wordprocessingDrawing")
    protected CTSizeRelV sizeRelV;
    /**
     * Distance From Text on Top Edge
     * 
     */
    @XmlAttribute(name = "distT")
    protected Long distT;
    /**
     * Distance From Text on Bottom Edge
     * 
     */
    @XmlAttribute(name = "distB")
    protected Long distB;
    /**
     * Distance From Text on Left Edge
     * 
     */
    @XmlAttribute(name = "distL")
    protected Long distL;
    /**
     * Distance From Text on Right Edge
     * 
     */
    @XmlAttribute(name = "distR")
    protected Long distR;
    /**
     * Page Positioning
     * 
     */
    @XmlAttribute(name = "simplePos")
    protected Boolean simplePosAttr;
    /**
     * Relative Z-Ordering Position
     * 
     */
    @XmlAttribute(name = "relativeHeight", required = true)
    @XmlSchemaType(name = "unsignedInt")
    protected long relativeHeight;
    /**
     * Display Behind Document Text
     * 
     */
    @XmlAttribute(name = "behindDoc", required = true)
    protected boolean behindDoc;
    /**
     * Lock Anchor
     * 
     */
    @XmlAttribute(name = "locked", required = true)
    protected boolean locked;
    /**
     * Layout In Table Cell
     * 
     */
    @XmlAttribute(name = "layoutInCell", required = true)
    protected boolean layoutInCell;
    /**
     * Hidden
     * 
     */
    @XmlAttribute(name = "hidden")
    protected Boolean hidden;
    /**
     * Allow Objects to Overlap
     * 
     */
    @XmlAttribute(name = "allowOverlap", required = true)
    protected boolean allowOverlap;
    @XmlAttribute(name = "anchorId", namespace = "http://schemas.microsoft.com/office/word/2010/wordprocessingDrawing")
    @XmlJavaTypeAdapter(HexBinaryAdapter.class)
    protected byte[] anchorId;
    @XmlAttribute(name = "editId", namespace = "http://schemas.microsoft.com/office/word/2010/wordprocessingDrawing")
    @XmlJavaTypeAdapter(HexBinaryAdapter.class)
    protected byte[] editId;
    @XmlTransient
    private Object parent;

    /**
     * Simple Positioning Coordinates
     * 
     * @return
     *     possible object is
     *     {@link CTPoint2D }
     *     
     */
    public CTPoint2D getSimplePos() {
        return simplePos;
    }

    /**
     * Sets the value of the simplePos property.
     * 
     * @param value
     *     allowed object is
     *     {@link CTPoint2D }
     *     
     * @see #getSimplePos()
     */
    public void setSimplePos(CTPoint2D value) {
        this.simplePos = value;
    }

    /**
     * Horizontal Positioning
     * 
     * @return
     *     possible object is
     *     {@link CTPosH }
     *     
     */
    public CTPosH getPositionH() {
        return positionH;
    }

    /**
     * Sets the value of the positionH property.
     * 
     * @param value
     *     allowed object is
     *     {@link CTPosH }
     *     
     * @see #getPositionH()
     */
    public void setPositionH(CTPosH value) {
        this.positionH = value;
    }

    /**
     * Vertical Positioning
     * 
     * @return
     *     possible object is
     *     {@link CTPosV }
     *     
     */
    public CTPosV getPositionV() {
        return positionV;
    }

    /**
     * Sets the value of the positionV property.
     * 
     * @param value
     *     allowed object is
     *     {@link CTPosV }
     *     
     * @see #getPositionV()
     */
    public void setPositionV(CTPosV value) {
        this.positionV = value;
    }

    /**
     * Inline Drawing Object Extents
     * 
     * @return
     *     possible object is
     *     {@link CTPositiveSize2D }
     *     
     */
    public CTPositiveSize2D getExtent() {
        return extent;
    }

    /**
     * Sets the value of the extent property.
     * 
     * @param value
     *     allowed object is
     *     {@link CTPositiveSize2D }
     *     
     * @see #getExtent()
     */
    public void setExtent(CTPositiveSize2D value) {
        this.extent = value;
    }

    /**
     * Gets the value of the effectExtent property.
     * 
     * @return
     *     possible object is
     *     {@link CTEffectExtent }
     *     
     */
    public CTEffectExtent getEffectExtent() {
        return effectExtent;
    }

    /**
     * Sets the value of the effectExtent property.
     * 
     * @param value
     *     allowed object is
     *     {@link CTEffectExtent }
     *     
     */
    public void setEffectExtent(CTEffectExtent value) {
        this.effectExtent = value;
    }

    /**
     * No Text Wrapping
     * 
     * @return
     *     possible object is
     *     {@link CTWrapNone }
     *     
     */
    public CTWrapNone getWrapNone() {
        return wrapNone;
    }

    /**
     * Sets the value of the wrapNone property.
     * 
     * @param value
     *     allowed object is
     *     {@link CTWrapNone }
     *     
     * @see #getWrapNone()
     */
    public void setWrapNone(CTWrapNone value) {
        this.wrapNone = value;
    }

    /**
     * Square Wrapping
     * 
     * @return
     *     possible object is
     *     {@link CTWrapSquare }
     *     
     */
    public CTWrapSquare getWrapSquare() {
        return wrapSquare;
    }

    /**
     * Sets the value of the wrapSquare property.
     * 
     * @param value
     *     allowed object is
     *     {@link CTWrapSquare }
     *     
     * @see #getWrapSquare()
     */
    public void setWrapSquare(CTWrapSquare value) {
        this.wrapSquare = value;
    }

    /**
     * Tight Wrapping
     * 
     * @return
     *     possible object is
     *     {@link CTWrapTight }
     *     
     */
    public CTWrapTight getWrapTight() {
        return wrapTight;
    }

    /**
     * Sets the value of the wrapTight property.
     * 
     * @param value
     *     allowed object is
     *     {@link CTWrapTight }
     *     
     * @see #getWrapTight()
     */
    public void setWrapTight(CTWrapTight value) {
        this.wrapTight = value;
    }

    /**
     * Through Wrapping
     * 
     * @return
     *     possible object is
     *     {@link CTWrapThrough }
     *     
     */
    public CTWrapThrough getWrapThrough() {
        return wrapThrough;
    }

    /**
     * Sets the value of the wrapThrough property.
     * 
     * @param value
     *     allowed object is
     *     {@link CTWrapThrough }
     *     
     * @see #getWrapThrough()
     */
    public void setWrapThrough(CTWrapThrough value) {
        this.wrapThrough = value;
    }

    /**
     * Top and Bottom Wrapping
     * 
     * @return
     *     possible object is
     *     {@link CTWrapTopBottom }
     *     
     */
    public CTWrapTopBottom getWrapTopAndBottom() {
        return wrapTopAndBottom;
    }

    /**
     * Sets the value of the wrapTopAndBottom property.
     * 
     * @param value
     *     allowed object is
     *     {@link CTWrapTopBottom }
     *     
     * @see #getWrapTopAndBottom()
     */
    public void setWrapTopAndBottom(CTWrapTopBottom value) {
        this.wrapTopAndBottom = value;
    }

    /**
     * Drawing Object Non-Visual Properties
     * 
     * @return
     *     possible object is
     *     {@link CTNonVisualDrawingProps }
     *     
     */
    public CTNonVisualDrawingProps getDocPr() {
        return docPr;
    }

    /**
     * Sets the value of the docPr property.
     * 
     * @param value
     *     allowed object is
     *     {@link CTNonVisualDrawingProps }
     *     
     * @see #getDocPr()
     */
    public void setDocPr(CTNonVisualDrawingProps value) {
        this.docPr = value;
    }

    /**
     * Gets the value of the cNvGraphicFramePr property.
     * 
     * @return
     *     possible object is
     *     {@link CTNonVisualGraphicFrameProperties }
     *     
     */
    public CTNonVisualGraphicFrameProperties getCNvGraphicFramePr() {
        return cNvGraphicFramePr;
    }

    /**
     * Sets the value of the cNvGraphicFramePr property.
     * 
     * @param value
     *     allowed object is
     *     {@link CTNonVisualGraphicFrameProperties }
     *     
     */
    public void setCNvGraphicFramePr(CTNonVisualGraphicFrameProperties value) {
        this.cNvGraphicFramePr = value;
    }

    /**
     * Graphic Object
     * 
     * @return
     *     possible object is
     *     {@link Graphic }
     *     
     */
    public Graphic getGraphic() {
        return graphic;
    }

    /**
     * Sets the value of the graphic property.
     * 
     * @param value
     *     allowed object is
     *     {@link Graphic }
     *     
     * @see #getGraphic()
     */
    public void setGraphic(Graphic value) {
        this.graphic = value;
    }

    /**
     * Gets the value of the sizeRelH property.
     * 
     * @return
     *     possible object is
     *     {@link CTSizeRelH }
     *     
     */
    public CTSizeRelH getSizeRelH() {
        return sizeRelH;
    }

    /**
     * Sets the value of the sizeRelH property.
     * 
     * @param value
     *     allowed object is
     *     {@link CTSizeRelH }
     *     
     */
    public void setSizeRelH(CTSizeRelH value) {
        this.sizeRelH = value;
    }

    /**
     * Gets the value of the sizeRelV property.
     * 
     * @return
     *     possible object is
     *     {@link CTSizeRelV }
     *     
     */
    public CTSizeRelV getSizeRelV() {
        return sizeRelV;
    }

    /**
     * Sets the value of the sizeRelV property.
     * 
     * @param value
     *     allowed object is
     *     {@link CTSizeRelV }
     *     
     */
    public void setSizeRelV(CTSizeRelV value) {
        this.sizeRelV = value;
    }

    /**
     * Distance From Text on Top Edge
     * 
     * @return
     *     possible object is
     *     {@link Long }
     *     
     */
    public Long getDistT() {
        return distT;
    }

    /**
     * Sets the value of the distT property.
     * 
     * @param value
     *     allowed object is
     *     {@link Long }
     *     
     * @see #getDistT()
     */
    public void setDistT(Long value) {
        this.distT = value;
    }

    /**
     * Distance From Text on Bottom Edge
     * 
     * @return
     *     possible object is
     *     {@link Long }
     *     
     */
    public Long getDistB() {
        return distB;
    }

    /**
     * Sets the value of the distB property.
     * 
     * @param value
     *     allowed object is
     *     {@link Long }
     *     
     * @see #getDistB()
     */
    public void setDistB(Long value) {
        this.distB = value;
    }

    /**
     * Distance From Text on Left Edge
     * 
     * @return
     *     possible object is
     *     {@link Long }
     *     
     */
    public Long getDistL() {
        return distL;
    }

    /**
     * Sets the value of the distL property.
     * 
     * @param value
     *     allowed object is
     *     {@link Long }
     *     
     * @see #getDistL()
     */
    public void setDistL(Long value) {
        this.distL = value;
    }

    /**
     * Distance From Text on Right Edge
     * 
     * @return
     *     possible object is
     *     {@link Long }
     *     
     */
    public Long getDistR() {
        return distR;
    }

    /**
     * Sets the value of the distR property.
     * 
     * @param value
     *     allowed object is
     *     {@link Long }
     *     
     * @see #getDistR()
     */
    public void setDistR(Long value) {
        this.distR = value;
    }

    /**
     * Page Positioning
     * 
     * @return
     *     possible object is
     *     {@link Boolean }
     *     
     */
    public Boolean isSimplePosAttr() {
        return simplePosAttr;
    }

    /**
     * Sets the value of the simplePosAttr property.
     * 
     * @param value
     *     allowed object is
     *     {@link Boolean }
     *     
     * @see #isSimplePosAttr()
     */
    public void setSimplePosAttr(Boolean value) {
        this.simplePosAttr = value;
    }

    /**
     * Relative Z-Ordering Position
     * 
     */
    public long getRelativeHeight() {
        return relativeHeight;
    }

    /**
     * Sets the value of the relativeHeight property.
     * 
     */
    public void setRelativeHeight(long value) {
        this.relativeHeight = value;
    }

    /**
     * Display Behind Document Text
     * 
     */
    public boolean isBehindDoc() {
        return behindDoc;
    }

    /**
     * Sets the value of the behindDoc property.
     * 
     */
    public void setBehindDoc(boolean value) {
        this.behindDoc = value;
    }

    /**
     * Lock Anchor
     * 
     */
    public boolean isLocked() {
        return locked;
    }

    /**
     * Sets the value of the locked property.
     * 
     */
    public void setLocked(boolean value) {
        this.locked = value;
    }

    /**
     * Layout In Table Cell
     * 
     */
    public boolean isLayoutInCell() {
        return layoutInCell;
    }

    /**
     * Sets the value of the layoutInCell property.
     * 
     */
    public void setLayoutInCell(boolean value) {
        this.layoutInCell = value;
    }

    /**
     * Hidden
     * 
     * @return
     *     possible object is
     *     {@link Boolean }
     *     
     */
    public Boolean isHidden() {
        return hidden;
    }

    /**
     * Sets the value of the hidden property.
     * 
     * @param value
     *     allowed object is
     *     {@link Boolean }
     *     
     * @see #isHidden()
     */
    public void setHidden(Boolean value) {
        this.hidden = value;
    }

    /**
     * Allow Objects to Overlap
     * 
     */
    public boolean isAllowOverlap() {
        return allowOverlap;
    }

    /**
     * Sets the value of the allowOverlap property.
     * 
     */
    public void setAllowOverlap(boolean value) {
        this.allowOverlap = value;
    }

    /**
     * Gets the value of the anchorId property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public byte[] getAnchorId() {
        return anchorId;
    }

    /**
     * Sets the value of the anchorId property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setAnchorId(byte[] value) {
        this.anchorId = value;
    }

    /**
     * Gets the value of the editId property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public byte[] getEditId() {
        return editId;
    }

    /**
     * Sets the value of the editId property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setEditId(byte[] value) {
        this.editId = value;
    }

    /**
     * Gets the parent object in the object tree representing the unmarshalled xml document.
     * 
     * @return
     *     The parent object.
     */
    public Object getParent() {
        return this.parent;
    }

    public void setParent(Object parent) {
        this.parent = parent;
    }

    /**
     * This method is invoked by the JAXB implementation on each instance when unmarshalling completes.
     * 
     * @param parent
     *     The parent object in the object tree.
     * @param unmarshaller
     *     The unmarshaller that generated the instance.
     */
    public void afterUnmarshal(Unmarshaller unmarshaller, Object parent) {
        setParent(parent);
    }

    @Override
    public Object copyTo(Object target) {
        if (target == null) {
            target = new Anchor();
        }
        Anchor typedTarget = ((Anchor) target);
        if (this.simplePos!= null) {
            CTPoint2D objToCopy = this.simplePos;
            CTPoint2D copiedObj;
            copiedObj = ((CTPoint2D) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.simplePos = copiedObj;
        }
        if (this.positionH!= null) {
            CTPosH objToCopy = this.positionH;
            CTPosH copiedObj;
            copiedObj = ((CTPosH) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.positionH = copiedObj;
        }
        if (this.positionV!= null) {
            CTPosV objToCopy = this.positionV;
            CTPosV copiedObj;
            copiedObj = ((CTPosV) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.positionV = copiedObj;
        }
        if (this.extent!= null) {
            CTPositiveSize2D objToCopy = this.extent;
            CTPositiveSize2D copiedObj;
            copiedObj = ((CTPositiveSize2D) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.extent = copiedObj;
        }
        if (this.effectExtent!= null) {
            CTEffectExtent objToCopy = this.effectExtent;
            CTEffectExtent copiedObj;
            copiedObj = ((CTEffectExtent) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.effectExtent = copiedObj;
        }
        if (this.wrapNone!= null) {
            CTWrapNone objToCopy = this.wrapNone;
            CTWrapNone copiedObj;
            copiedObj = ((CTWrapNone) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.wrapNone = copiedObj;
        }
        if (this.wrapSquare!= null) {
            CTWrapSquare objToCopy = this.wrapSquare;
            CTWrapSquare copiedObj;
            copiedObj = ((CTWrapSquare) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.wrapSquare = copiedObj;
        }
        if (this.wrapTight!= null) {
            CTWrapTight objToCopy = this.wrapTight;
            CTWrapTight copiedObj;
            copiedObj = ((CTWrapTight) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.wrapTight = copiedObj;
        }
        if (this.wrapThrough!= null) {
            CTWrapThrough objToCopy = this.wrapThrough;
            CTWrapThrough copiedObj;
            copiedObj = ((CTWrapThrough) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.wrapThrough = copiedObj;
        }
        if (this.wrapTopAndBottom!= null) {
            CTWrapTopBottom objToCopy = this.wrapTopAndBottom;
            CTWrapTopBottom copiedObj;
            copiedObj = ((CTWrapTopBottom) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.wrapTopAndBottom = copiedObj;
        }
        if (this.docPr!= null) {
            CTNonVisualDrawingProps objToCopy = this.docPr;
            CTNonVisualDrawingProps copiedObj;
            copiedObj = ((CTNonVisualDrawingProps) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.docPr = copiedObj;
        }
        if (this.cNvGraphicFramePr!= null) {
            CTNonVisualGraphicFrameProperties objToCopy = this.cNvGraphicFramePr;
            CTNonVisualGraphicFrameProperties copiedObj;
            copiedObj = ((CTNonVisualGraphicFrameProperties) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.cNvGraphicFramePr = copiedObj;
        }
        if (this.graphic!= null) {
            Graphic objToCopy = this.graphic;
            Graphic copiedObj;
            copiedObj = ((Graphic) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.graphic = copiedObj;
        }
        if (this.sizeRelH!= null) {
            CTSizeRelH objToCopy = this.sizeRelH;
            CTSizeRelH copiedObj;
            copiedObj = ((CTSizeRelH) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.sizeRelH = copiedObj;
        }
        if (this.sizeRelV!= null) {
            CTSizeRelV objToCopy = this.sizeRelV;
            CTSizeRelV copiedObj;
            copiedObj = ((CTSizeRelV) objToCopy.copy());
            copiedObj.setParent(typedTarget);
            typedTarget.sizeRelV = copiedObj;
        }
        if (this.distT!= null) {
            Long objToCopy = this.distT;
            Long copiedObj;
            copiedObj = objToCopy;
            typedTarget.distT = copiedObj;
        }
        if (this.distB!= null) {
            Long objToCopy = this.distB;
            Long copiedObj;
            copiedObj = objToCopy;
            typedTarget.distB = copiedObj;
        }
        if (this.distL!= null) {
            Long objToCopy = this.distL;
            Long copiedObj;
            copiedObj = objToCopy;
            typedTarget.distL = copiedObj;
        }
        if (this.distR!= null) {
            Long objToCopy = this.distR;
            Long copiedObj;
            copiedObj = objToCopy;
            typedTarget.distR = copiedObj;
        }
        if (this.simplePosAttr!= null) {
            Boolean objToCopy = this.simplePosAttr;
            Boolean copiedObj;
            copiedObj = objToCopy;
            typedTarget.simplePosAttr = copiedObj;
        }
        typedTarget.relativeHeight = this.relativeHeight;
        typedTarget.behindDoc = this.behindDoc;
        typedTarget.locked = this.locked;
        typedTarget.layoutInCell = this.layoutInCell;
        if (this.hidden!= null) {
            Boolean objToCopy = this.hidden;
            Boolean copiedObj;
            copiedObj = objToCopy;
            typedTarget.hidden = copiedObj;
        }
        typedTarget.allowOverlap = this.allowOverlap;
        if (this.anchorId!= null) {
            typedTarget.anchorId = this.anchorId.clone();
        }
        if (this.editId!= null) {
            typedTarget.editId = this.editId.clone();
        }
        return typedTarget;
    }

    @Override
    public Object copy() {
        Anchor copy = new Anchor();
        return copyTo(copy);
    }

}
