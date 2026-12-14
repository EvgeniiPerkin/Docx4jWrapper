package ru.dev.docx4j_wrapper.settings.enums;

/**
 * Тип обтекания текста плавающим изображением ({@code wp:anchor}).
 *
 * <p>Действует только при {@link ImagePlacement#FLOATING}.
 * Для {@link ImagePlacement#INLINE} значение {@code null}.</p>
 */
public enum WrapType {
    /** Квадратное обтекание: текст обтекает видимую область. */
    SQUARE,
    /** Плотное обтекание: текст повторяет форму изображения. */
    TIGHT,
    /** Текст сверху и снизу изображения, сбоку не обтекает. */
    TOP_AND_BOTTOM,
    /** Изображение за текстом ({@code behindDoc=1}). */
    BEHIND_TEXT,
    /** Изображение перед текстом ({@code behindDoc=0}). */
    IN_FRONT_OF_TEXT
}