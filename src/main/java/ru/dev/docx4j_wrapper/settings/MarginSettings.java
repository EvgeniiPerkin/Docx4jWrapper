package ru.dev.docx4j_wrapper.settings;

/**
 * Поля страницы в сантиметрах (см).
 *
 * <p>Четыре стороны и флаг зеркальных полей.</p>
 */
public class MarginSettings {
    
    private final double top;
    private final double bottom;
    private final double left;
    private final double right;
    private final boolean mirrorMargins;
    
    public MarginSettings(double top, double bottom, double left, double right, boolean mirrorMargins) {
        this.top = top;
        this.bottom = bottom;
        this.left = left;
        this.right = right;
        this.mirrorMargins = mirrorMargins;
    }
    
    public double getTop() {
        return top;
    }
    public double getBottom() {
        return bottom;
    }
    public double getLeft() {
        return left;
    }
    public double getRight() {
        return right;
    }
    public boolean isMirrorMargins() {
        return mirrorMargins;
    }
    
}
