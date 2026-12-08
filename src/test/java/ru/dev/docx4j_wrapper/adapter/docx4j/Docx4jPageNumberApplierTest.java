package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.math.BigInteger;

import org.docx4j.jaxb.Context;
import org.docx4j.wml.CTPageNumber;
import org.docx4j.wml.NumberFormat;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.SectPr;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import ru.dev.docx4j_wrapper.settings.PageNumberSettings;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberPosition;

@DisplayName("Docx4jPageNumberApplier")
class Docx4jPageNumberApplierTest {

    private Docx4jPageNumberApplier applier;

    @BeforeEach
    void setUp() {
        applier = new Docx4jPageNumberApplier();
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private SectPr createSectPr() {
        return Context.getWmlObjectFactory().createSectPr();
    }

    private PageNumberSettings settings(
            boolean enabled,
            int startFrom,
            PageNumberFormat format) {

        return new PageNumberSettings(
                enabled,
                startFrom,
                format,
                PageNumberPosition.FOOTER_CENTER);
    }

    /**
     * Создаёт существующий w:pgNumType с заданными значениями
     * (имитация загруженного документа).
     */
    private CTPageNumber existingPgNumType(
            NumberFormat fmt,
            BigInteger start) {

        ObjectFactory factory = Context.getWmlObjectFactory();
        CTPageNumber pgNumType = factory.createCTPageNumber();
        pgNumType.setFmt(fmt);
        pgNumType.setStart(start);
        return pgNumType;
    }

    // =====================================================================
    // 1. Преобразование форматов
    // =====================================================================

    @Nested
    @DisplayName("Преобразование форматов")
    class FormatConversion {

        @ParameterizedTest
        @EnumSource(PageNumberFormat.class)
        @DisplayName("Каждый формат преобразуется в соответствующий NumberFormat")
        void shouldConvertEachFormat(PageNumberFormat format) {
            SectPr sectPr = createSectPr();

            applier.applyPgNumType(settings(true, 1, format), sectPr);

            CTPageNumber pgNumType = sectPr.getPgNumType();
            assertNotNull(pgNumType, "pgNumType should be set");
            assertEquals(
                    NumberFormat.fromValue(format.getValue()),
                    pgNumType.getFmt(),
                    "fmt should match the model format");
        }
    }

    // =====================================================================
    // 2. Начальный номер
    // =====================================================================

    @Nested
    @DisplayName("Начальный номер")
    class StartFrom {

        @Test
        @DisplayName("startFrom сохраняется в w:pgNumType/@w:start")
        void shouldPreserveStartFrom() {
            SectPr sectPr = createSectPr();

            applier.applyPgNumType(
                    settings(true, 5, PageNumberFormat.DECIMAL), sectPr);

            assertEquals(
                    BigInteger.valueOf(5),
                    sectPr.getPgNumType().getStart(),
                    "start should equal startFrom");
        }
    }

    // =====================================================================
    // 3. Отключённая нумерация
    // =====================================================================

    @Nested
    @DisplayName("Отключённая нумерация")
    class Disabled {

        @Test
        @DisplayName("enabled=false не создаёт w:pgNumType")
        void shouldNotCreatePgNumTypeWhenDisabled() {
            SectPr sectPr = createSectPr();

            applier.applyPgNumType(
                    settings(false, 1, PageNumberFormat.DECIMAL), sectPr);

            assertNull(
                    sectPr.getPgNumType(),
                    "pgNumType should be null when disabled");
        }
    }

    // =====================================================================
    // 4. Замена существующего pgNumType
    // =====================================================================

    @Nested
    @DisplayName("Замена существующего pgNumType")
    class ReplacingExisting {

        @Test
        @DisplayName("существующий w:pgNumType заменяется значениями модели")
        void shouldReplaceExistingPgNumType() {
            SectPr sectPr = createSectPr();
            CTPageNumber existing = existingPgNumType(
                    NumberFormat.UPPER_ROMAN, BigInteger.valueOf(100));
            sectPr.setPgNumType(existing);

            applier.applyPgNumType(
                    settings(true, 7, PageNumberFormat.DECIMAL), sectPr);

            CTPageNumber pgNumType = sectPr.getPgNumType();
            assertNotNull(pgNumType);
            assertNotSame(existing, pgNumType,
                    "pgNumType should be replaced with a new instance");
            assertEquals(NumberFormat.DECIMAL, pgNumType.getFmt());
            assertEquals(BigInteger.valueOf(7), pgNumType.getStart());
        }
    }

    // =====================================================================
    // 5. Сохранение остальных свойств SectPr
    // =====================================================================

    @Nested
    @DisplayName("Сохранение остальных свойств SectPr")
    class PreservingOtherProperties {

        @Test
        @DisplayName("остальные свойства SectPr сохраняются")
        void shouldPreserveOtherSectPrProperties() {
            ObjectFactory factory = Context.getWmlObjectFactory();
            SectPr sectPr = createSectPr();

            // Задаём другие свойства SectPr
            SectPr.PgSz pgSz = factory.createSectPrPgSz();
            pgSz.setW(BigInteger.valueOf(11906));
            pgSz.setH(BigInteger.valueOf(16838));
            sectPr.setPgSz(pgSz);

            SectPr.PgMar pgMar = factory.createSectPrPgMar();
            pgMar.setTop(BigInteger.valueOf(1134));
            pgMar.setBottom(BigInteger.valueOf(1134));
            pgMar.setLeft(BigInteger.valueOf(1134));
            pgMar.setRight(BigInteger.valueOf(1134));
            sectPr.setPgMar(pgMar);

            applier.applyPgNumType(
                    settings(true, 1, PageNumberFormat.DECIMAL), sectPr);

            // pgNumType применён
            assertNotNull(sectPr.getPgNumType());

            // Остальные свойства не изменены
            assertSame(pgSz, sectPr.getPgSz(), "PgSz should be preserved");
            assertEquals(BigInteger.valueOf(11906), sectPr.getPgSz().getW());
            assertEquals(BigInteger.valueOf(16838), sectPr.getPgSz().getH());
            assertSame(pgMar, sectPr.getPgMar(), "PgMar should be preserved");
            assertEquals(BigInteger.valueOf(1134), sectPr.getPgMar().getTop());
            assertEquals(BigInteger.valueOf(1134), sectPr.getPgMar().getBottom());
            assertEquals(BigInteger.valueOf(1134), sectPr.getPgMar().getLeft());
            assertEquals(BigInteger.valueOf(1134), sectPr.getPgMar().getRight());
        }
    }
}
