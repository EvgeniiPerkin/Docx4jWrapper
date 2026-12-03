package ru.dev.docx4j_wrapper.adapter.docx4j;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Docx4jUnitConverter")
class Docx4jUnitConverterTest {

    @Nested
    @DisplayName("cmToDxa")
    class CmToDxa {

        @Test
        @DisplayName("1 см ≈ 567 dxa")
        void shouldConvertCmToDxa() {
            assertEquals(567L, Docx4jUnitConverter.cmToDxa(1.0));
        }

        @Test
        @DisplayName("2.54 см (1 дюйм) = 1440 dxa")
        void shouldConvertInchInCmToDxa() {
            assertEquals(1440L, Docx4jUnitConverter.cmToDxa(2.54));
        }
    }

    @Nested
    @DisplayName("mmToDxa")
    class MmToDxa {

        @Test
        @DisplayName("25.4 мм (1 дюйм) = 1440 dxa")
        void shouldConvertInchInMmToDxa() {
            assertEquals(1440L, Docx4jUnitConverter.mmToDxa(25.4));
        }

        @Test
        @DisplayName("10 мм ≈ 567 dxa")
        void shouldConvertMmToDxa() {
            assertEquals(567L, Docx4jUnitConverter.mmToDxa(10.0));
        }
    }

    @Nested
    @DisplayName("inchToDxa")
    class InchToDxa {

        @Test
        @DisplayName("1 дюйм = 1440 dxa")
        void shouldConvertInchToDxa() {
            assertEquals(1440L, Docx4jUnitConverter.inchToDxa(1.0));
        }

        @Test
        @DisplayName("0.5 дюйма = 720 dxa")
        void shouldConvertHalfInchToDxa() {
            assertEquals(720L, Docx4jUnitConverter.inchToDxa(0.5));
        }
    }

    @Nested
    @DisplayName("ptToDxa")
    class PtToDxa {

        @Test
        @DisplayName("1 pt = 20 dxa")
        void shouldConvertPtToDxa() {
            assertEquals(20L, Docx4jUnitConverter.ptToDxa(1.0));
        }

        @Test
        @DisplayName("12 pt = 240 dxa")
        void shouldConvert12PtToDxa() {
            assertEquals(240L, Docx4jUnitConverter.ptToDxa(12.0));
        }
    }

    @Nested
    @DisplayName("dxaToCm")
    class DxaToCm {

        @Test
        @DisplayName("1440 dxa = 2.54 см")
        void shouldConvertDxaToCm() {
            assertEquals(2.54, Docx4jUnitConverter.dxaToCm(1440L), 1e-9);
        }

        @Test
        @DisplayName("0 dxa = 0 см")
        void shouldConvertZeroDxaToCm() {
            assertEquals(0.0, Docx4jUnitConverter.dxaToCm(0L), 1e-9);
        }
    }

    @Nested
    @DisplayName("ptToBorderSize")
    class PtToBorderSize {

        @Test
        @DisplayName("1.0 pt = 8")
        void shouldConvert1PtToBorderSize() {
            assertEquals(8L, Docx4jUnitConverter.ptToBorderSize(1.0));
        }

        @Test
        @DisplayName("1.5 pt = 12")
        void shouldConvert1_5PtToBorderSize() {
            assertEquals(12L, Docx4jUnitConverter.ptToBorderSize(1.5));
        }

        @Test
        @DisplayName("2.0 pt = 16")
        void shouldConvert2PtToBorderSize() {
            assertEquals(16L, Docx4jUnitConverter.ptToBorderSize(2.0));
        }
    }
}
