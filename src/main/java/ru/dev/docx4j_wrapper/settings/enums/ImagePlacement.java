package ru.dev.docx4j_wrapper.settings.enums;

/**
 * Способ размещения изображения в документе.
 *
 * <ul>
 *   <li>{@link #INLINE} — изображение встраивается в поток текста как «символ»
 *       (элемент {@code wp:inline}); текст не обтекает его.</li>
 * </ul>
 *
 * <p>Плавающее размещение ({@code wp:anchor}) будет добавлено
 * отдельным этапом.</p>
 */
public enum ImagePlacement {
    /** Встраивание в поток текста ({@code wp:inline}). */
    INLINE
}