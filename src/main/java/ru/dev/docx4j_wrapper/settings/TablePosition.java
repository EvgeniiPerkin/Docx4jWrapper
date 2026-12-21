package ru.dev.docx4j_wrapper.settings;

import java.util.Objects;

import ru.dev.docx4j_wrapper.settings.enums.RelativeVerticalPosition;

/**
 * Вертикальное позиционирование плавающей таблицы.
 *
 * <p>Координата задаётся в пунктах (pt).
 * Преобразование в twips выполняется в docx4j-адаптере.</p>
 */
public final class TablePosition {

    private final double verticalPositionPt;
    private final RelativeVerticalPosition relativeVerticalPosition;

    public TablePosition(
            double verticalPositionPt,
            RelativeVerticalPosition relativeVerticalPosition) {

        if (!Double.isFinite(verticalPositionPt)) {
            throw new IllegalArgumentException(
                    "Vertical position must be a finite number");
        }

        this.verticalPositionPt = verticalPositionPt;
        this.relativeVerticalPosition = Objects.requireNonNull(
                relativeVerticalPosition,
                "RelativeVerticalPosition must not be null");
    }

    public double getVerticalPositionPt() {
        return verticalPositionPt;
    }

    public RelativeVerticalPosition getRelativeVerticalPosition() {
        return relativeVerticalPosition;
    }
}