package ru.dev.docx4j_wrapper.adapter.docx4j;

/**
 * Статические конвертеры единиц измерения (см, мм, дюймы, pt ↔ twips/dxa).
 *
 * <p>Единственная точка конвертаций: магические числа мимо конвертера
 * не писать.</p>
 */
public final class Docx4jUnitConverter {
    
    private Docx4jUnitConverter() { }

    public static long cmToDxa(double cm) {
        return Math.round(cm * 1440.0 / 2.54);
    }

    public static long mmToDxa(double mm) {
        return Math.round(mm * 1440.0 / 25.4);
    }

    public static long inchToDxa(double inch) {
        return Math.round(inch * 1440.0);
    }

    public static long ptToDxa(double pt) {
        return Math.round(pt * 20.0);
    }

    public static double dxaToCm(long dxa) {
        return dxa * 2.54 / 1440.0;
    }

    public static long ptToBorderSize(double pt) {
        return Math.round(pt * 8.0);
    }
}
