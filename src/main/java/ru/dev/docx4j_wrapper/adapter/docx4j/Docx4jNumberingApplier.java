package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.math.BigInteger;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.docx4j.jaxb.Context;
import org.docx4j.openpackaging.contenttype.ContentTypeManager;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.openpackaging.parts.WordprocessingML.NumberingDefinitionsPart;
import org.docx4j.openpackaging.parts.relationships.RelationshipsPart;
import org.docx4j.wml.Jc;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.Lvl;
import org.docx4j.wml.NumberFormat;
import org.docx4j.wml.Numbering;
import org.docx4j.wml.NumFmt;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.CTTabStop;
import org.docx4j.wml.PPr;
import org.docx4j.wml.PPrBase;
import org.docx4j.wml.STTabJc;
import org.docx4j.wml.Tabs;

import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.settings.NumberingDefinition;
import ru.dev.docx4j_wrapper.settings.NumberingLevel;
import ru.dev.docx4j_wrapper.settings.enums.LevelJustification;

/**
 * Адаптер регистрации определений нумерации в {@code NumberingDefinitionsPart}.
 *
 * <p>Принимает {@link NumberingDefinition} и регистрирует его в документе:
 * создаёт {@code w:abstractNum} с уровнями {@code w:lvl}, затем {@code w:num},
 * ссылающийся на созданный {@code w:abstractNum}. Идентификаторы
 * {@code abstractNumId} и {@code numId} назначаются безопасно — с учётом
 * существующих значений в документе.</p>
 *
 * <p>Адаптер хранит соответствие {@code NumberingDefinition → numId}
 * (по ссылке на объект). Повторная регистрация того же объекта возвращает
 * ранее назначенный {@code numId}.</p>
 */
public final class Docx4jNumberingApplier {

    private static final String NUMBERING_PART_NAME = "/word/numbering.xml";

    private final WordprocessingMLPackage wordPackage;
    private final ObjectFactory factory;
    private final Map<NumberingDefinition, BigInteger> numIdMap =
            new IdentityHashMap<>();

    public Docx4jNumberingApplier(DocumentContext context) {
        Objects.requireNonNull(context, "DocumentContext must not be null");
        this.wordPackage = context.getWordPackage();
        this.factory = Context.getWmlObjectFactory();
    }

    /**
     * Регистрирует определение нумерации в документе.
     *
     * <p>Если определение уже зарегистрировано (тот же объект по ссылке),
     * возвращает ранее назначенный {@code numId} без создания новых
     * элементов.</p>
     *
     * @param definition определение нумерации; не {@code null}
     * @return назначенный {@code numId}
     * @throws NullPointerException если {@code definition} — {@code null}
     */
    public BigInteger register(NumberingDefinition definition) {
        Objects.requireNonNull(definition,
                "NumberingDefinition must not be null");

        BigInteger existing = numIdMap.get(definition);
        if (existing != null) {
            return existing;
        }

        NumberingDefinitionsPart part = getOrCreateNumberingPart();
        Numbering numbering = ensureNumbering(part);

        BigInteger nextAbstractNumId = nextId(
                numbering.getAbstractNum().stream()
                        .map(Numbering.AbstractNum::getAbstractNumId)
                        .filter(Objects::nonNull)
                        .max(BigInteger::compareTo)
                        .orElse(BigInteger.ZERO));

        BigInteger nextNumId = nextId(
                numbering.getNum().stream()
                        .map(Numbering.Num::getNumId)
                        .filter(Objects::nonNull)
                        .max(BigInteger::compareTo)
                        .orElse(BigInteger.ZERO));

        Numbering.AbstractNum abstractNum = factory.createNumberingAbstractNum();
        abstractNum.setAbstractNumId(nextAbstractNumId);

        List<NumberingLevel> levels = definition.getLevels();
        for (int i = 0; i < levels.size(); i++) {
            Lvl lvl = createLvl(i, levels.get(i));
            abstractNum.getLvl().add(lvl);
        }

        numbering.getAbstractNum().add(abstractNum);

        Numbering.Num num = factory.createNumberingNum();
        num.setNumId(nextNumId);

        Numbering.Num.AbstractNumId abstractNumId =
                factory.createNumberingNumAbstractNumId();
        abstractNumId.setVal(nextAbstractNumId);
        num.setAbstractNumId(abstractNumId);

        numbering.getNum().add(num);

        numIdMap.put(definition, nextNumId);
        return nextNumId;
    }

    /**
     * Возвращает {@code numId} для ранее зарегистрированного определения.
     *
     * @param definition определение нумерации; не {@code null}
     * @return назначенный {@code numId} или {@code null}, если определение
     *         не было зарегистрировано
     */
    public BigInteger getNumId(NumberingDefinition definition) {
        Objects.requireNonNull(definition,
                "NumberingDefinition must not be null");
        return numIdMap.get(definition);
    }

    // ------------------------------------------------------------------
    // Внутренние методы
    // ------------------------------------------------------------------

    private NumberingDefinitionsPart getOrCreateNumberingPart() {
        PartName partName;
        try {
            partName = new PartName(NUMBERING_PART_NAME);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Invalid numbering part name", e);
        }

        Part part = wordPackage.getParts().get(partName);
        if (part instanceof NumberingDefinitionsPart) {
            return (NumberingDefinitionsPart) part;
        }

        try {
            NumberingDefinitionsPart newPart = new NumberingDefinitionsPart();
            newPart.setJaxbElement(factory.createNumbering());

            MainDocumentPart mainDoc = wordPackage.getMainDocumentPart();
            RelationshipsPart relsPart =
                    RelationshipsPart.createRelationshipsPartForPart(mainDoc);
            ContentTypeManager ctm = wordPackage.getContentTypeManager();

            relsPart.addPart(
                    newPart,
                    RelationshipsPart.AddPartBehaviour
                            .OVERWRITE_IF_NAME_EXISTS,
                    ctm);

            return newPart;
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to create NumberingDefinitionsPart", e);
        }
    }

    private Numbering ensureNumbering(NumberingDefinitionsPart part) {
        Numbering numbering = part.getJaxbElement();
        if (numbering == null) {
            numbering = factory.createNumbering();
            part.setJaxbElement(numbering);
        }
        return numbering;
    }

    private static BigInteger nextId(BigInteger currentMax) {
        return currentMax.add(BigInteger.ONE);
    }

    private Lvl createLvl(int index, NumberingLevel level) {
        Lvl lvl = factory.createLvl();
        lvl.setIlvl(BigInteger.valueOf(index));

        // start
        Lvl.Start start = factory.createLvlStart();
        start.setVal(level.getStart() != null
                ? BigInteger.valueOf(level.getStart())
                : BigInteger.ONE);
        lvl.setStart(start);

        // numFmt
        if (level.getNumFormat() != null) {
            NumFmt numFmt = factory.createNumFmt();
            numFmt.setVal(NumberFormat.fromValue(
                    level.getNumFormat().getValue()));
            lvl.setNumFmt(numFmt);
        }

        // lvlText
        if (level.getLevelText() != null) {
            Lvl.LvlText lvlText = factory.createLvlLvlText();
            lvlText.setVal(level.getLevelText());
            lvl.setLvlText(lvlText);
        }

        // suff
        if (level.getSuffix() != null) {
            Lvl.Suff suff = factory.createLvlSuff();
            suff.setVal(level.getSuffix().getValue());
            lvl.setSuff(suff);
        }

        // lvlJc
        if (level.getJustification() != null) {
            Jc jc = factory.createJc();
            jc.setVal(mapJustification(level.getJustification()));
            lvl.setLvlJc(jc);
        }

        // pPr with indents and tab stop at text start position
        if (level.getTextIndent() != null
                || level.getNumberPosition() != null) {
            PPr pPr = factory.createPPr();

            // Табулятор на позиции начала текста: при suff=tab переход от
            // номера к тексту попадает точно на textIndent независимо от
            // ширины номера/маркера (структура OOXML Microsoft Word).
            if (level.getTextIndent() != null) {
                Tabs tabs = factory.createTabs();
                CTTabStop tab = factory.createCTTabStop();
                tab.setVal(STTabJc.LEFT);
                tab.setPos(level.getTextIndent());
                tabs.getTab().add(tab);
                pPr.setTabs(tabs);
            }

            PPrBase.Ind ind = factory.createPPrBaseInd();

            if (level.getTextIndent() != null) {
                ind.setLeft(level.getTextIndent());
            }
            if (level.getTextIndent() != null
                    && level.getNumberPosition() != null) {
                ind.setHanging(
                        level.getTextIndent()
                                .subtract(level.getNumberPosition()));
            }

            pPr.setInd(ind);
            lvl.setPPr(pPr);
        }

        return lvl;
    }

    private static JcEnumeration mapJustification(LevelJustification j) {
        switch (j) {
            case LEFT:
                return JcEnumeration.LEFT;
            case CENTER:
                return JcEnumeration.CENTER;
            case RIGHT:
                return JcEnumeration.RIGHT;
            default:
                throw new IllegalArgumentException(
                        "Unsupported justification: " + j);
        }
    }
}
