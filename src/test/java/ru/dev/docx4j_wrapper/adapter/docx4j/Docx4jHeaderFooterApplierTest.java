package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.wml.Ftr;
import org.docx4j.wml.Hdr;
import org.docx4j.wml.P;
import org.docx4j.wml.Tbl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.builder.FooterBuilder;
import ru.dev.docx4j_wrapper.builder.HeaderBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.TableBuilder;
import ru.dev.docx4j_wrapper.builder.TableCellBuilder;
import ru.dev.docx4j_wrapper.builder.TableRowBuilder;
import ru.dev.docx4j_wrapper.content.FooterContent;
import ru.dev.docx4j_wrapper.content.HeaderContent;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TableContent;

@DisplayName("Docx4jHeaderFooterApplier")
class Docx4jHeaderFooterApplierTest {

    private Docx4jHeaderFooterApplier applier;

    @BeforeEach
    void setUp() {
        applier = new Docx4jHeaderFooterApplier();
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private PartName headerPartName() {
        try {
            return new PartName("/word/header1.xml");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create PartName", e);
        }
    }

    private PartName footerPartName() {
        try {
            return new PartName("/word/footer1.xml");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create PartName", e);
        }
    }

    private ParagraphContent paragraph(String text) {
        return new ParagraphBuilder().text(text).build();
    }

    private TableContent table() {
        return new TableBuilder()
                .add(new TableRowBuilder()
                        .add(new TableCellBuilder()
                                .add(paragraph("ячейка"))
                                .build())
                        .build())
                .build();
    }

    // ---------------------------------------------------------------------
    // 1. Создание HeaderPart
    // ---------------------------------------------------------------------

    @Nested
    @DisplayName("Создание HeaderPart")
    class CreateHeaderPart {

        @Test
        @DisplayName("Создаёт часть с заданным именем")
        void createHeaderPart_returnsPartWithGivenName() {
            PartName partName = headerPartName();
            HeaderContent content = new HeaderBuilder()
                    .add(paragraph("Текст"))
                    .build();

            HeaderPart part = applier.createHeaderPart(content, partName);

            assertNotNull(part, "HeaderPart should not be null");
            assertEquals(partName, part.getPartName(),
                    "Part should have the given part name");
        }

        @Test
        @DisplayName("Заполняет Hdr абзацами в порядке списка")
        void createHeaderPart_fillsHdrParagraphsInOrder() {
            PartName partName = headerPartName();
            HeaderContent content = new HeaderBuilder()
                    .add(paragraph("Первый"))
                    .add(paragraph("Второй"))
                    .build();

            HeaderPart part = applier.createHeaderPart(content, partName);

            Hdr hdr = part.getJaxbElement();
            assertNotNull(hdr, "Hdr element should not be null");
            assertEquals(2, hdr.getContent().size(),
                    "Hdr should contain 2 blocks");
            assertInstanceOf(P.class, hdr.getContent().get(0),
                    "First block should be a paragraph");
            assertInstanceOf(P.class, hdr.getContent().get(1),
                    "Second block should be a paragraph");
        }

        @Test
        @DisplayName("Поддерживает таблицы в колонтитуле")
        void createHeaderPart_supportsTableBlock() {
            PartName partName = headerPartName();
            HeaderContent content = new HeaderBuilder()
                    .add(paragraph("Заголовок"))
                    .add(table())
                    .build();

            HeaderPart part = applier.createHeaderPart(content, partName);

            Hdr hdr = part.getJaxbElement();
            assertEquals(2, hdr.getContent().size(),
                    "Hdr should contain 2 blocks");
            assertInstanceOf(P.class, hdr.getContent().get(0),
                    "First block should be a paragraph");
            assertInstanceOf(Tbl.class, hdr.getContent().get(1),
                    "Second block should be a table");
        }

        @Test
        @DisplayName("Пустое содержимое → пустой Hdr")
        void createHeaderPart_emptyContent_emptyHdr() {
            PartName partName = headerPartName();
            HeaderContent content = new HeaderBuilder().build();

            HeaderPart part = applier.createHeaderPart(content, partName);

            Hdr hdr = part.getJaxbElement();
            assertNotNull(hdr, "Hdr element should not be null");
            assertTrue(hdr.getContent().isEmpty(),
                    "Hdr should be empty for empty content");
        }
    }

    // ---------------------------------------------------------------------
    // 2. Создание FooterPart
    // ---------------------------------------------------------------------

    @Nested
    @DisplayName("Создание FooterPart")
    class CreateFooterPart {

        @Test
        @DisplayName("Создаёт часть с заданным именем")
        void createFooterPart_returnsPartWithGivenName() {
            PartName partName = footerPartName();
            FooterContent content = new FooterBuilder()
                    .add(paragraph("Подвал"))
                    .build();

            FooterPart part = applier.createFooterPart(content, partName);

            assertNotNull(part, "FooterPart should not be null");
            assertEquals(partName, part.getPartName(),
                    "Part should have the given part name");
        }

        @Test
        @DisplayName("Заполняет Ftr абзацами в порядке списка")
        void createFooterPart_fillsFtrParagraphsInOrder() {
            PartName partName = footerPartName();
            FooterContent content = new FooterBuilder()
                    .add(paragraph("Первый"))
                    .add(paragraph("Второй"))
                    .build();

            FooterPart part = applier.createFooterPart(content, partName);

            Ftr ftr = part.getJaxbElement();
            assertNotNull(ftr, "Ftr element should not be null");
            assertEquals(2, ftr.getContent().size(),
                    "Ftr should contain 2 blocks");
            assertInstanceOf(P.class, ftr.getContent().get(0),
                    "First block should be a paragraph");
            assertInstanceOf(P.class, ftr.getContent().get(1),
                    "Second block should be a paragraph");
        }

        @Test
        @DisplayName("Поддерживает таблицы в подвале")
        void createFooterPart_supportsTableBlock() {
            PartName partName = footerPartName();
            FooterContent content = new FooterBuilder()
                    .add(table())
                    .build();

            FooterPart part = applier.createFooterPart(content, partName);

            Ftr ftr = part.getJaxbElement();
            assertEquals(1, ftr.getContent().size(),
                    "Ftr should contain 1 block");
            assertInstanceOf(Tbl.class, ftr.getContent().get(0),
                    "Block should be a table");
        }
    }

    // ---------------------------------------------------------------------
    // 3. Некорректные аргументы
    // ---------------------------------------------------------------------

    @Nested
    @DisplayName("Некорректные аргументы")
    class InvalidArguments {

        @Test
        @DisplayName("createHeaderPart(null, ...) → NullPointerException")
        void createHeaderPart_nullContent_throwsNPE() {
            PartName partName = headerPartName();

            assertThrows(NullPointerException.class,
                    () -> applier.createHeaderPart(null, partName),
                    "createHeaderPart(null, ...) should throw NullPointerException");
        }

        @Test
        @DisplayName("createHeaderPart(..., null) → NullPointerException")
        void createHeaderPart_nullPartName_throwsNPE() {
            HeaderContent content = new HeaderBuilder().build();

            assertThrows(NullPointerException.class,
                    () -> applier.createHeaderPart(content, null),
                    "createHeaderPart(..., null) should throw NullPointerException");
        }

        @Test
        @DisplayName("createFooterPart(null, ...) → NullPointerException")
        void createFooterPart_nullContent_throwsNPE() {
            PartName partName = footerPartName();

            assertThrows(NullPointerException.class,
                    () -> applier.createFooterPart(null, partName),
                    "createFooterPart(null, ...) should throw NullPointerException");
        }

        @Test
        @DisplayName("createFooterPart(..., null) → NullPointerException")
        void createFooterPart_nullPartName_throwsNPE() {
            FooterContent content = new FooterBuilder().build();

            assertThrows(NullPointerException.class,
                    () -> applier.createFooterPart(content, null),
                    "createFooterPart(..., null) should throw NullPointerException");
        }
    }
}
