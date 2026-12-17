package ru.dev.docx4j_wrapper.builder;

import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.PageNumberSettings;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberPosition;

/*
    Пример использования:
    PageNumberSettings pageNumberSettings = PageNumberBuilder.create()
        .enabled(true)
        .startFrom(1)
        .format(PageNumberFormat.DECIMAL)
        .position(PageNumberPosition.FOOTER_CENTER)
        .build();
*/
/**
 * Флюентный билдер настроек нумерации страниц {@code PageNumberSettings}.
 *
 * <p>Включение, начальный номер, формат и позиция отображения.
 * Валидация состояния — в {@code build()}.</p>
 */
public final class PageNumberBuilder {

    private boolean enabled = true;
    private int startFrom = 1;
    private PageNumberFormat format;
    private PageNumberPosition position;

    private PageNumberBuilder() {
    }

    public static PageNumberBuilder create() {
        return new PageNumberBuilder();
    }

    /**
     * Включает или отключает нумерацию страниц.
     *
     * <p>По умолчанию — {@code true}.</p>
     */
    public PageNumberBuilder enabled(boolean enabled) {
        this.enabled = enabled;
        return this;
    }

    /**
     * Задаёт номер первой страницы нумерации.
     *
     * <p>Должно быть больше нуля. По умолчанию — {@code 1}.</p>
     *
     * @throws IllegalArgumentException если значение не больше нуля
     */
    public PageNumberBuilder startFrom(int startFrom) {
        if (startFrom <= 0) {
            throw new IllegalArgumentException(
                "startFrom must be greater than zero");
        }

        this.startFrom = startFrom;
        return this;
    }

    /**
     * Задаёт формат нумерации страниц. Обязательное поле.
     */
    public PageNumberBuilder format(PageNumberFormat format) {
        this.format = Objects.requireNonNull(
                format, "PageNumberFormat must not be null");
        return this;
    }

    /**
     * Задаёт позицию (место и выравнивание) отображения номера.
     * Обязательное поле.
     */
    public PageNumberBuilder position(PageNumberPosition position) {
        this.position = Objects.requireNonNull(
                position, "PageNumberPosition must not be null");
        return this;
    }

    /**
     * Создаёт модель настроек нумерации страниц.
     *
     * @throws IllegalStateException если не заданы format или position
     */
    public PageNumberSettings build() {
        if (format == null) {
            throw new IllegalStateException(
                "Format must be specified: use format()");
        }

        if (position == null) {
            throw new IllegalStateException(
                "Position must be specified: use position()");
        }

        return new PageNumberSettings(enabled, startFrom, format, position);
    }
}
