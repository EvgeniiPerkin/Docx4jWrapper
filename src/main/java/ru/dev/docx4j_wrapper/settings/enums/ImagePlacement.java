package ru.dev.docx4j_wrapper.settings.enums;

/**
 * Способ размещения изображения в документе.
 *
 * <ul>
 *   <li>{@link #INLINE} — изображение встраивается в поток текста как «символ»
 *       (элемент {@code wp:inline}); текст не обтекает его.</li>
 *   <li>{@link #FLOATING} — изображение создаётся через {@code wp:anchor} и
 *       позиционируется координатами относительно страницы; текст обтекает
 *       его согласно {@link WrapType}.</li>
 * </ul>
 */
public enum ImagePlacement {
    /** Встраивание в поток текста ({@code wp:inline}). */
    INLINE,
    /** Плавающее размещение ({@code wp:anchor}). */
    FLOATING
}