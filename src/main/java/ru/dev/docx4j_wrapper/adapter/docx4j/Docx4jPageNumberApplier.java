package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.math.BigInteger;
import java.util.Objects;

import org.docx4j.jaxb.Context;
import org.docx4j.wml.CTPageNumber;
import org.docx4j.wml.NumberFormat;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.SectPr;

import ru.dev.docx4j_wrapper.settings.PageNumberSettings;

/**
 * Применение нумерации страниц к секции.
 *
 * <p>Преобразует модель {@link PageNumberSettings} в элемент
 * {@code w:pgNumType} внутри {@code w:sectPr}. Формат нумерации
 * преобразуется через {@code NumberFormat.fromValue(...)}, начальный
 * номер — в {@code BigInteger}.</p>
 */
public class Docx4jPageNumberApplier {

    public Docx4jPageNumberApplier() {
    }

    /**
     * Применяет формат и начальный номер нумерации страниц к SectPr.
     *
     * <p>Если нумерация отключена ({@code enabled == false}), SectPr не
     * изменяется. Если SectPr уже содержит {@code w:pgNumType}, он
     * заменяется значениями модели целиком. Остальные свойства SectPr
     * не затрагиваются.</p>
     */
    public void applyPgNumType(PageNumberSettings settings, SectPr sectPr) {
        Objects.requireNonNull(settings, "PageNumberSettings must not be null");
        Objects.requireNonNull(sectPr, "SectPr must not be null");

        if (!settings.isEnabled()) {
            return;
        }

        ObjectFactory factory = Context.getWmlObjectFactory();

        CTPageNumber pgNumType = factory.createCTPageNumber();
        pgNumType.setFmt(NumberFormat.fromValue(settings.getFormat().getValue()));
        pgNumType.setStart(BigInteger.valueOf(settings.getStartFrom()));

        sectPr.setPgNumType(pgNumType);
    }
}
