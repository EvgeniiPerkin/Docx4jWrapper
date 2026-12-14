package ru.dev.docx4j_wrapper.content;

import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.enums.ImagePlacement;

/**
 * Изображение в документе.
 *
 * <p>Неизменяемая модель блока содержимого. Хранит бинарные данные
 * изображения и параметры размещения; не зависит от docx4j, файловой
 * системы и билдеров.</p>
 *
 * <p>Поля:</p>
 * <ul>
 *   <li>{@code data} — бинарные данные изображения (JPG, PNG),
 *       обязательны и не могут быть пустыми; копия массива создаётся
 *       при конструкторе, геттер возвращает копию — модель защищена
 *       от внешней модификации;</li>
 *   <li>{@code name} — имя изображения (например, {@code "logo.png"});
 *       {@code null} = «не задано»;</li>
 *   <li>{@code altText} — альтернативное описание для доступности;
 *       {@code null} = «не задано»;</li>
 *   <li>{@code widthEmu} — ширина в EMU (914400 EMU = 1 дюйм),
 *       обязательна, должна быть положительной;</li>
 *   <li>{@code heightEmu} — высота в EMU (914400 EMU = 1 дюйм),
 *       обязательна, должна быть положительной;</li>
 *   <li>{@code placement} — способ размещения; пока поддерживается
 *       только {@link ImagePlacement#INLINE}.</li>
 * </ul>
 */
public final class ImageContent implements ContentBlock {

    private final byte[] data;
    private final String name;
    private final String altText;
    private final long widthEmu;
    private final long heightEmu;
    private final ImagePlacement placement;

    /**
     * Создаёт модель изображения.
     *
     * @param data      бинарные данные изображения; обязательны, не пустые;
     *                  копируются (модификация исходного массива не влияет
     *                  на модель)
     * @param name      имя изображения; {@code null} = «не задано»
     * @param altText   альтернативное описание; {@code null} = «не задано»
     * @param widthEmu  ширина в EMU; должна быть положительной
     * @param heightEmu высота в EMU; должна быть положительной
     * @param placement способ размещения; обязателен
     * @throws NullPointerException     если {@code data} или {@code placement} — {@code null}
     * @throws IllegalArgumentException если {@code data} пуст или размеры неотрицательны
     */
    public ImageContent(
            byte[] data,
            String name,
            String altText,
            long widthEmu,
            long heightEmu,
            ImagePlacement placement) {

        Objects.requireNonNull(data, "Data must not be null");
        Objects.requireNonNull(placement, "Placement must not be null");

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
        this.placement = placement;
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

    /**
     * Возвращает способ размещения изображения.
     *
     * @return способ размещения; пока только {@link ImagePlacement#INLINE}
     */
    public ImagePlacement getPlacement() {
        return placement;
    }
}