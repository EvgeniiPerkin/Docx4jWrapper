package ru.dev.docx4j_wrapper.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import jakarta.xml.bind.JAXBElement;

import org.docx4j.XmlUtils;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.Body;
import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.CTHeight;
import org.docx4j.wml.Jc;
import org.docx4j.wml.JcEnumeration;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.UnderlineEnumeration;
import org.docx4j.wml.R;
import org.docx4j.wml.RPr;
import org.docx4j.wml.CTBorder;
import org.docx4j.wml.STBorder;
import org.docx4j.wml.STHeightRule;
import org.docx4j.wml.STVerticalJc;
import org.docx4j.wml.Tbl;
import org.docx4j.wml.TblBorders;
import org.docx4j.wml.TblGrid;
import org.docx4j.wml.TblGridCol;
import org.docx4j.wml.TblPr;
import org.docx4j.wml.TblWidth;
import org.docx4j.wml.Tc;
import org.docx4j.wml.TcMar;
import org.docx4j.wml.Text;
import org.docx4j.wml.Tr;
import org.docx4j.wml.TrPr;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.TableCellContent;
import ru.dev.docx4j_wrapper.content.TableContent;
import ru.dev.docx4j_wrapper.content.TableRowContent;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.BorderColor;
import ru.dev.docx4j_wrapper.settings.BorderSize;
import ru.dev.docx4j_wrapper.settings.CellMargins;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.RowHeight;
import ru.dev.docx4j_wrapper.settings.TableBorders;
import ru.dev.docx4j_wrapper.settings.TableCellSpacing;
import ru.dev.docx4j_wrapper.settings.TableIndent;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalAlignment;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalMerge;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;
import ru.dev.docx4j_wrapper.settings.enums.RowHeightRule;
import ru.dev.docx4j_wrapper.settings.enums.SectionBreak;
import ru.dev.docx4j_wrapper.settings.enums.TableAlignment;

@DisplayName("ContentBuilder интеграционные тесты")
class ContentBuilderTest {

    private static final Path OUTPUT_DIR = Path.of("target", "classes");

    private DocumentContext context;
    private DocumentBuilder builder;

    @BeforeEach
    void setUp() throws Exception {
        context = DocumentFactory.create();
        builder = new DocumentBuilder(context);
    }

    // =====================================================================
    // 1. Один параграф
    // =====================================================================

    @Nested
    @DisplayName("Один параграф")
    class SingleParagraph {

        @Test
        @DisplayName("Добавление одного параграфа через document.content().add(...)")
        void addSingleParagraph() {
            ParagraphContent paragraph = new ParagraphBuilder()
                    .text("Привет, мир!")
                    .build();

            builder.content().add(paragraph);

            Body body = context.getMainDocumentPart()
                    .getJaxbElement().getBody();
            List<Object> content = body.getContent();

            assertTrue(!content.isEmpty(), "Body should not be empty");

            // Ищем наш параграф
            P found = findParagraphByText(content, "Привет, мир!");
            assertNotNull(found, "Paragraph with text should be found in body");
        }
    }

    // =====================================================================
    // 2. Несколько параграфов и порядок
    // =====================================================================

    @Nested
    @DisplayName("Несколько параграфов")
    class MultipleParagraphs {

        @Test
        @DisplayName("Порядок параграфов сохраняется в Body")
        void paragraphOrder_preserved() {
            builder.content()
                    .add(new ParagraphBuilder().text("Первый").build())
                    .add(new ParagraphBuilder().text("Второй").build())
                    .add(new ParagraphBuilder().text("Третий").build());

            Body body = context.getMainDocumentPart()
                    .getJaxbElement().getBody();
            List<Object> content = body.getContent();

            int firstIdx = findParagraphIndex(content, "Первый");
            int secondIdx = findParagraphIndex(content, "Второй");
            int thirdIdx = findParagraphIndex(content, "Третий");

            assertTrue(firstIdx >= 0, "First paragraph should be found");
            assertTrue(secondIdx >= 0, "Second paragraph should be found");
            assertTrue(thirdIdx >= 0, "Third paragraph should be found");
            assertTrue(firstIdx < secondIdx,
                    "First paragraph should come before second");
            assertTrue(secondIdx < thirdIdx,
                    "Second paragraph should come before third");
        }
    }

    // =====================================================================
    // 3. Параграф с форматированием
    // =====================================================================

    @Nested
    @DisplayName("Параграф с форматированием")
    class FormattedParagraph {

        @Test
        @DisplayName("Форматирование сохраняется в Body")
        void formatting_preserved() {
            ParagraphContent paragraph = new ParagraphBuilder()
                    .alignment(ParagraphAlignment.CENTER)
                    .text("Центр", new StyleBuilder()
                            .fontSize(14)
                            .bold()
                            .build())
                    .build();

            builder.content().add(paragraph);

            Body body = context.getMainDocumentPart()
                    .getJaxbElement().getBody();
            P found = findParagraphByText(body.getContent(), "Центр");

            assertNotNull(found, "Formatted paragraph should be found");

            // Проверка выравнивания
            PPr pPr = found.getPPr();
            assertNotNull(pPr, "PPr should be set");
            Jc jc = pPr.getJc();
            assertNotNull(jc, "Jc should be set");
            assertEquals(JcEnumeration.CENTER, jc.getVal());

            // Проверка стиля текста
            R run = (R) found.getContent().get(0);
            RPr rPr = run.getRPr();
            assertNotNull(rPr, "RPr should be set");
            assertNotNull(rPr.getSz(), "Font size should be set");
            assertEquals(BigInteger.valueOf(28), rPr.getSz().getVal());
            assertNotNull(rPr.getB(), "Bold should be set");
            assertTrue(rPr.getB().isVal());
        }
    }

    // =====================================================================
    // 4. DOCX save → reload → проверка содержимого
    // =====================================================================

    @Nested
    @DisplayName("Save / Reload")
    class SaveReload {

        @Test
        @DisplayName("Содержимое сохраняется и восстанавливается")
        void saveAndReload_contentPreserved() throws Exception {
            builder.content()
                    .add(new ParagraphBuilder()
                            .text("Первый абзац")
                            .build())
                    .add(new ParagraphBuilder()
                            .alignment(ParagraphAlignment.RIGHT)
                            .text("Второй абзац")
                            .build());

            Path docxFile = saveDocument("content-save-reload.docx");
            Body reloadedBody = reload(docxFile);

            // Проверка содержимого после перезагрузки
            P first = findParagraphByText(reloadedBody.getContent(), "Первый абзац");
            P second = findParagraphByText(reloadedBody.getContent(), "Второй абзац");

            assertNotNull(first, "First paragraph should survive save/reload");
            assertNotNull(second, "Second paragraph should survive save/reload");

            // Проверка выравнивания после перезагрузки
            Jc jc = second.getPPr().getJc();
            assertNotNull(jc, "Jc should survive save/reload");
            assertEquals(JcEnumeration.RIGHT, jc.getVal());
        }

        @Test
        @DisplayName("KeepNext сохраняется после save/reload")
        void shouldPreserveKeepNextAfterReload() throws Exception {
            builder.content()
                    .add(new ParagraphBuilder()
                            .text("Заголовок")
                            .keepNext(true)
                            .build())
                    .add(new ParagraphBuilder()
                            .text("Обычный абзац")
                            .keepNext(false)
                            .build());

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            P first = findParagraphByText(bodyContent, "Заголовок");
            P second = findParagraphByText(bodyContent, "Обычный абзац");

            assertNotNull(first);
            assertNotNull(first.getPPr());
            assertNotNull(first.getPPr().getKeepNext());
            assertTrue(first.getPPr().getKeepNext().isVal());

            assertNotNull(second);
            assertNotNull(second.getPPr());
            assertNotNull(second.getPPr().getKeepNext());
            assertFalse(second.getPPr().getKeepNext().isVal());
        }

        @Test
        @DisplayName("Стиль текста сохраняется после save/reload")
        void shouldPreserveTextStyleAfterReload() throws Exception {
            builder.content()
                    .add(new ParagraphBuilder()
                            .text(
                                    "Стилизованный текст",
                                    new StyleBuilder()
                                            .fontSize(14)
                                            .fontName("Arial")
                                            .bold()
                                            .color("FF0000")
                                            .build())
                            .build());

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            P paragraph = findParagraphByText(bodyContent, "Стилизованный текст");
            assertNotNull(paragraph);

            R run = findFirstRun(paragraph);
            assertNotNull(run);
            RPr rPr = run.getRPr();
            assertNotNull(rPr);

            // fontSize: 14pt = 28 half-points
            assertNotNull(rPr.getSz());
            assertEquals(
                    BigInteger.valueOf(28),
                    rPr.getSz().getVal());

            // fontName
            assertNotNull(rPr.getRFonts());
            assertEquals("Arial", rPr.getRFonts().getAscii());

            // bold
            assertNotNull(rPr.getB());
            assertTrue(rPr.getB().isVal());

            // color
            assertNotNull(rPr.getColor());
            assertEquals("FF0000", rPr.getColor().getVal());
        }

        @Test
        @DisplayName(
                "Italic, underline и явные false сохраняются после save/reload")
        void shouldPreserveItalicUnderlineAndExplicitFalseAfterReload()
                throws Exception {
            builder.content()
                    .add(new ParagraphBuilder()
                            .text(
                                    "Курсив и подчёркивание",
                                    new StyleBuilder()
                                            .italic(true)
                                            .underline(true)
                                            .build())
                            .build())
                    .add(new ParagraphBuilder()
                            .text(
                                    "Явное отключение",
                                    new StyleBuilder()
                                            .bold(false)
                                            .italic(false)
                                            .underline(false)
                                            .build())
                            .build());

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            // 1. Положительные значения
            P first = findParagraphByText(
                    bodyContent, "Курсив и подчёркивание");
            assertNotNull(first);

            RPr firstRPr = findFirstRun(first).getRPr();
            assertNotNull(firstRPr);

            assertNotNull(firstRPr.getI());
            assertTrue(firstRPr.getI().isVal());

            assertNotNull(firstRPr.getU());
            assertEquals(
                    UnderlineEnumeration.SINGLE,
                    firstRPr.getU().getVal());

            // 2. Явное отключение
            P second = findParagraphByText(bodyContent, "Явное отключение");
            assertNotNull(second);

            RPr secondRPr = findFirstRun(second).getRPr();
            assertNotNull(secondRPr);

            assertNotNull(secondRPr.getB());
            assertFalse(secondRPr.getB().isVal());

            assertNotNull(secondRPr.getI());
            assertFalse(secondRPr.getI().isVal());

            // Для подчёркивания при false проверяем значение U,
            // а не отсутствие элемента: отсутствие может означать,
            // что настройка не задана, а не явно отключена.
            assertNotNull(secondRPr.getU());
            assertEquals(
                    UnderlineEnumeration.NONE,
                    secondRPr.getU().getVal());
        }
    }

    // =====================================================================
    // 5. Содержимое после первой секции
    // =====================================================================

    @Nested
    @DisplayName("Содержимое после секции")
    class ContentAfterSection {

        @Test
        @DisplayName("Содержимое добавляется после первой секции")
        void contentAfterFirstSection() throws Exception {
            // Создаём первую секцию
            builder.section()
                    .id("section-1")
                    .name("Первая")
                    .pageSettings(pageSettings(
                            Orientation.PORTRAIT, 21.0, 29.7,
                            2.0, 2.0, 2.0, 2.0))
                    .apply();

            // Добавляем содержимое
            builder.content()
                    .add(new ParagraphBuilder()
                            .text("Текст после секции 1")
                            .build());

            Body body = context.getMainDocumentPart()
                    .getJaxbElement().getBody();
            List<Object> content = body.getContent();

            // Ищем наш текст
            P found = findParagraphByText(content, "Текст после секции 1");
            assertNotNull(found, "Content should be added after first section");

            // Проверяем, что текст находится ДО секционного разрыва
            // (секционный разрыв — последний P с PPr/SectPr)
            int textIdx = content.indexOf(found);
            int sectionBreakIdx = findSectionBreakIndex(content);

            if (sectionBreakIdx >= 0) {
                assertTrue(textIdx < sectionBreakIdx,
                        "Content should be before the section break paragraph");
            }
        }
    }

    // =====================================================================
    // 6. Секция 1 → текст → секция 2 → текст
    // =====================================================================

    @Nested
    @DisplayName("Секции с содержимым")
    class SectionsWithContent {

        @Test
        @DisplayName("Секционный разрыв и порядок содержимого")
        void sectionBreak_andContentOrder() throws Exception {
            // Секция 1
            builder.section()
                    .id("section-1")
                    .name("Первая")
                    .pageSettings(pageSettings(
                            Orientation.PORTRAIT, 21.0, 29.7,
                            2.0, 2.0, 2.0, 2.0))
                    .apply();

            // Текст для секции 1
            builder.content()
                    .add(new ParagraphBuilder()
                            .text("Текст секции 1")
                            .build());

            // Секция 2
            builder.section()
                    .id("section-2")
                    .name("Вторая")
                    .sectionBreak(SectionBreak.NEXT_PAGE)
                    .pageSettings(pageSettings(
                            Orientation.LANDSCAPE, 29.7, 21.0,
                            1.0, 1.0, 1.0, 1.0))
                    .apply();

            // Текст для секции 2
            builder.content()
                    .add(new ParagraphBuilder()
                            .text("Текст секции 2")
                            .build());

            Body body = context.getMainDocumentPart()
                    .getJaxbElement().getBody();
            List<Object> content = body.getContent();

            // Находим позиции
            int text1Idx = findParagraphIndex(content, "Текст секции 1");
            int text2Idx = findParagraphIndex(content, "Текст секции 2");

            assertTrue(text1Idx >= 0, "Text of section 1 should be found");
            assertTrue(text2Idx >= 0, "Text of section 2 should be found");
            assertTrue(text1Idx < text2Idx,
                    "Text of section 1 should come before text of section 2");

            // Секционный разрыв должен существовать и содержать SectPr
            int sectionBreakIdx = findSectionBreakIndex(content);
            assertTrue(sectionBreakIdx >= 0,
                    "Section break paragraph should exist");

            P sectionBreakPara = (P) content.get(sectionBreakIdx);
            PPr pPr = sectionBreakPara.getPPr();
            assertNotNull(pPr, "Section break should have PPr");
            assertNotNull(pPr.getSectPr(),
                    "Section break PPr should contain SectPr");

            // Оба текста должны быть до секционного разрыва
            assertTrue(text1Idx < sectionBreakIdx,
                    "Text of section 1 should be before section break");
            assertTrue(text2Idx < sectionBreakIdx,
                    "Text of section 2 should be before section break");
        }

        @Test
        @DisplayName("Полный сценарий: секции + текст, save/reload")
        void fullScenario_sectionsAndContent_saveReload() throws Exception {
            // Секция 1
            builder.section()
                    .id("section-1")
                    .name("Титул")
                    .pageSettings(pageSettings(
                            Orientation.PORTRAIT, 21.0, 29.7,
                            2.0, 2.0, 2.0, 2.0))
                    .apply();

            builder.content()
                    .add(new ParagraphBuilder()
                            .alignment(ParagraphAlignment.CENTER)
                            .text("Заголовок", new StyleBuilder()
                                    .fontSize(16)
                                    .bold()
                                    .build())
                            .build());

            // Секция 2
            builder.section()
                    .id("section-2")
                    .name("Основная")
                    .sectionBreak(SectionBreak.NEXT_PAGE)
                    .pageSettings(pageSettings(
                            Orientation.LANDSCAPE, 29.7, 21.0,
                            1.0, 1.0, 1.0, 1.0))
                    .apply();

            builder.content()
                    .add(new ParagraphBuilder()
                            .text("Основной текст")
                            .build());

            // Save / Reload
            Path docxFile = saveDocument("sections-content-full.docx");
            Body reloadedBody = reload(docxFile);
            List<Object> content = reloadedBody.getContent();

            // Проверяем порядок после перезагрузки
            int titleIdx = findParagraphIndex(content, "Заголовок");
            int bodyTextIdx = findParagraphIndex(content, "Основной текст");

            assertTrue(titleIdx >= 0, "Title should survive save/reload");
            assertTrue(bodyTextIdx >= 0, "Body text should survive save/reload");
            assertTrue(titleIdx < bodyTextIdx,
                    "Title should come before body text after reload");

            // Секционный разрыв должен существовать
            int sectionBreakIdx = findSectionBreakIndex(content);
            assertTrue(sectionBreakIdx >= 0,
                    "Section break should survive save/reload");

            // Оба текста должны быть до секционного разрыва
            assertTrue(titleIdx < sectionBreakIdx,
                    "Title should be before section break after reload");
            assertTrue(bodyTextIdx < sectionBreakIdx,
                    "Body text should be before section break after reload");

            // Проверяем форматирование заголовка
            P titlePara = (P) content.get(titleIdx);
            Jc jc = titlePara.getPPr().getJc();
            assertNotNull(jc, "Title alignment should survive save/reload");
            assertEquals(JcEnumeration.CENTER, jc.getVal());

            R run = (R) titlePara.getContent().get(0);
            RPr rPr = run.getRPr();
            assertNotNull(rPr.getSz(), "Font size should survive save/reload");
            assertEquals(BigInteger.valueOf(32), rPr.getSz().getVal()); // 16pt = 32 half-points
        }
    }

    // =====================================================================
    // 7. Таблица: save / reload
    // =====================================================================

    @Nested
    @DisplayName("Таблица: save / reload")
    class TableSaveReload {

        @Test
        @DisplayName("Таблица сохраняется и восстанавливается из DOCX")
        void shouldSaveAndReloadDocumentWithTable() throws Exception {
            ParagraphContent paragraph1 = new ParagraphBuilder()
                    .text("Cell 1")
                    .build();

            ParagraphContent paragraph2 = new ParagraphBuilder()
                    .text("Cell 2")
                    .build();

            TableCellContent cell1 = new TableCellBuilder()
                    .add(paragraph1)
                    .build();

            TableCellContent cell2 = new TableCellBuilder()
                    .add(paragraph2)
                    .build();

            TableRowContent row = new TableRowBuilder()
                    .add(cell1)
                    .add(cell2)
                    .build();

            TableContent table = new TableBuilder()
                    .add(row)
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            assertEquals(1, bodyContent.size());

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            assertEquals(1, resultTable.getContent().size());

            Tr resultRow = (Tr) XmlUtils.unwrap(resultTable.getContent().get(0));
            assertEquals(2, resultRow.getContent().size());

            Tc resultCell1 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(0));
            Tc resultCell2 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(1));

            assertEquals("Cell 1", extractText(resultCell1));
            assertEquals("Cell 2", extractText(resultCell2));
        }

        @Test
        @DisplayName("columnSpan сохраняется после save/reload")
        void shouldPreserveColumnSpanAfterReload() throws Exception {
            ParagraphContent paragraph1 = new ParagraphBuilder()
                    .text("Cell 1")
                    .build();

            ParagraphContent paragraph2 = new ParagraphBuilder()
                    .text("Cell 2")
                    .build();

            TableCellContent cell1 = new TableCellBuilder()
                    .add(paragraph1)
                    .columnSpan(2)
                    .build();

            TableCellContent cell2 = new TableCellBuilder()
                    .add(paragraph2)
                    .build();

            TableRowContent row = new TableRowBuilder()
                    .add(cell1)
                    .add(cell2)
                    .build();

            TableContent table = new TableBuilder()
                    .add(row)
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            Tr resultRow = (Tr) XmlUtils.unwrap(resultTable.getContent().get(0));
            Tc resultCell1 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(0));

            assertNotNull(resultCell1.getTcPr());
            assertNotNull(resultCell1.getTcPr().getGridSpan());
            assertEquals(
                    BigInteger.valueOf(2),
                    resultCell1.getTcPr().getGridSpan().getVal());
        }

        @Test
        @DisplayName("Ширина объединённой ячейки сохраняется после save/reload")
        void shouldPreserveSpannedCellWidthAfterReload() throws Exception {
            ParagraphContent paragraph1 = new ParagraphBuilder()
                    .text("Cell 1")
                    .build();

            ParagraphContent paragraph2 = new ParagraphBuilder()
                    .text("Cell 2")
                    .build();

            TableCellContent cell1 = new TableCellBuilder()
                    .add(paragraph1)
                    .columnSpan(2)
                    .build();

            TableCellContent cell2 = new TableCellBuilder()
                    .add(paragraph2)
                    .build();

            TableRowContent row = new TableRowBuilder()
                    .add(cell1)
                    .add(cell2)
                    .build();

            TableContent table = new TableBuilder()
                    .add(row)
                    .column(30.0)
                    .column(20.0)
                    .column(50.0)
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            Tr resultRow = (Tr) XmlUtils.unwrap(resultTable.getContent().get(0));
            Tc resultCell1 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(0));

            assertNotNull(resultCell1.getTcPr());

            // gridSpan
            assertNotNull(resultCell1.getTcPr().getGridSpan());
            assertEquals(
                    BigInteger.valueOf(2),
                    resultCell1.getTcPr().getGridSpan().getVal());

            // Суммарная ширина: 30% + 20% = 50% → 2500 (pct)
            TblWidth tcWidth = resultCell1.getTcPr().getTcW();
            assertNotNull(tcWidth);
            assertEquals("pct", tcWidth.getType());
            assertEquals(BigInteger.valueOf(2500), tcWidth.getW());
        }

        @Test
        @DisplayName("Вертикальное объединение сохраняется после save/reload")
        void shouldPreserveVerticalMergeAfterReload() throws Exception {
            ParagraphContent paragraph1 = new ParagraphBuilder()
                    .text("Cell 1")
                    .build();

            ParagraphContent paragraph2 = new ParagraphBuilder()
                    .text("Cell 2")
                    .build();

            TableCellContent cell1 = new TableCellBuilder()
                    .add(paragraph1)
                    .verticalMerge(CellVerticalMerge.RESTART)
                    .build();

            TableCellContent cell2 = new TableCellBuilder()
                    .add(paragraph2)
                    .verticalMerge(CellVerticalMerge.CONTINUE)
                    .build();

            TableRowContent row1 = new TableRowBuilder()
                    .add(cell1)
                    .build();

            TableRowContent row2 = new TableRowBuilder()
                    .add(cell2)
                    .build();

            TableContent table = new TableBuilder()
                    .add(row1)
                    .add(row2)
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));

            Tr resultRow1 = (Tr) XmlUtils.unwrap(resultTable.getContent().get(0));
            Tr resultRow2 = (Tr) XmlUtils.unwrap(resultTable.getContent().get(1));

            Tc firstCell = (Tc) XmlUtils.unwrap(resultRow1.getContent().get(0));
            Tc secondCell = (Tc) XmlUtils.unwrap(resultRow2.getContent().get(0));

            assertEquals("restart",
                    firstCell.getTcPr().getVMerge().getVal());

            assertEquals("continue",
                    secondCell.getTcPr().getVMerge().getVal());
        }

        @Test
        @DisplayName("Комбинированное объединение (columnSpan + vMerge) сохраняется после save/reload")
        void shouldPreserveCombinedColumnAndVerticalMergeAfterReload() throws Exception {
            TableCellContent cell1 = new TableCellBuilder()
                    .add(new ParagraphBuilder().text("Cell 1").build())
                    .columnSpan(2)
                    .verticalMerge(CellVerticalMerge.RESTART)
                    .build();

            TableCellContent cell2 = new TableCellBuilder()
                    .add(new ParagraphBuilder().text("Cell 2").build())
                    .columnSpan(2)
                    .verticalMerge(CellVerticalMerge.CONTINUE)
                    .build();

            TableCellContent cell3 = new TableCellBuilder()
                    .add(new ParagraphBuilder().text("Cell 3").build())
                    .columnSpan(2)
                    .verticalMerge(CellVerticalMerge.CONTINUE)
                    .build();

            TableContent table = new TableBuilder()
                    .add(new TableRowBuilder().add(cell1).build())
                    .add(new TableRowBuilder().add(cell2).build())
                    .add(new TableRowBuilder().add(cell3).build())
                    .column(50.0)
                    .column(50.0)
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));

            Tr resultRow1 = (Tr) XmlUtils.unwrap(resultTable.getContent().get(0));
            Tr resultRow2 = (Tr) XmlUtils.unwrap(resultTable.getContent().get(1));
            Tr resultRow3 = (Tr) XmlUtils.unwrap(resultTable.getContent().get(2));

            Tc firstCell = (Tc) XmlUtils.unwrap(resultRow1.getContent().get(0));
            Tc secondCell = (Tc) XmlUtils.unwrap(resultRow2.getContent().get(0));
            Tc thirdCell = (Tc) XmlUtils.unwrap(resultRow3.getContent().get(0));

            // gridSpan = 2 для всех трёх ячеек
            assertEquals(
                    BigInteger.valueOf(2),
                    firstCell.getTcPr().getGridSpan().getVal());
            assertEquals(
                    BigInteger.valueOf(2),
                    secondCell.getTcPr().getGridSpan().getVal());
            assertEquals(
                    BigInteger.valueOf(2),
                    thirdCell.getTcPr().getGridSpan().getVal());

            // Значения vMerge
            assertEquals("restart",
                    firstCell.getTcPr().getVMerge().getVal());
            assertEquals("continue",
                    secondCell.getTcPr().getVMerge().getVal());
            assertEquals("continue",
                    thirdCell.getTcPr().getVMerge().getVal());
        }

        @Test
        @DisplayName("Настройки таблицы сохраняются после save/reload")
        void shouldPreserveTableSettingsAfterReload() throws Exception {
            TableContent table = new TableBuilder()
                    .width(80.0)
                    .alignment(TableAlignment.CENTER)
                    .borders(true)
                    .add(new TableRowBuilder()
                            .add(new TableCellBuilder()
                                    .add(new ParagraphBuilder()
                                            .text("Тестовая ячейка")
                                            .build())
                                    .build())
                            .build())
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            TblPr properties = resultTable.getTblPr();

            // Ширина
            assertEquals("pct", properties.getTblW().getType());
            assertEquals(BigInteger.valueOf(4000), properties.getTblW().getW());

            // Выравнивание
            assertEquals(JcEnumeration.CENTER, properties.getJc().getVal());

            // Границы
            TblBorders borders = properties.getTblBorders();
            assertNotNull(borders);
            assertEquals(STBorder.SINGLE, borders.getTop().getVal());
            assertEquals(STBorder.SINGLE, borders.getInsideH().getVal());
        }

        @Test
        @DisplayName("Отступ таблицы сохраняется после save/reload")
        void shouldPreserveTableIndentAfterReload() throws Exception {
            TableContent table = new TableBuilder()
                    .indent(new TableIndent(BigInteger.valueOf(720)))
                    .add(new TableRowBuilder()
                            .add(new TableCellBuilder()
                                    .add(new ParagraphBuilder()
                                            .text("Тестовая ячейка")
                                            .build())
                                    .build())
                            .build())
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            TblPr properties = resultTable.getTblPr();

            assertNotNull(properties);
            assertNotNull(properties.getTblInd());
            assertEquals(BigInteger.valueOf(720), properties.getTblInd().getW());
            assertEquals(TblWidth.TYPE_DXA, properties.getTblInd().getType());
        }

        @Test
        @DisplayName("Интервал между ячейками сохраняется после save/reload")
        void shouldPreserveCellSpacingAfterReload() throws Exception {
            TableContent table = new TableBuilder()
                    .cellSpacing(new TableCellSpacing(BigInteger.valueOf(120)))
                    .add(new TableRowBuilder()
                            .add(new TableCellBuilder()
                                    .add(new ParagraphBuilder()
                                            .text("Тестовая ячейка")
                                            .build())
                                    .build())
                            .build())
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            TblPr properties = resultTable.getTblPr();

            assertNotNull(properties);
            assertNotNull(properties.getTblCellSpacing());
            assertEquals(BigInteger.valueOf(120), properties.getTblCellSpacing().getW());
            assertEquals(TblWidth.TYPE_DXA, properties.getTblCellSpacing().getType());
        }

        @Test
        @DisplayName("Индивидуальные границы сохраняются после save/reload")
        void shouldPreserveIndividualBordersAfterReload() throws Exception {
            TableContent table = new TableBuilder()
                    .tableBorders(new TableBorders(
                            true, false, true, false, true, false))
                    .add(new TableRowBuilder()
                            .add(new TableCellBuilder()
                                    .add(new ParagraphBuilder()
                                            .text("Тестовая ячейка")
                                            .build())
                                    .build())
                            .build())
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            TblPr properties = resultTable.getTblPr();
            TblBorders borders = properties.getTblBorders();

            assertNotNull(borders);

            CTBorder top = borders.getTop();
            assertNotNull(top);
            assertEquals(STBorder.SINGLE, top.getVal());
            assertEquals(BigInteger.valueOf(4), top.getSz());
            assertEquals("000000", top.getColor());

            CTBorder bottom = borders.getBottom();
            assertNotNull(bottom);
            assertEquals(STBorder.NONE, bottom.getVal());

            CTBorder left = borders.getLeft();
            assertNotNull(left);
            assertEquals(STBorder.SINGLE, left.getVal());
            assertEquals(BigInteger.valueOf(4), left.getSz());
            assertEquals("000000", left.getColor());

            CTBorder right = borders.getRight();
            assertNotNull(right);
            assertEquals(STBorder.NONE, right.getVal());

            CTBorder insideH = borders.getInsideH();
            assertNotNull(insideH);
            assertEquals(STBorder.SINGLE, insideH.getVal());
            assertEquals(BigInteger.valueOf(4), insideH.getSz());
            assertEquals("000000", insideH.getColor());

            CTBorder insideV = borders.getInsideV();
            assertNotNull(insideV);
            assertEquals(STBorder.NONE, insideV.getVal());
        }

        @Test
        @DisplayName("Толщина границ сохраняется после save/reload")
        void shouldPreserveBorderSizesAfterReload() throws Exception {
            TableContent table = new TableBuilder()
                    .tableBorders(new TableBorders(
                            true, true, true, true, true, true))
                    .borderSize(new BorderSize(
                            1.0, 2.0, 3.0, 4.0, 5.0, 6.0))
                    .add(new TableRowBuilder()
                            .add(new TableCellBuilder()
                                    .add(new ParagraphBuilder()
                                            .text("Тестовая ячейка")
                                            .build())
                                    .build())
                            .build())
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            TblPr properties = resultTable.getTblPr();
            TblBorders borders = properties.getTblBorders();

            assertNotNull(borders);

            CTBorder top = borders.getTop();
            assertNotNull(top);
            assertEquals(STBorder.SINGLE, top.getVal());
            assertEquals(BigInteger.valueOf(8), top.getSz());

            CTBorder bottom = borders.getBottom();
            assertNotNull(bottom);
            assertEquals(STBorder.SINGLE, bottom.getVal());
            assertEquals(BigInteger.valueOf(16), bottom.getSz());

            CTBorder left = borders.getLeft();
            assertNotNull(left);
            assertEquals(STBorder.SINGLE, left.getVal());
            assertEquals(BigInteger.valueOf(24), left.getSz());

            CTBorder right = borders.getRight();
            assertNotNull(right);
            assertEquals(STBorder.SINGLE, right.getVal());
            assertEquals(BigInteger.valueOf(32), right.getSz());

            CTBorder insideH = borders.getInsideH();
            assertNotNull(insideH);
            assertEquals(STBorder.SINGLE, insideH.getVal());
            assertEquals(BigInteger.valueOf(40), insideH.getSz());

            CTBorder insideV = borders.getInsideV();
            assertNotNull(insideV);
            assertEquals(STBorder.SINGLE, insideV.getVal());
            assertEquals(BigInteger.valueOf(48), insideV.getSz());
        }

        @Test
        @DisplayName("Цвета границ сохраняются после save/reload")
        void shouldPreserveBorderColorsAfterReload() throws Exception {
            // top/bottom/left/insideH — включены с явными цветами,
            // right — включён без явного цвета (ожидаем 000000),
            // insideV — отключён (NONE, цвет null).
            TableContent table = new TableBuilder()
                    .tableBorders(new TableBorders(
                            true, true, true, true, true, false))
                    .borderColor(new BorderColor(
                            "FF0000", "00FF00", "0000FF", null, "FF00FF", null))
                    .add(new TableRowBuilder()
                            .add(new TableCellBuilder()
                                    .add(new ParagraphBuilder()
                                            .text("Тестовая ячейка")
                                            .build())
                                    .build())
                            .build())
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            TblPr properties = resultTable.getTblPr();
            TblBorders borders = properties.getTblBorders();

            assertNotNull(borders);

            // Включённые границы с явными цветами сохраняют их.
            CTBorder top = borders.getTop();
            assertNotNull(top);
            assertEquals(STBorder.SINGLE, top.getVal());
            assertEquals("FF0000", top.getColor());

            CTBorder bottom = borders.getBottom();
            assertNotNull(bottom);
            assertEquals(STBorder.SINGLE, bottom.getVal());
            assertEquals("00FF00", bottom.getColor());

            CTBorder left = borders.getLeft();
            assertNotNull(left);
            assertEquals(STBorder.SINGLE, left.getVal());
            assertEquals("0000FF", left.getColor());

            // Включённая граница без явного цвета остаётся чёрной.
            CTBorder right = borders.getRight();
            assertNotNull(right);
            assertEquals(STBorder.SINGLE, right.getVal());
            assertEquals("000000", right.getColor());

            CTBorder insideH = borders.getInsideH();
            assertNotNull(insideH);
            assertEquals(STBorder.SINGLE, insideH.getVal());
            assertEquals("FF00FF", insideH.getColor());

            // Отключённая граница (NONE) не имеет цвета.
            CTBorder insideV = borders.getInsideV();
            assertNotNull(insideV);
            assertEquals(STBorder.NONE, insideV.getVal());
            assertNull(insideV.getColor());
        }

        @Test
        @DisplayName("Ширины столбцов сохраняются после save/reload")
        void shouldPreserveColumnWidthsAfterReload() throws Exception {
            TableContent table = new TableBuilder()
                    .column(30.0)
                    .column(70.0)
                    .add(new TableRowBuilder()
                            .add(new TableCellBuilder()
                                    .add(new ParagraphBuilder()
                                            .text("Cell 1")
                                            .build())
                                    .build())
                            .add(new TableCellBuilder()
                                    .add(new ParagraphBuilder()
                                            .text("Cell 2")
                                            .build())
                                    .build())
                            .build())
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));

            // TblGrid
            TblGrid grid = resultTable.getTblGrid();
            assertNotNull(grid);
            List<TblGridCol> gridCols = grid.getGridCol();
            assertEquals(2, gridCols.size());
            assertEquals(BigInteger.valueOf(3000), gridCols.get(0).getW());
            assertEquals(BigInteger.valueOf(7000), gridCols.get(1).getW());

            // TcW ячеек
            Tr resultRow = (Tr) XmlUtils.unwrap(resultTable.getContent().get(0));
            Tc resultCell1 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(0));
            Tc resultCell2 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(1));

            assertEquals(BigInteger.valueOf(1500), resultCell1.getTcPr().getTcW().getW());
            assertEquals(BigInteger.valueOf(3500), resultCell2.getTcPr().getTcW().getW());
        }

        @Test
        @DisplayName("Вертикальное выравнивание ячеек сохраняется после save/reload")
        void shouldPreserveCellVerticalAlignmentAfterReload() throws Exception {
            TableCellContent cell1 = new TableCellBuilder()
                    .add(new ParagraphBuilder()
                            .text("Cell 1")
                            .build())
                    .verticalAlignment(CellVerticalAlignment.TOP)
                    .build();

            TableCellContent cell2 = new TableCellBuilder()
                    .add(new ParagraphBuilder()
                            .text("Cell 2")
                            .build())
                    .verticalAlignment(CellVerticalAlignment.CENTER)
                    .build();

            TableCellContent cell3 = new TableCellBuilder()
                    .add(new ParagraphBuilder()
                            .text("Cell 3")
                            .build())
                    .verticalAlignment(CellVerticalAlignment.BOTTOM)
                    .build();

            TableContent table = new TableBuilder()
                    .add(new TableRowBuilder()
                            .add(cell1)
                            .add(cell2)
                            .add(cell3)
                            .build())
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            Tr resultRow = (Tr) XmlUtils.unwrap(resultTable.getContent().get(0));

            Tc resultCell1 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(0));
            Tc resultCell2 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(1));
            Tc resultCell3 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(2));

            assertNotNull(resultCell1.getTcPr());
            assertNotNull(resultCell1.getTcPr().getVAlign());
            assertEquals(
                    STVerticalJc.TOP,
                    resultCell1.getTcPr().getVAlign().getVal());

            assertNotNull(resultCell2.getTcPr());
            assertNotNull(resultCell2.getTcPr().getVAlign());
            assertEquals(
                    STVerticalJc.CENTER,
                    resultCell2.getTcPr().getVAlign().getVal());

            assertNotNull(resultCell3.getTcPr());
            assertNotNull(resultCell3.getTcPr().getVAlign());
            assertEquals(
                    STVerticalJc.BOTTOM,
                    resultCell3.getTcPr().getVAlign().getVal());
        }

        @Test
        @DisplayName("Горизонтальное выравнивание параграфов в ячейках сохраняется после save/reload")
        void shouldPreserveParagraphAlignmentInTableCellsAfterReload() throws Exception {
            TableCellContent cell1 = new TableCellBuilder()
                    .add(new ParagraphBuilder()
                            .text("Cell 1")
                            .alignment(ParagraphAlignment.LEFT)
                            .build())
                    .build();

            TableCellContent cell2 = new TableCellBuilder()
                    .add(new ParagraphBuilder()
                            .text("Cell 2")
                            .alignment(ParagraphAlignment.CENTER)
                            .build())
                    .build();

            TableCellContent cell3 = new TableCellBuilder()
                    .add(new ParagraphBuilder()
                            .text("Cell 3")
                            .alignment(ParagraphAlignment.RIGHT)
                            .build())
                    .build();

            TableCellContent cell4 = new TableCellBuilder()
                    .add(new ParagraphBuilder()
                            .text("Cell 4")
                            .alignment(ParagraphAlignment.JUSTIFY)
                            .build())
                    .build();

            TableContent table = new TableBuilder()
                    .add(new TableRowBuilder()
                            .add(cell1)
                            .add(cell2)
                            .add(cell3)
                            .add(cell4)
                            .build())
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            Tr resultRow = (Tr) XmlUtils.unwrap(resultTable.getContent().get(0));

            P paragraph1 = findFirstParagraph(resultRow, 0);
            P paragraph2 = findFirstParagraph(resultRow, 1);
            P paragraph3 = findFirstParagraph(resultRow, 2);
            P paragraph4 = findFirstParagraph(resultRow, 3);

            assertNotNull(paragraph1.getPPr());
            assertNotNull(paragraph1.getPPr().getJc());
            assertEquals(
                    JcEnumeration.LEFT,
                    paragraph1.getPPr().getJc().getVal());

            assertNotNull(paragraph2.getPPr());
            assertNotNull(paragraph2.getPPr().getJc());
            assertEquals(
                    JcEnumeration.CENTER,
                    paragraph2.getPPr().getJc().getVal());

            assertNotNull(paragraph3.getPPr());
            assertNotNull(paragraph3.getPPr().getJc());
            assertEquals(
                    JcEnumeration.RIGHT,
                    paragraph3.getPPr().getJc().getVal());

            assertNotNull(paragraph4.getPPr());
            assertNotNull(paragraph4.getPPr().getJc());
            assertEquals(
                    JcEnumeration.BOTH,
                    paragraph4.getPPr().getJc().getVal());
        }

        @Test
        @DisplayName("Отступы и интервалы параграфа в ячейке сохраняются после save/reload")
        void shouldPreserveParagraphSpacingAndIndentationAfterReload() throws Exception {
            ParagraphContent paragraph = new ParagraphBuilder()
                    .text("Cell 1")
                    .indentation(
                            BigInteger.valueOf(720),
                            BigInteger.valueOf(360),
                            BigInteger.valueOf(1440))
                    .spacing(
                            BigInteger.valueOf(120),
                            BigInteger.valueOf(240))
                    .build();

            TableContent table = new TableBuilder()
                    .add(new TableRowBuilder()
                            .add(new TableCellBuilder()
                                    .add(paragraph)
                                    .build())
                            .build())
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            Tr resultRow = (Tr) XmlUtils.unwrap(resultTable.getContent().get(0));

            P resultParagraph = findFirstParagraph(resultRow, 0);

            assertNotNull(resultParagraph.getPPr());

            // Ind
            assertNotNull(resultParagraph.getPPr().getInd());
            assertEquals(
                    BigInteger.valueOf(720),
                    resultParagraph.getPPr().getInd().getLeft());
            assertEquals(
                    BigInteger.valueOf(360),
                    resultParagraph.getPPr().getInd().getRight());
            assertEquals(
                    BigInteger.valueOf(1440),
                    resultParagraph.getPPr().getInd().getFirstLine());

            // Spacing
            assertNotNull(resultParagraph.getPPr().getSpacing());
            assertEquals(
                    BigInteger.valueOf(120),
                    resultParagraph.getPPr().getSpacing().getBefore());
            assertEquals(
                    BigInteger.valueOf(240),
                    resultParagraph.getPPr().getSpacing().getAfter());
        }

        @Test
        @DisplayName("Вложенная таблица сохраняется после save/reload")
        void shouldPreserveNestedTableAfterReload() throws Exception {
            TableContent innerTable = new TableBuilder()
                    .add(new TableRowBuilder()
                            .add(new TableCellBuilder()
                                    .add(new ParagraphBuilder()
                                            .text("Вложенная ячейка 1")
                                            .build())
                                    .build())
                            .add(new TableCellBuilder()
                                    .add(new ParagraphBuilder()
                                            .text("Вложенная ячейка 2")
                                            .build())
                                    .build())
                            .build())
                    .build();

            TableContent outerTable = new TableBuilder()
                    .add(new TableRowBuilder()
                            .add(new TableCellBuilder()
                                    .add(innerTable)
                                    .build())
                            .build())
                    .build();

            builder.content().add(outerTable);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            // Внешняя таблица: 1 строка, 1 ячейка
            Tbl outerResult = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            assertEquals(1, outerResult.getContent().size());

            Tr outerRow = (Tr) XmlUtils.unwrap(outerResult.getContent().get(0));
            assertEquals(1, outerRow.getContent().size());

            Tc outerCell = (Tc) XmlUtils.unwrap(outerRow.getContent().get(0));

            // Вложенная таблица внутри внешней ячейки
            Tbl innerResult = null;
            for (Object element : outerCell.getContent()) {
                Object unwrapped = XmlUtils.unwrap(element);
                if (unwrapped instanceof Tbl) {
                    innerResult = (Tbl) unwrapped;
                    break;
                }
            }
            assertNotNull(innerResult);

            // Внутренняя таблица: 1 строка, 2 ячейки
            Tr innerRow = (Tr) XmlUtils.unwrap(innerResult.getContent().get(0));
            assertEquals(2, innerRow.getContent().size());

            Tc innerCell1 = (Tc) XmlUtils.unwrap(innerRow.getContent().get(0));
            Tc innerCell2 = (Tc) XmlUtils.unwrap(innerRow.getContent().get(1));

            assertEquals("Вложенная ячейка 1", extractText(innerCell1));
            assertEquals("Вложенная ячейка 2", extractText(innerCell2));
        }

        @Test
        @DisplayName("Отступы ячейки сохраняются после save/reload")
        void shouldPreserveCellMarginsAfterReload() throws Exception {
            ParagraphContent paragraph1 = new ParagraphBuilder()
                    .text("Cell 1")
                    .build();

            ParagraphContent paragraph2 = new ParagraphBuilder()
                    .text("Cell 2")
                    .build();

            TableCellContent cell1 = new TableCellBuilder()
                    .add(paragraph1)
                    .margins(new CellMargins(
                            BigInteger.valueOf(100),
                            BigInteger.valueOf(200),
                            BigInteger.valueOf(300),
                            BigInteger.valueOf(400)))
                    .build();

            TableCellContent cell2 = new TableCellBuilder()
                    .add(paragraph2)
                    .margins(new CellMargins(
                            BigInteger.valueOf(150),
                            null,
                            null,
                            null))
                    .build();

            TableRowContent row = new TableRowBuilder()
                    .add(cell1)
                    .add(cell2)
                    .build();

            TableContent table = new TableBuilder()
                    .add(row)
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            Tr resultRow = (Tr) XmlUtils.unwrap(resultTable.getContent().get(0));
            Tc resultCell1 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(0));
            Tc resultCell2 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(1));

            // Первая ячейка: все четыре стороны
            TcMar tcMar1 = resultCell1.getTcPr().getTcMar();
            assertNotNull(tcMar1);

            assertEquals("dxa", tcMar1.getTop().getType());
            assertEquals(BigInteger.valueOf(100), tcMar1.getTop().getW());

            assertEquals("dxa", tcMar1.getRight().getType());
            assertEquals(BigInteger.valueOf(200), tcMar1.getRight().getW());

            assertEquals("dxa", tcMar1.getBottom().getType());
            assertEquals(BigInteger.valueOf(300), tcMar1.getBottom().getW());

            assertEquals("dxa", tcMar1.getLeft().getType());
            assertEquals(BigInteger.valueOf(400), tcMar1.getLeft().getW());

            // Вторая ячейка: только top
            TcMar tcMar2 = resultCell2.getTcPr().getTcMar();
            assertNotNull(tcMar2);

            assertEquals("dxa", tcMar2.getTop().getType());
            assertEquals(BigInteger.valueOf(150), tcMar2.getTop().getW());

            assertNull(tcMar2.getRight());
            assertNull(tcMar2.getBottom());
            assertNull(tcMar2.getLeft());
        }

        @Test
        @DisplayName("Высота строки сохраняется после save/reload")
        void shouldPreserveRowHeightAfterReload() throws Exception {
            TableCellContent cell1 = new TableCellBuilder()
                    .add(new ParagraphBuilder().text("Row 1").build())
                    .build();
            TableRowContent row1 = new TableRowBuilder()
                    .add(cell1)
                    .height(new RowHeight(
                            BigInteger.valueOf(500), RowHeightRule.EXACT))
                    .build();

            TableCellContent cell2 = new TableCellBuilder()
                    .add(new ParagraphBuilder().text("Row 2").build())
                    .build();
            TableRowContent row2 = new TableRowBuilder()
                    .add(cell2)
                    .height(new RowHeight(
                            BigInteger.valueOf(600), RowHeightRule.AT_LEAST))
                    .build();

            TableCellContent cell3 = new TableCellBuilder()
                    .add(new ParagraphBuilder().text("Row 3").build())
                    .build();
            TableRowContent row3 = new TableRowBuilder()
                    .add(cell3)
                    .height(new RowHeight(
                            BigInteger.valueOf(700), RowHeightRule.AUTO))
                    .build();

            TableCellContent cell4 = new TableCellBuilder()
                    .add(new ParagraphBuilder().text("Row 4").build())
                    .build();
            TableRowContent row4 = new TableRowBuilder()
                    .add(cell4)
                    .build();

            TableContent table = new TableBuilder()
                    .add(row1)
                    .add(row2)
                    .add(row3)
                    .add(row4)
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            assertEquals(4, resultTable.getContent().size());

            // Строка 1: 500 twips, EXACT
            Tr r1 = (Tr) XmlUtils.unwrap(resultTable.getContent().get(0));
            CTHeight h1 = extractTrHeight(r1);
            assertNotNull(h1);
            assertEquals(BigInteger.valueOf(500), h1.getVal());
            assertEquals(STHeightRule.EXACT, h1.getHRule());

            // Строка 2: 600 twips, AT_LEAST
            Tr r2 = (Tr) XmlUtils.unwrap(resultTable.getContent().get(1));
            CTHeight h2 = extractTrHeight(r2);
            assertNotNull(h2);
            assertEquals(BigInteger.valueOf(600), h2.getVal());
            assertEquals(STHeightRule.AT_LEAST, h2.getHRule());

            // Строка 3: 700 twips, AUTO
            Tr r3 = (Tr) XmlUtils.unwrap(resultTable.getContent().get(2));
            CTHeight h3 = extractTrHeight(r3);
            assertNotNull(h3);
            assertEquals(BigInteger.valueOf(700), h3.getVal());
            assertEquals(STHeightRule.AUTO, h3.getHRule());

            // Строка 4: без высоты — trHeight отсутствует
            Tr r4 = (Tr) XmlUtils.unwrap(resultTable.getContent().get(3));
            assertNull(extractTrHeight(r4));
        }

        @Test
        @DisplayName("Свойства строк (repeatHeader, cantSplit, RowHeight) сохраняются после перезагрузки")
        void shouldPreserveRowPropertiesAfterReload() throws Exception {
            // Строка 1: repeatHeader=true, cantSplit=true, EXACT 500
            TableCellContent cell1 = new TableCellBuilder()
                    .add(new ParagraphBuilder().text("Row 1").build())
                    .build();
            TableRowContent row1 = new TableRowBuilder()
                    .add(cell1)
                    .repeatHeader(true)
                    .cantSplit(true)
                    .height(new RowHeight(
                            BigInteger.valueOf(500), RowHeightRule.EXACT))
                    .build();

            // Строка 2: repeatHeader=false, cantSplit=true, AT_LEAST 600
            TableCellContent cell2 = new TableCellBuilder()
                    .add(new ParagraphBuilder().text("Row 2").build())
                    .build();
            TableRowContent row2 = new TableRowBuilder()
                    .add(cell2)
                    .repeatHeader(false)
                    .cantSplit(true)
                    .height(new RowHeight(
                            BigInteger.valueOf(600), RowHeightRule.AT_LEAST))
                    .build();

            // Строка 3: repeatHeader не задан, cantSplit=false, высота не задана
            TableCellContent cell3 = new TableCellBuilder()
                    .add(new ParagraphBuilder().text("Row 3").build())
                    .build();
            TableRowContent row3 = new TableRowBuilder()
                    .add(cell3)
                    .cantSplit(false)
                    .build();

            TableContent table = new TableBuilder()
                    .add(row1)
                    .add(row2)
                    .add(row3)
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            assertEquals(3, resultTable.getContent().size());

            // Строка 1: tblHeader=true, cantSplit=true, 500 EXACT
            Tr r1 = (Tr) XmlUtils.unwrap(resultTable.getContent().get(0));
            assertEquals(Boolean.TRUE, extractTblHeader(r1));
            assertEquals(Boolean.TRUE, extractCantSplit(r1));
            CTHeight h1 = extractTrHeight(r1);
            assertNotNull(h1);
            assertEquals(BigInteger.valueOf(500), h1.getVal());
            assertEquals(STHeightRule.EXACT, h1.getHRule());

            // Строка 2: tblHeader=false, cantSplit=true, 600 AT_LEAST
            Tr r2 = (Tr) XmlUtils.unwrap(resultTable.getContent().get(1));
            assertEquals(Boolean.FALSE, extractTblHeader(r2));
            assertEquals(Boolean.TRUE, extractCantSplit(r2));
            CTHeight h2 = extractTrHeight(r2);
            assertNotNull(h2);
            assertEquals(BigInteger.valueOf(600), h2.getVal());
            assertEquals(STHeightRule.AT_LEAST, h2.getHRule());

            // Строка 3: tblHeader отсутствует, cantSplit=false, trHeight отсутствует
            Tr r3 = (Tr) XmlUtils.unwrap(resultTable.getContent().get(2));
            assertNull(extractTblHeader(r3));
            assertEquals(Boolean.FALSE, extractCantSplit(r3));
            assertNull(extractTrHeight(r3));
        }

        @Test
        @DisplayName("Цвет заливки ячеек сохраняется после save/reload")
        void shouldPreserveCellBackgroundColorAfterReload() throws Exception {
            TableCellContent cell1 = new TableCellBuilder()
                    .add(new ParagraphBuilder().text("Cell 1").build())
                    .backgroundColor("FF0000")
                    .build();

            TableCellContent cell2 = new TableCellBuilder()
                    .add(new ParagraphBuilder().text("Cell 2").build())
                    .backgroundColor("00FF00")
                    .build();

            TableCellContent cell3 = new TableCellBuilder()
                    .add(new ParagraphBuilder().text("Cell 3").build())
                    .backgroundColor("0000FF")
                    .build();

            TableCellContent cell4 = new TableCellBuilder()
                    .add(new ParagraphBuilder().text("Cell 4").build())
                    .build();

            TableContent table = new TableBuilder()
                    .add(new TableRowBuilder()
                            .add(cell1)
                            .add(cell2)
                            .add(cell3)
                            .add(cell4)
                            .build())
                    .build();

            builder.content().add(table);

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            context.getWordPackage().save(output);

            WordprocessingMLPackage reloaded =
                    WordprocessingMLPackage.load(
                            new ByteArrayInputStream(output.toByteArray()));

            List<Object> bodyContent = reloaded.getMainDocumentPart()
                    .getJaxbElement().getBody().getContent();

            Tbl resultTable = (Tbl) XmlUtils.unwrap(bodyContent.get(0));
            Tr resultRow = (Tr) XmlUtils.unwrap(resultTable.getContent().get(0));

            Tc resultCell1 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(0));
            Tc resultCell2 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(1));
            Tc resultCell3 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(2));
            Tc resultCell4 = (Tc) XmlUtils.unwrap(resultRow.getContent().get(3));

            // Ячейка 1: FF0000
            assertNotNull(resultCell1.getTcPr());
            assertNotNull(resultCell1.getTcPr().getShd());
            assertEquals("FF0000", resultCell1.getTcPr().getShd().getFill());

            // Ячейка 2: 00FF00
            assertNotNull(resultCell2.getTcPr());
            assertNotNull(resultCell2.getTcPr().getShd());
            assertEquals("00FF00", resultCell2.getTcPr().getShd().getFill());

            // Ячейка 3: 0000FF
            assertNotNull(resultCell3.getTcPr());
            assertNotNull(resultCell3.getTcPr().getShd());
            assertEquals("0000FF", resultCell3.getTcPr().getShd().getFill());

            // Ячейка 4: без backgroundColor — заливки нет
            if (resultCell4.getTcPr() != null) {
                assertNull(resultCell4.getTcPr().getShd());
            }
        }

        private Boolean extractTblHeader(Tr row) {
            TrPr trPr = row.getTrPr();
            if (trPr == null) {
                return null;
            }
            for (JAXBElement<?> element : trPr.getCnfStyleOrDivIdOrGridBefore()) {
                if ("tblHeader".equals(element.getName().getLocalPart())) {
                    return ((BooleanDefaultTrue) element.getValue()).isVal();
                }
            }
            return null;
        }

        private Boolean extractCantSplit(Tr row) {
            TrPr trPr = row.getTrPr();
            if (trPr == null) {
                return null;
            }
            for (JAXBElement<?> element : trPr.getCnfStyleOrDivIdOrGridBefore()) {
                if ("cantSplit".equals(element.getName().getLocalPart())) {
                    return ((BooleanDefaultTrue) element.getValue()).isVal();
                }
            }
            return null;
        }

        private CTHeight extractTrHeight(Tr row) {
            TrPr trPr = row.getTrPr();
            if (trPr == null) {
                return null;
            }
            for (JAXBElement<?> element : trPr.getCnfStyleOrDivIdOrGridBefore()) {
                if ("trHeight".equals(element.getName().getLocalPart())) {
                    return (CTHeight) element.getValue();
                }
            }
            return null;
        }

        private P findFirstParagraph(Tr row, int cellIndex) {
            Tc cell = (Tc) XmlUtils.unwrap(row.getContent().get(cellIndex));
            for (Object element : cell.getContent()) {
                Object p = XmlUtils.unwrap(element);
                if (p instanceof P) {
                    return (P) p;
                }
            }
            return null;
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private PageSettings pageSettings(
            Orientation orientation,
            double widthCm,
            double heightCm,
            double topCm,
            double bottomCm,
            double leftCm,
            double rightCm) {

        return new PageSettings(
                PageFormat.A4,
                orientation,
                new PageSizeSettings(PageFormat.A4, widthCm, heightCm),
                new ru.dev.docx4j_wrapper.settings.MarginSettings(
                        topCm, bottomCm, leftCm, rightCm, false),
                null, // gutter
                null, // headerFooter
                null, // border
                null  // verticalAlignment
        );
    }

    private Path saveDocument(String fileName) throws Exception {
        Files.createDirectories(OUTPUT_DIR);
        Path docxFile = OUTPUT_DIR.resolve(fileName);
        try (OutputStream out = Files.newOutputStream(docxFile)) {
            context.getWordPackage().save(out);
        }
        System.out.println("[DOCX saved] " + docxFile.toAbsolutePath());
        return docxFile;
    }

    private Body reload(Path docxFile) throws Exception {
        WordprocessingMLPackage reloadedPackage =
                WordprocessingMLPackage.load(docxFile.toFile());
        return DocumentFactory.from(reloadedPackage)
                .getMainDocumentPart()
                .getJaxbElement()
                .getBody();
    }

    /**
     * Находит индекс абзаца с указанным текстом.
     * Обрабатывает как прямые Text, так и JAXBElement-обёртки (после save/reload).
     * Возвращает -1, если не найден.
     */
    private int findParagraphIndex(List<Object> content, String text) {
        for (int i = 0; i < content.size(); i++) {
            Object element = content.get(i);
            if (element instanceof P) {
                P p = (P) element;
                for (Object child : p.getContent()) {
                    if (child instanceof R) {
                        R r = (R) child;
                        for (Object rChild : r.getContent()) {
                            Text t = extractText(rChild);
                            if (t != null && text.equals(t.getValue())) {
                                return i;
                            }
                        }
                    }
                }
            }
        }
        return -1;
    }

    /**
     * Извлекает весь текст из ячейки таблицы: обход абзацев, runs и Text-элементов.
     * Обрабатывает JAXBElement-обёртки (после save/reload).
     */
    private String extractText(Tc cell) {
        StringBuilder sb = new StringBuilder();
        for (Object child : cell.getContent()) {
            Object p = XmlUtils.unwrap(child);
            if (p instanceof P) {
                for (Object pChild : ((P) p).getContent()) {
                    Object r = XmlUtils.unwrap(pChild);
                    if (r instanceof R) {
                        for (Object rChild : ((R) r).getContent()) {
                            Text t = extractText(rChild);
                            if (t != null) {
                                sb.append(t.getValue());
                            }
                        }
                    }
                }
            }
        }
        return sb.toString();
    }

    /**
     * Извлекает Text из элемента (прямой Text или JAXBElement).
     */
    private Text extractText(Object element) {
        if (element instanceof Text) {
            return (Text) element;
        }
        if (element instanceof JAXBElement) {
            Object val = ((JAXBElement<?>) element).getValue();
            if (val instanceof Text) {
                return (Text) val;
            }
        }
        return null;
    }

    /**
     * Возвращает первый R абзаца или null.
     */
    private R findFirstRun(P paragraph) {
        for (Object element : paragraph.getContent()) {
            Object r = XmlUtils.unwrap(element);
            if (r instanceof R) {
                return (R) r;
            }
        }
        return null;
    }

    /**
     * Возвращает объект P с указанным текстом или null.
     */
    private P findParagraphByText(List<Object> content, String text) {
        int idx = findParagraphIndex(content, text);
        return idx >= 0 ? (P) content.get(idx) : null;
    }

    /**
     * Находит индекс последнего абзаца-разрыва секции (P с PPr/SectPr).
     * Возвращает -1, если не найден.
     */
    private int findSectionBreakIndex(List<Object> content) {
        for (int i = content.size() - 1; i >= 0; i--) {
            Object element = content.get(i);
            if (element instanceof P) {
                P p = (P) element;
                if (p.getPPr() != null && p.getPPr().getSectPr() != null) {
                    return i;
                }
            }
        }
        return -1;
    }
}
