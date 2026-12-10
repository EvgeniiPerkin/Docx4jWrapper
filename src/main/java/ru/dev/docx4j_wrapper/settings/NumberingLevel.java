package ru.dev.docx4j_wrapper.settings;

import java.math.BigInteger;

import ru.dev.docx4j_wrapper.settings.enums.LevelJustification;
import ru.dev.docx4j_wrapper.settings.enums.NumberSuffix;
import ru.dev.docx4j_wrapper.settings.enums.NumberingFormat;

/**
 * Настройки одного уровня многоуровневого списка.
 *
 * <p>Описывает формат нумерации, шаблон текста, начальный номер и отступы
 * для одного уровня (ilvl) списка. Все поля необязательные: {@code null}
 * означает «не задано» — для соответствующего свойства уровня используется
 * значение по умолчанию OOXML.</p>
 *
 * <p>Отступы задаются в twips (1/20 пункта) как независимые величины:
 * {@code numberPosition} — положение номера от левого края,
 * {@code textIndent} — положение начала текста от левого края. Адаптер
 * вычисляет из них {@code w:ind/@w:left} и {@code w:ind/@w:hanging}.</p>
 */
public class NumberingLevel {

    private final NumberingFormat numFormat;
    private final String levelText;
    private final Integer start;
    private final BigInteger numberPosition;
    private final BigInteger textIndent;
    private final NumberSuffix suffix;
    private final LevelJustification justification;

    public NumberingLevel(
            NumberingFormat numFormat,
            String levelText,
            Integer start,
            BigInteger numberPosition,
            BigInteger textIndent,
            NumberSuffix suffix,
            LevelJustification justification) {
        this.numFormat = numFormat;
        this.levelText = levelText;
        this.start = start;
        this.numberPosition = numberPosition;
        this.textIndent = textIndent;
        this.suffix = suffix;
        this.justification = justification;
    }

    public NumberingFormat getNumFormat() {
        return numFormat;
    }

    public String getLevelText() {
        return levelText;
    }

    public Integer getStart() {
        return start;
    }

    public BigInteger getNumberPosition() {
        return numberPosition;
    }

    public BigInteger getTextIndent() {
        return textIndent;
    }

    public NumberSuffix getSuffix() {
        return suffix;
    }

    public LevelJustification getJustification() {
        return justification;
    }
}
