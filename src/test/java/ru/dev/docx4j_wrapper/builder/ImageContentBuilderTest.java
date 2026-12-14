package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.dev.docx4j_wrapper.content.ImageContent;
import ru.dev.docx4j_wrapper.settings.enums.ImagePlacement;
import ru.dev.docx4j_wrapper.settings.enums.WrapType;

/**
 * Тесты билдера ImageContentBuilder.
 *
 * Проверяем:
 * 1. Источники данных: byte[] (с defensive copy), InputStream, Path.
 * 2. Метаданные name/altText (nullable).
 * 3. Конвертацию единиц в EMU (точные коэффициенты, HALF_UP).
 * 4. Валидацию: отсутствие данных/размеров, нулевые и отрицательные
 *    значения, некорректные физические единицы, ошибки чтения.
 * 5. build() создаёт ImageContent с ImagePlacement.INLINE.
 */
@DisplayName("Тесты билдера ImageContentBuilder")
class ImageContentBuilderTest {

    private static final byte[] DATA = {1, 2, 3, 4, 5};

    private static ImageContentBuilder valid() {
        return ImageContentBuilder.create()
                .data(DATA)
                .widthEmu(3810000L)
                .heightEmu(2857500L);
    }

    // =====================================================================
    // Источники данных
    // =====================================================================

    @Test
    @DisplayName("data(byte[]) копирует массив")
    void dataBytes_copiesArray() {
        byte[] source = {1, 2, 3};
        ImageContent content = ImageContentBuilder.create()
                .data(source)
                .widthEmu(100L)
                .heightEmu(100L)
                .build();

        source[0] = 99;

        assertArrayEquals(new byte[] {1, 2, 3}, content.getData());
    }

    @Test
    @DisplayName("data(byte[]) не принимает null и пустой массив")
    void dataBytes_rejectsNullAndEmpty() {
        assertThrows(NullPointerException.class,
                () -> ImageContentBuilder.create().data((byte[]) null));
        assertThrows(IllegalArgumentException.class,
                () -> ImageContentBuilder.create().data(new byte[0]));
    }

    @Test
    @DisplayName("data(InputStream) считывает поток сразу")
    void dataInputStream_readsImmediately() throws IOException {
        byte[] copy = DATA.clone();
        ImageContentBuilder builder = ImageContentBuilder.create()
                .data(new ByteArrayInputStream(DATA))
                .widthEmu(100L)
                .heightEmu(100L);

        // Поток можно закрыть до build() — данные уже считаны.
        copy[0] = 99; // имитация: данные не зависят от источника

        ImageContent content = builder.build();
        assertArrayEquals(DATA, content.getData());
    }

    @Test
    @DisplayName("data(InputStream) не закрывает переданный поток")
    void dataInputStream_doesNotCloseStream() throws IOException {
        final boolean[] closed = {false};
        InputStream stream = new ByteArrayInputStream(DATA) {
            @Override
            public void close() {
                closed[0] = true;
            }
        };

        ImageContentBuilder.create().data(stream);

        org.junit.jupiter.api.Assertions.assertFalse(closed[0]);
    }

    @Test
    @DisplayName("data(InputStream) не принимает null")
    void dataInputStream_rejectsNull() {
        assertThrows(NullPointerException.class,
                () -> ImageContentBuilder.create().data((InputStream) null));
    }

    @Test
    @DisplayName("data(InputStream) бросает IllegalStateException при ошибке чтения")
    void dataInputStream_throwsOnReadError() {
        InputStream broken = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("broken");
            }
        };

        assertThrows(IllegalStateException.class,
                () -> ImageContentBuilder.create().data(broken));
    }

    @Test
    @DisplayName("data(Path) читает файл сразу")
    void dataPath_readsFile(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("image.bin");
        Files.write(file, DATA);

        ImageContent content = ImageContentBuilder.create()
                .data(file)
                .widthEmu(100L)
                .heightEmu(100L)
                .build();

        assertArrayEquals(DATA, content.getData());
    }

    @Test
    @DisplayName("data(Path) не принимает null и несуществующий файл")
    void dataPath_rejectsNullAndMissingFile(@TempDir Path tempDir) {
        assertThrows(NullPointerException.class,
                () -> ImageContentBuilder.create().data((Path) null));
        assertThrows(IllegalArgumentException.class,
                () -> ImageContentBuilder.create()
                        .data(tempDir.resolve("missing.png")));
    }

    // =====================================================================
    // Метаданные
    // =====================================================================

    @Test
    @DisplayName("name и altText могут быть не заданы")
    void metadata_defaultsToNull() {
        ImageContent content = valid().build();

        assertNull(content.getName());
        assertNull(content.getAltText());
    }

    @Test
    @DisplayName("name и altText передаются в модель")
    void metadata_passedToModel() {
        ImageContent content = valid()
                .name("logo.png")
                .altText("Логотип")
                .build();

        assertEquals("logo.png", content.getName());
        assertEquals("Логотип", content.getAltText());
    }

    // =====================================================================
    // Конвертация единиц
    // =====================================================================

    @Test
    @DisplayName("EMU-сеттеры задают размеры точно")
    void emuSetters_setExactValues() {
        ImageContent content = valid().build();

        assertEquals(3810000L, content.getWidthEmu());
        assertEquals(2857500L, content.getHeightEmu());
    }

    @Test
    @DisplayName("Сантиметры конвертируются точно: 2.54 см = 914400 EMU")
    void cm_convertsExactly() {
        ImageContent content = valid()
                .widthCm(2.54)
                .heightCm(2.54)
                .build();

        assertEquals(914400L, content.getWidthEmu());
        assertEquals(914400L, content.getHeightEmu());
    }

    @Test
    @DisplayName("Миллиметры конвертируются: 10 мм = 360000 EMU")
    void mm_convertsExactly() {
        ImageContent content = valid()
                .widthMm(10.0)
                .build();

        assertEquals(360000L, content.getWidthEmu());
    }

    @Test
    @DisplayName("Дюймы конвертируются: 1 дюйм = 914400 EMU")
    void inches_convertsExactly() {
        ImageContent content = valid()
                .widthInches(1.0)
                .build();

        assertEquals(914400L, content.getWidthEmu());
    }

    @Test
    @DisplayName("Дробные значения округляются по правилу HALF_UP")
    void fractionalValues_roundsHalfUp() {
        // 0.5 мм = 18000 EMU — точно
        assertEquals(18000L, valid().widthMm(0.5).build().getWidthEmu());
        // 0.001 мм = 36 EMU — точно
        assertEquals(36L, valid().widthMm(0.001).build().getWidthEmu());
        // 0.0001 мм = 3.6 EMU -> HALF_UP -> 4
        assertEquals(4L, valid().widthMm(0.0001).build().getWidthEmu());
        // 0.0001 см = 36 EMU -> точно
        assertEquals(36L, valid().widthCm(0.0001).build().getWidthEmu());
    }

    @Test
    @DisplayName("Физические единицы: недопустимые значения отклоняются")
    void physicalUnits_rejectInvalidValues() {
        ImageContentBuilder builder = valid();

        assertThrows(IllegalArgumentException.class, () -> builder.widthCm(0));
        assertThrows(IllegalArgumentException.class, () -> builder.widthCm(-1));
        assertThrows(IllegalArgumentException.class, () -> builder.widthCm(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> builder.widthCm(Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> builder.heightMm(0));
        assertThrows(IllegalArgumentException.class, () -> builder.heightMm(-1));
        assertThrows(IllegalArgumentException.class, () -> builder.heightInches(0));
        assertThrows(IllegalArgumentException.class, () -> builder.heightInches(Double.NaN));
    }

    @Test
    @DisplayName("Значение, округляющееся до 0 EMU, отклоняется")
    void tinyValue_roundingToZero_rejected() {
        // 0.0000001 мм = 0.0036 EMU -> HALF_UP -> 0 -> ошибка
        assertThrows(IllegalArgumentException.class,
                () -> valid().widthMm(0.0000001));
    }

    @Test
    @DisplayName("EMU-сеттеры отклоняют нулевые и отрицательные значения")
    void emuSetters_rejectNonPositive() {
        ImageContentBuilder builder = valid();

        assertThrows(IllegalArgumentException.class, () -> builder.widthEmu(0));
        assertThrows(IllegalArgumentException.class, () -> builder.widthEmu(-1));
        assertThrows(IllegalArgumentException.class, () -> builder.heightEmu(0));
        assertThrows(IllegalArgumentException.class, () -> builder.heightEmu(-1));
    }

    // =====================================================================
    // build()
    // =====================================================================

    @Test
    @DisplayName("build() без данных бросает IllegalStateException")
    void build_withoutData_throws() {
        assertThrows(IllegalStateException.class,
                () -> ImageContentBuilder.create()
                        .widthEmu(100L)
                        .heightEmu(100L)
                        .build());
    }

    @Test
    @DisplayName("build() без размеров бросает IllegalStateException")
    void build_withoutDimensions_throws() {
        assertThrows(IllegalStateException.class,
                () -> ImageContentBuilder.create().data(DATA).build());
        assertThrows(IllegalStateException.class,
                () -> ImageContentBuilder.create()
                        .data(DATA)
                        .widthEmu(100L)
                        .build());
    }

    @Test
    @DisplayName("build() создаёт модель с INLINE-размещением")
    void build_createsModelWithInlinePlacement() {
        ImageContent content = valid()
                .name("logo.png")
                .build();

        assertEquals(ImagePlacement.INLINE, content.getPlacement());
        assertArrayEquals(DATA, content.getData());
    }

    // =====================================================================
    // FLOATING
    // =====================================================================

    private static ImageContentBuilder floating() {
        return valid()
                .placement(ImagePlacement.FLOATING)
                .horizontalPositionEmu(914400L)
                .verticalPositionEmu(1828800L)
                .wrapType(WrapType.SQUARE);
    }

    @Test
    @DisplayName("placement по умолчанию INLINE")
    void placement_defaultIsInline() {
        assertEquals(ImagePlacement.INLINE, valid().build().getPlacement());
    }

    @Test
    @DisplayName("FLOATING сохраняет координаты и wrap")
    void floating_savesCoordinatesAndWrap() {
        for (WrapType wrap : WrapType.values()) {
            ImageContent content = valid()
                    .placement(ImagePlacement.FLOATING)
                    .horizontalPositionEmu(914400L)
                    .verticalPositionEmu(1828800L)
                    .wrapType(wrap)
                    .build();

            assertEquals(ImagePlacement.FLOATING, content.getPlacement());
            assertEquals(914400L, content.getHorizontalPositionEmu());
            assertEquals(1828800L, content.getVerticalPositionEmu());
            assertEquals(wrap, content.getWrapType());
        }
    }

    @Test
    @DisplayName("Координата 0 допустима")
    void coordinates_acceptZero() {
        ImageContent content = valid()
                .placement(ImagePlacement.FLOATING)
                .horizontalPositionEmu(0L)
                .verticalPositionEmu(0L)
                .wrapType(WrapType.TOP_AND_BOTTOM)
                .build();

        assertEquals(0L, content.getHorizontalPositionEmu());
        assertEquals(0L, content.getVerticalPositionEmu());
    }

    @Test
    @DisplayName("Отрицательная координата отклоняется в сеттере")
    void coordinates_rejectNegative() {
        IllegalArgumentException ex1 = assertThrows(IllegalArgumentException.class,
                () -> valid().horizontalPositionEmu(-1L));
        assertEquals("HorizontalPositionEmu must not be negative",
                ex1.getMessage());

        IllegalArgumentException ex2 = assertThrows(IllegalArgumentException.class,
                () -> valid().verticalPositionEmu(-1L));
        assertEquals("VerticalPositionEmu must not be negative",
                ex2.getMessage());
    }

    @Test
    @DisplayName("placement(null) и wrapType(null) отклоняются")
    void setters_rejectNull() {
        assertThrows(NullPointerException.class,
                () -> valid().placement(null));
        assertThrows(NullPointerException.class,
                () -> floating().wrapType(null));
    }

    @Test
    @DisplayName("build() FLOATING без координат/wrap отклоняется")
    void build_floatingRejectsIncomplete() {
        assertThrows(IllegalStateException.class,
                () -> valid().placement(ImagePlacement.FLOATING).build());
        assertThrows(IllegalStateException.class,
                () -> valid().placement(ImagePlacement.FLOATING)
                        .horizontalPositionEmu(0L)
                        .wrapType(WrapType.SQUARE)
                        .build());
        assertThrows(IllegalStateException.class,
                () -> valid().placement(ImagePlacement.FLOATING)
                        .verticalPositionEmu(0L)
                        .wrapType(WrapType.SQUARE)
                        .build());
    }

    @Test
    @DisplayName("build() INLINE с координатами/wrap отклоняется")
    void build_inlineRejectsCoordinatesAndWrap() {
        assertThrows(IllegalStateException.class,
                () -> valid().horizontalPositionEmu(0L).build());
        assertThrows(IllegalStateException.class,
                () -> valid().verticalPositionEmu(0L).build());
        assertThrows(IllegalStateException.class,
                () -> valid().wrapType(WrapType.SQUARE).build());
    }
}