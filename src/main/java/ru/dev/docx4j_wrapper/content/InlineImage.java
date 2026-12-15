package ru.dev.docx4j_wrapper.content;

import java.util.Objects;

/**
 * Изображение внутри текстового потока абзаца.
 *
 * <p>Неизменяемая модель элемента содержимого абзаца (run): изображение
 * вставляется в последовательность текста как символ, между текстовыми
 * фрагментами. В отличие от {@link ImageContent} (самостоятельный блок
 * документа), эта модель всегда имеет inline-поведение ({@code wp:inline}):
 * не содержит placement, координат и типа обтекания — они для абзаца
 * неприменимы. Не зависит от docx4j, файловой системы и билдеров.</p>
 *
 * <p>Поля:</p>
 * <ul>
 *   <li>{@code data} — бинарные данные изображения (JPG, PNG),
 *       обязательны и не могут быть пустыми; копия массива создаётся
 *       при конструкторе, геттер возвращает копию — модель защищена
 *       от внешней модификации;</li>
 *   <li>{@code name} — имя изображения (например, {@code "icon.png"});
 *       {@code null} = «не задано»;</li>
 *   <li>{@code altText} — альтернативное описание для доступности;
 *       {@code null} = «не задано»;</li>
 *   <li>{@code widthEmu} — ширина в EMU (914400 EMU = 1 дюйм),
 *       обязательна, должна быть положительной;</li>
 *   <li>{@code heightEmu} — высота в EMU (914400 EMU = 1 дюйм),
 *       обязательна, должна быть положительной.</li>
 * </ul>
 */
public final class InlineImage implements ParagraphContentElement {

    private final byte[] data;
    private final String name;
    private final String altText;
    private final long widthEmu;
    private final long heightEmu;

    /**
     * Создаёт модель inline-изображения.
     *
     * @param data      бинарные данные изображения; обязательны, не пустые;
     *                  копируются (модификация исходного массива не влияет
     *                  на модель)
     * @param name      имя изображения; {@code null} = «не задано»
     * @param altText   альтернативное описание; {@code null} = «не задано»
     * @param widthEmu  ширина в EMU; должна быть положительной
     * @param heightEmu высота в EMU; должна быть положительной
     * @throws NullPointerException     если {@code data} — {@code null}
     * @throws IllegalArgumentException если {@code data} пуст или размеры
     *         неотрицательны
     */
    public InlineImage(
            byte[] data,
            String name,
            String altText,
            long widthEmu,
            long heightEmu) {

        Objects.requireNonNull(data, "Data must not be null");

        if (data.length == 0) {
            throw new IllegalArgumentException("Data must not be empty");
        }

        if (widthEmu <= 0) {
            throw new IllegalArgumentException(
                    "WidthEmu must be greater than zero");
        }

        if (heightEmu <= 0) {
            throw new IllegalArgumentException(
                    "HeightEmu must be greater than zero");
        }

        // Defensive copy: защита от модификации массива после создания модели.
        this.data = data.clone();
        this.name = name;
        this.altText = altText;
        this.widthEmu = widthEmu;
        this.heightEmu = heightEmu;
    }

    /**
     * Возвращает копию бинарных данных изображения.
     *
     * <p>Копия возвращается, чтобы вызывающий код не мог изменить
     * содержимое модели.</p>
     *
     * @return копия массива данных
     */
    public byte[] getData() {
        return data.clone();
    }

    /**
     * Возвращает имя изображения.
     *
     * @return имя; {@code null}, если не задано
     */
    public String getName() {
        return name;
    }

    /**
     * Возвращает альтернативное описание изображения.
     *
     * @return описание; {@code null}, если не задано
     */
    public String getAltText() {
        return altText;
    }

    /**
     * Возвращает ширину изображения в EMU (914400 EMU = 1 дюйм).
     *
     * @return ширина, всегда положительная
     */
    public long getWidthEmu() {
        return widthEmu;
    }

    /**
     * Возвращает высоту изображения в EMU (914400 EMU = 1 дюйм).
     *
     * @return высота, всегда положительная
     */
    public long getHeightEmu() {
        return heightEmu;
    }
}