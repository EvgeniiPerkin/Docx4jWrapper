package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.settings.enums.SpecialCharacter;

@DisplayName("ParagraphBuilder: спецсимволы и Unicode")
class ParagraphBuilderUnicodeTest {

    @Nested
    @DisplayName("addUnicode")
    class AddUnicode {

        @Test
        @DisplayName("BMP-символ добавляется как текст")
        void bmpCodePoint_addedAsText() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("до ")
                    .addUnicode(0x00A0)
                    .text("после")
                    .build();

            assertEquals(3, content.getRuns().size());
            assertEquals("до ", content.getRuns().get(0).getText());
            assertEquals("\u00A0", content.getRuns().get(1).getText());
            assertEquals("после", content.getRuns().get(2).getText());
        }

        @Test
        @DisplayName("Символ вне BMP (U+1F600) добавляется корректно")
        void supplementaryCodePoint_addedCorrectly() {
            ParagraphContent content = new ParagraphBuilder()
                    .addUnicode(0x1F600)
                    .build();

            assertEquals(1, content.getRuns().size());
            assertEquals("\uD83D\uDE00", content.getRuns().get(0).getText());
            assertEquals(2, content.getRuns().get(0).getText().length());
        }

        @Test
        @DisplayName("Символ добавляется отдельным run без стиля")
        void codePoint_addedAsUnstyledRun() {
            ParagraphContent content = new ParagraphBuilder()
                    .text("текст", new StyleBuilder().bold().build())
                    .addUnicode(0x2014)
                    .build();

            assertEquals(2, content.getRuns().size());
            assertNull(content.getRuns().get(1).getStyle());
        }

        @ParameterizedTest
        @ValueSource(ints = {-1, 0xD800, 0xDFFF, 0x110000, Integer.MAX_VALUE})
        @DisplayName("Некорректные code point → IllegalArgumentException")
        void invalidCodePoint_throwsIAE(int codePoint) {
            assertThrows(IllegalArgumentException.class,
                    () -> new ParagraphBuilder().addUnicode(codePoint),
                    "code point 0x" + Integer.toHexString(codePoint)
                            + " should be rejected");
        }

        @Test
        @DisplayName("Границы диапазона 0 и 0x10FFFF принимаются")
        void codePointBoundaries_accepted() {
            assertEquals("\u0000", new ParagraphBuilder()
                    .addUnicode(0).build().getRuns().get(0).getText());
            assertEquals(
                    new String(Character.toChars(0x10FFFF)),
                    new ParagraphBuilder()
                            .addUnicode(0x10FFFF).build()
                            .getRuns().get(0).getText());
        }
    }

    @Nested
    @DisplayName("addSpecialCharacter")
    class AddSpecialCharacter {

        @ParameterizedTest
        @EnumSource(SpecialCharacter.class)
        @DisplayName("Каждый SpecialCharacter добавляет свой символ")
        void eachEnumCharacter_added(SpecialCharacter character) {
            ParagraphContent content = new ParagraphBuilder()
                    .addSpecialCharacter(character)
                    .build();

            assertEquals(1, content.getRuns().size());
            assertEquals(
                    new String(Character.toChars(character.getCodePoint())),
                    content.getRuns().get(0).getText());
        }

        @Test
        @DisplayName("addSpecialCharacter эквивалентен addUnicode")
        void equivalentToAddUnicode() {
            ParagraphContent viaEnum = new ParagraphBuilder()
                    .addSpecialCharacter(SpecialCharacter.EM_DASH)
                    .build();
            ParagraphContent viaInt = new ParagraphBuilder()
                    .addUnicode(0x2014)
                    .build();

            assertEquals(
                    viaEnum.getRuns().get(0).getText(),
                    viaInt.getRuns().get(0).getText());
        }

        @Test
        @DisplayName("addSpecialCharacter(null) → NullPointerException")
        void nullCharacter_throwsNPE() {
            assertThrows(NullPointerException.class,
                    () -> new ParagraphBuilder().addSpecialCharacter(null));
        }
    }
}