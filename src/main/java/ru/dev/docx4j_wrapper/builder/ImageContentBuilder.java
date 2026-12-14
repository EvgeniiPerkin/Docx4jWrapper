package ru.dev.docx4j_wrapper.builder;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import ru.dev.docx4j_wrapper.content.ImageContent;
import ru.dev.docx4j_wrapper.settings.enums.ImagePlacement;
import ru.dev.docx4j_wrapper.settings.enums.WrapType;

/**
 * Флюентный билдер {@link ImageContent} — модели изображения
 * для вставки в документ.
 *
 * <p>Билдер не зависит от docx4j и файловой системы на этапе построения:
 * {@link #data(InputStream)} и {@link #data(Path)} сразу считывают
 * содержимое в {@code byte[]}, а {@code build()} создаёт неизменяемую
 * модель. Ответственность за вставку изображения в пакет docx4j несёт
 * адаптерный слой.</p>
 *
 * <p>Обе стороны изображения обязательны: автоматического вычисления
 * пропорций нет.</p>
 *
 * <p>Конвертация единиц — точные коэффициенты
 * (1 дюйм = 914400 EMU, 1 см = 360000 EMU, 1 мм = 36000 EMU)
 * с округлением до целого EMU по правилу «половина вверх»
 * ({@link RoundingMode#HALF_UP}).</p>
 *
 * <p>Пример:</p>
 * <pre>{@code
 * ImageContent image = ImageContentBuilder.create()
 *         .data(bytes)
 *         .name("logo.png")
 *         .altText("Логотип компании")
 *         .widthCm(5.0)
 *         .heightCm(4.0)
 *         .build();
 * }</pre>
 */
public final class ImageContentBuilder {

    /** 1 дюйм = 914400 EMU. */
    private static final long EMU_PER_INCH = 914400L;
    /** 1 см = 360000 EMU. */
    private static final long EMU_PER_CM = 360000L;
    /** 1 мм = 36000 EMU. */
    private static final long EMU_PER_MM = 36000L;

    private byte[] data;
    private String name;
    private String altText;
    private Long widthEmu;
    private Long heightEmu;
    private ImagePlacement placement = ImagePlacement.INLINE;
    private Long horizontalPositionEmu;
    private Long verticalPositionEmu;
    private WrapType wrapType;

    private ImageContentBuilder() {
    }

    /**
     * Создаёт билдер изображения.
     *
     * @return новый билдер
     */
    public static ImageContentBuilder create() {
        return new ImageContentBuilder();
    }

    /**
     * Задаёт бинарные данные изображения.
     *
     * <p>Массив копируется — последующая модификация переданного
     * массива не влияет на результат {@code build()}.</p>
     *
     * @param data бинарные данные; не {@code null}, не пустые
     * @throws IllegalArgumentException если {@code data} — {@code null} или пустой
     * @return этот билдер
     */
    public ImageContentBuilder data(byte[] data) {
        Objects.requireNonNull(data, "Data must not be null");
        if (data.length == 0) {
            throw new IllegalArgumentException("Data must not be empty");
        }
        this.data = data.clone();
        return this;
    }

    /**
     * Задаёт бинарные данные изображения, считав их из потока.
     *
     * <p>Поток читается целиком сразу. Закрытие переданного
     * {@link InputStream} на билдере не взять — ответственность
     * вызывающего кода.</p>
     *
     * @param inputStream поток чтения; не {@code null}
     * @throws IllegalArgumentException если поток {@code null} или прочитаны пустые данные
     * @throws IllegalStateException    если чтение потока завершилось ошибкой ввода-вывода
     * @return этот билдер
     */
    public ImageContentBuilder data(InputStream inputStream) {
        Objects.requireNonNull(inputStream, "InputStream must not be null");
        try {
            return data(inputStream.readAllBytes());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read image data", e);
        }
    }

    /**
     * Задаёт бинарные данные изображения, прочитав файл.
     *
     * <p>Файл читается целиком сразу; на модели и билдере
     * не остаётся ссылок на файловую систему.</p>
     *
     * @param path путь к файлу изображения; не {@code null}
     * @throws IllegalArgumentException если {@code path} — {@code null}
     *                                  или файл не существует/не читается
     * @return этот билдер
     */
    public ImageContentBuilder data(Path path) {
        Objects.requireNonNull(path, "Path must not be null");
        try {
            return data(Files.readAllBytes(path));
        } catch (IOException e) {
            throw new IllegalArgumentException(
                    "Failed to read image file: " + path, e);
        }
    }

    /**
     * Задаёт имя изображения (например, {@code "logo.png"}).
     *
     * @param name имя; {@code null} = «не задано»
     * @return этот билдер
     */
    public ImageContentBuilder name(String name) {
        this.name = name;
        return this;
    }

    /**
     * Задаёт альтернативное описание изображения для доступности.
     *
     * @param altText описание; {@code null} = «не задано»
     * @return этот билдер
     */
    public ImageContentBuilder altText(String altText) {
        this.altText = altText;
        return this;
    }

    /**
     * Задаёт ширину в EMU (914400 EMU = 1 дюйм).
     *
     * @param widthEmu ширина; должна быть положительной
     * @throws IllegalArgumentException если значение не положительное
     * @return этот билдер
     */
    public ImageContentBuilder widthEmu(long widthEmu) {
        requirePositive(widthEmu, "WidthEmu");
        this.widthEmu = widthEmu;
        return this;
    }

    /**
     * Задаёт высоту в EMU (914400 EMU = 1 дюйм).
     *
     * @param heightEmu высота; должна быть положительной
     * @throws IllegalArgumentException если значение не положительное
     * @return этот билдер
     */
    public ImageContentBuilder heightEmu(long heightEmu) {
        requirePositive(heightEmu, "HeightEmu");
        this.heightEmu = heightEmu;
        return this;
    }

    /**
     * Задаёт ширину в сантиметрах.
     *
     * <p>Конвертация: {@code widthEmu = round(cm * 360000)},
     * округление — «половина вверх».</p>
     *
     * @param widthCm ширина в см; должна быть положительной
     * @throws IllegalArgumentException если значение некорректно
     * @return этот билдер
     */
    public ImageContentBuilder widthCm(double widthCm) {
        this.widthEmu = toEmu(widthCm, EMU_PER_CM, "WidthCm");
        return this;
    }

    /**
     * Задаёт высоту в сантиметрах.
     *
     * @param heightCm высота в см; должна быть положительной
     * @throws IllegalArgumentException если значение некорректно
     * @return этот билдер
     */
    public ImageContentBuilder heightCm(double heightCm) {
        this.heightEmu = toEmu(heightCm, EMU_PER_CM, "HeightCm");
        return this;
    }

    /**
     * Задаёт ширину в миллиметрах.
     *
     * <p>Конвертация: {@code widthEmu = round(mm * 36000)},
     * округление — «половина вверх».</p>
     *
     * @param widthMm ширина в мм; должна быть положительной
     * @throws IllegalArgumentException если значение некорректно
     * @return этот билдер
     */
    public ImageContentBuilder widthMm(double widthMm) {
        this.widthEmu = toEmu(widthMm, EMU_PER_MM, "WidthMm");
        return this;
    }

    /**
     * Задаёт высоту в миллиметрах.
     *
     * @param heightMm высота в мм; должна быть положительной
     * @throws IllegalArgumentException если значение некорректно
     * @return этот билдер
     */
    public ImageContentBuilder heightMm(double heightMm) {
        this.heightEmu = toEmu(heightMm, EMU_PER_MM, "HeightMm");
        return this;
    }

    /**
     * Задаёт ширину в дюймах.
     *
     * <p>Конвертация: {@code widthEmu = round(inches * 914400)},
     * округление — «половина вверх».</p>
     *
     * @param inches ширина в дюймах; должна быть положительной
     * @throws IllegalArgumentException если значение некорректно
     * @return этот билдер
     */
    public ImageContentBuilder widthInches(double inches) {
        this.widthEmu = toEmu(inches, EMU_PER_INCH, "WidthInches");
        return this;
    }

    /**
     * Задаёт высоту в дюймах.
     *
     * @param inches высота в дюймах; должна быть положительной
     * @throws IllegalArgumentException если значение некорректно
     * @return этот билдер
     */
    public ImageContentBuilder heightInches(double inches) {
        this.heightEmu = toEmu(inches, EMU_PER_INCH, "HeightInches");
        return this;
    }

    /**
     * Задаёт способ размещения изображения.
     *
     * <p>По умолчанию — {@link ImagePlacement#INLINE}.</p>
     *
     * @param placement способ размещения; не {@code null}
     * @throws NullPointerException если {@code placement} — {@code null}
     * @return этот билдер
     */
    public ImageContentBuilder placement(ImagePlacement placement) {
        Objects.requireNonNull(placement, "Placement must not be null");
        this.placement = placement;
        return this;
    }

    /**
     * Задаёт горизонтальную координату в EMU относительно страницы.
     *
     * <p>Действует только при {@link ImagePlacement#FLOATING}.</p>
     *
     * @param horizontalPositionEmu координата; неотрицательная (ноль допустим)
     * @throws IllegalArgumentException если значение отрицательное
     * @return этот билдер
     */
    public ImageContentBuilder horizontalPositionEmu(long horizontalPositionEmu) {
        requireNonNegative(horizontalPositionEmu, "HorizontalPositionEmu");
        this.horizontalPositionEmu = horizontalPositionEmu;
        return this;
    }

    /**
     * Задаёт вертикальную координату в EMU относительно страницы.
     *
     * <p>Действует только при {@link ImagePlacement#FLOATING}.</p>
     *
     * @param verticalPositionEmu координата; неотрицательная (ноль допустим)
     * @throws IllegalArgumentException если значение отрицательное
     * @return этот билдер
     */
    public ImageContentBuilder verticalPositionEmu(long verticalPositionEmu) {
        requireNonNegative(verticalPositionEmu, "VerticalPositionEmu");
        this.verticalPositionEmu = verticalPositionEmu;
        return this;
    }

    /**
     * Задаёт тип обтекания текста.
     *
     * <p>Действует только при {@link ImagePlacement#FLOATING}.</p>
     *
     * @param wrapType тип обтекания; не {@code null}
     * @throws NullPointerException если {@code wrapType} — {@code null}
     * @return этот билдер
     */
    public ImageContentBuilder wrapType(WrapType wrapType) {
        Objects.requireNonNull(wrapType, "WrapType must not be null");
        this.wrapType = wrapType;
        return this;
    }

    /**
     * Собирает неизменяемую модель изображения.
     *
     * <p>Размещение — {@link ImagePlacement#INLINE} (по умолчанию).
     * При FLOATING координаты и wrap обязательны; при INLINE они
     * должны отсутствовать.</p>
     *
     * @return модель {@link ImageContent}
     * @throws IllegalStateException если данные, обе стороны или параметры
     *         размещения не заданы
     */
    public ImageContent build() {
        if (data == null) {
            throw new IllegalStateException("Image data must be set");
        }

        if (widthEmu == null || heightEmu == null) {
            throw new IllegalStateException(
                    "Image dimensions must be set: call width/height methods");
        }

        validatePlacement();

        return new ImageContent(data, name, altText, widthEmu, heightEmu,
                placement, horizontalPositionEmu, verticalPositionEmu,
                wrapType);
    }

    private void validatePlacement() {
        if (placement == ImagePlacement.INLINE) {
            if (horizontalPositionEmu != null
                    || verticalPositionEmu != null
                    || wrapType != null) {
                throw new IllegalStateException(
                        "Position and wrap must not be set for INLINE placement");
            }
            return;
        }

        if (horizontalPositionEmu == null
                || verticalPositionEmu == null
                || wrapType == null) {
            throw new IllegalStateException(
                    "Horizontal position, vertical position and wrap "
                    + "must be set for FLOATING placement");
        }
    }

    /**
     * Конвертирует положительное физическое значение в EMU
     * с округлением «половина вверх».
     */
    private static long toEmu(double value, long emuPerUnit, String fieldName) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be a positive finite number");
        }

        long emu = BigDecimal.valueOf(value)
                .multiply(BigDecimal.valueOf(emuPerUnit))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();

        if (emu <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than 0 EMU after conversion");
        }

        return emu;
    }

    private static void requirePositive(long value, String fieldName) {
        if (value <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero");
        }
    }

    private static void requireNonNegative(long value, String fieldName) {
        if (value < 0) {
            throw new IllegalArgumentException(
                    fieldName + " must not be negative");
        }
    }
}