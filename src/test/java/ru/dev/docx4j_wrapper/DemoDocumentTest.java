package ru.dev.docx4j_wrapper;

import java.io.FileOutputStream;
import java.math.BigInteger;
import java.nio.file.Path;

import org.docx4j.wml.BooleanDefaultTrue;
import org.docx4j.wml.HpsMeasure;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.RPr;
import org.docx4j.wml.Text;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.FooterBuilder;
import ru.dev.docx4j_wrapper.builder.HeaderBuilder;
import ru.dev.docx4j_wrapper.builder.HeaderFooterBuilder;
import ru.dev.docx4j_wrapper.builder.ImageContentBuilder;
import ru.dev.docx4j_wrapper.builder.NumberingBuilder;
import ru.dev.docx4j_wrapper.builder.PageNumberBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphStyleBuilder;
import ru.dev.docx4j_wrapper.builder.StyleBuilder;
import ru.dev.docx4j_wrapper.builder.TableBuilder;
import ru.dev.docx4j_wrapper.builder.TableCellBuilder;
import ru.dev.docx4j_wrapper.builder.TableRowBuilder;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.settings.BorderSettings;
import ru.dev.docx4j_wrapper.settings.BorderSize;
import ru.dev.docx4j_wrapper.settings.CellMargins;
import ru.dev.docx4j_wrapper.settings.GutterSettings;
import ru.dev.docx4j_wrapper.settings.HeaderFooterSettings;
import ru.dev.docx4j_wrapper.settings.MarginSettings;
import ru.dev.docx4j_wrapper.settings.NumberingDefinition;
import ru.dev.docx4j_wrapper.settings.NumberingReference;
import ru.dev.docx4j_wrapper.settings.PageNumberSettings;
import ru.dev.docx4j_wrapper.settings.PageSettings;
import ru.dev.docx4j_wrapper.settings.PageSizeSettings;
import ru.dev.docx4j_wrapper.settings.RowHeight;
import ru.dev.docx4j_wrapper.settings.TableBorders;
import ru.dev.docx4j_wrapper.settings.TableCellSpacing;
import ru.dev.docx4j_wrapper.settings.TableIndent;
import ru.dev.docx4j_wrapper.settings.enums.BorderDisplay;
import ru.dev.docx4j_wrapper.settings.enums.BorderStyle;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalAlignment;
import ru.dev.docx4j_wrapper.settings.enums.CellVerticalMerge;
import ru.dev.docx4j_wrapper.settings.enums.GutterPosition;
import ru.dev.docx4j_wrapper.settings.enums.NumberSuffix;
import ru.dev.docx4j_wrapper.settings.enums.NumberingFormat;
import ru.dev.docx4j_wrapper.settings.enums.Orientation;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberFormat;
import ru.dev.docx4j_wrapper.settings.enums.PageNumberPosition;
import ru.dev.docx4j_wrapper.settings.enums.PageFormat;
import ru.dev.docx4j_wrapper.settings.enums.ImagePlacement;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;
import ru.dev.docx4j_wrapper.settings.enums.RowHeightRule;
import ru.dev.docx4j_wrapper.settings.enums.SectionBreak;
import ru.dev.docx4j_wrapper.settings.enums.TableAlignment;
import ru.dev.docx4j_wrapper.settings.enums.VerticalAlignment;
import ru.dev.docx4j_wrapper.settings.enums.WrapType;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Генерирует демонстрационный документ, показывающий все возможности
 * обёртки: именованные абзацные стили, стили текста, выравнивание,
 * отступы, нумерованные и маркированные списки, таблицы (границы,
 * объединение ячеек, заливка, отступы), изображения (inline и floating),
 * номера страниц, колонтитулы, секции с разными настройками страницы.
 *
 * Файл сохраняется в target/test-docs/demo.docx для визуального
 * просмотра в Word.
 */
class DemoDocumentTest {

    @TempDir
    Path tempDir;

    private DocumentBuilder builder;

    @Test
    void generateDemoDocument() throws Exception {
        DocumentContext context = DocumentFactory.create();
        builder = new DocumentBuilder(context);

        // ===== Именованные абзацные стили (реестр документа) =====
        // Стиль "DemoBody" — базовый; "DemoQuote" наследуется от него (basedOn).
        builder.addStyle(ParagraphStyleBuilder.create()
            .id("DemoBody")
            .name("Demo Body")
            .spacing(twips(120), twips(120))
            .textStyle(new StyleBuilder().fontSize(12).build())
            .build());

        builder.addStyle(ParagraphStyleBuilder.create()
            .id("DemoQuote")
            .name("Demo Quote")
            .basedOn("DemoBody")
            .indentation(twips(567), twips(567), null)
            .textStyle(new StyleBuilder().italic().color("595959").build())
            .build());

        builder.addStyle(ParagraphStyleBuilder.create()
            .id("DemoCentered")
            .name("Demo Centered")
            .alignment(ParagraphAlignment.CENTER)
            .keepNext(true)
            .textStyle(new StyleBuilder().bold().fontSize(13).color("1F4E79").build())
            .build());

        // ===== Секция 1: A4 книжная, поля 2 см, красная рамка,
        // колонтитулы и номер страницы внизу по центру =====
        builder.section()
            .id("section-1")
            .name("Основная секция")
            .sectionBreak(SectionBreak.NEXT_PAGE)
            .pageSettings(pageSettings(
                PageFormat.A4, Orientation.PORTRAIT, 21.0, 29.7,
                2.0, 2.0, 2.0, 2.0,
                true, 12, "FF0000", BorderStyle.SINGLE, 24,
                PageNumberBuilder.create()
                    .enabled(true)
                    .startFrom(1)
                    .format(PageNumberFormat.DECIMAL)
                    .position(PageNumberPosition.FOOTER_CENTER)
                    .build()))
            .headerFooter(new HeaderFooterBuilder()
                .defaultHeader(new HeaderBuilder()
                    .add(new ParagraphBuilder()
                        .alignment(ParagraphAlignment.RIGHT)
                        .text("Docx4jWrapper — демонстрация", style(9).italic().color("808080").build())
                        .build())
                    .build())
                .defaultFooter(new FooterBuilder()
                    .add(new ParagraphBuilder()
                        .alignment(ParagraphAlignment.CENTER)
                        .text("Страница ")
                        .build())
                    .build())
                .build())
            .apply();

        // Заголовок документа
        builder.content().add(new ParagraphBuilder()
            .alignment(ParagraphAlignment.CENTER)
            .spacing(twips(240), twips(120))
            .text("Docx4jWrapper", style(28).bold().color("1F4E79").build())
            .build());

        builder.content().add(new ParagraphBuilder()
            .alignment(ParagraphAlignment.CENTER)
            .spacing(twips(0), twips(360))
            .text("Демонстрация возможностей", style(14).italic().color("808080").build())
            .build());

        // ===== 1. Стили текста =====
        heading("1. Стили текста");

        builder.content().add(new ParagraphBuilder()
            .text("Обычный текст, ")
            .text("жирный", new StyleBuilder().bold().build())
            .text(", ")
            .text("курсивный", new StyleBuilder().italic().build())
            .text(", ")
            .text("подчёркнутый", new StyleBuilder().underline().build())
            .text(", ")
            .text("красный", new StyleBuilder().color("FF0000").build())
            .text(", ")
            .text("синий", new StyleBuilder().color("0000FF").build())
            .text(", ")
            .text("24 пт", style(24).build())
            .text(".")
            .build());

        builder.content().add(new ParagraphBuilder()
            .text("Шрифт: ")
            .text("Courier New", new StyleBuilder().fontName("Courier New").build())
            .text(" — fontName(\"Courier New\")")
            .build());

        // ===== 2. Выравнивание абзацев =====
        heading("2. Выравнивание абзацев");

        builder.content().add(new ParagraphBuilder()
            .alignment(ParagraphAlignment.LEFT)
            .text("LEFT — выравнивание по левому краю")
            .build());

        builder.content().add(new ParagraphBuilder()
            .alignment(ParagraphAlignment.CENTER)
            .text("CENTER — выравнивание по центру")
            .build());

        builder.content().add(new ParagraphBuilder()
            .alignment(ParagraphAlignment.RIGHT)
            .text("RIGHT — выравнивание по правому краю")
            .build());

        builder.content().add(new ParagraphBuilder()
            .alignment(ParagraphAlignment.JUSTIFY)
            .text("JUSTIFY — выравнивание по ширине: текст растягивается на всю ширину страницы, заполняя пространство между словами, а последняя строка остаётся по левому краю.")
            .build());

        // ===== 3. Отступы и интервалы =====
        heading("3. Отступы и интервалы");

        builder.content().add(new ParagraphBuilder()
            .indentation(twips(567), twips(0), twips(283))
            .spacing(twips(240), twips(120))
            .text("Абзац с левым отступом 1 см, отступом первой строки 0.5 см и интервалами: 12 пт сверху, 6 пт снизу.")
            .build());

        // ===== 4. Именованные абзацные стили =====
        heading("4. Именованные абзацные стили (ParagraphStyleBuilder)");

        subheading("4.1. Стиль DemoBody (регистрация через DocumentBuilder.addStyle)");

        builder.content().add(new ParagraphBuilder()
            .style("DemoBody")
            .text("Абзац со стилем DemoBody: базовый стиль из styles.xml с интервалами 6 пт и размером шрифта 12 пт.")
            .build());

        subheading("4.2. Стиль DemoQuote, наследуемый от DemoBody (basedOn)");

        builder.content().add(new ParagraphBuilder()
            .style("DemoQuote")
            .text("Абзац со стилем DemoQuote: наследует DemoBody (basedOn), добавляет отступы слева и справа 1 см, курсив и серый цвет.")
            .build());

        subheading("4.3. Стиль DemoCentered (выравнивание и keepNext из стиля)");

        builder.content().add(new ParagraphBuilder()
            .style("DemoCentered")
            .text("DemoCentered — жирный стиль по центру с keepNext")
            .build());

        builder.content().add(new ParagraphBuilder()
            .text("Следующий абзац не привязан к стилю — он виден в контексте действия DemoCentered.")
            .build());

        // ===== 5. Списки =====
        heading("5. Нумерованные и маркированные списки (NumberingBuilder)");

        subheading("5.1. Нумерованный список (decimal, многоуровневый) и маркированный (bullet)");

        NumberingDefinition numbered = NumberingBuilder.create()
            .level(0)
                .numFormat(NumberingFormat.DECIMAL)
                .levelText("%1.")
                .start(1)
                .suffix(NumberSuffix.SPACE)
                .numberPosition(twips(720))
                .textIndent(twips(1080))
            .level(1)
                .numFormat(NumberingFormat.LOWER_LETTER)
                .levelText("%2.")
                .start(1)
                .suffix(NumberSuffix.SPACE)
                .numberPosition(twips(1440))
                .textIndent(twips(1800))
            .build();

        builder.content().add(new ParagraphBuilder()
            .numbering(new NumberingReference(numbered, 0))
            .text("Первый уровень: пункт 1")
            .build());
        builder.content().add(new ParagraphBuilder()
            .numbering(new NumberingReference(numbered, 0))
            .text("Первый уровень: пункт 2")
            .build());
        builder.content().add(new ParagraphBuilder()
            .numbering(new NumberingReference(numbered, 1))
            .text("Второй уровень: подпункт a")
            .build());
        builder.content().add(new ParagraphBuilder()
            .numbering(new NumberingReference(numbered, 1))
            .text("Второй уровень: подпункт b")
            .build());
        builder.content().add(new ParagraphBuilder()
            .numbering(new NumberingReference(numbered, 0))
            .text("Первый уровень: пункт 3")
            .build());

        NumberingDefinition bulleted = NumberingBuilder.create()
            .level(0)
                .numFormat(NumberingFormat.BULLET)
                .levelText("\u2022")
                .start(1)
                .suffix(NumberSuffix.SPACE)
                .numberPosition(twips(720))
                .textIndent(twips(1080))
            .build();

        builder.content().add(new ParagraphBuilder()
            .numbering(new NumberingReference(bulleted, 0))
            .text("Маркированный пункт 1")
            .build());
        builder.content().add(new ParagraphBuilder()
            .numbering(new NumberingReference(bulleted, 0))
            .text("Маркированный пункт 2")
            .build());
        builder.content().add(new ParagraphBuilder()
            .numbering(new NumberingReference(bulleted, 0))
            .text("Маркированный пункт 3")
            .build());

        // ===== 6. Таблицы =====
        heading("6. Таблицы");

        // 6.1. Базовая таблица
        subheading("6.1. Базовая таблица: границы, ширина колонок, заголовочная строка (repeatHeader, cantSplit, высота строки, заливка)");

        TableBuilder table1 = new TableBuilder()
            .width(100)
            .alignment(TableAlignment.CENTER)
            .borders(true)
            .column(25)
            .column(45)
            .column(30);

        table1.add(new TableRowBuilder()
            .add(cell("Колонка A", true, "D9E2F3"))
            .add(cell("Колонка B", true, "D9E2F3"))
            .add(cell("Колонка C", true, "D9E2F3"))
            .height(new RowHeight(twips(400), RowHeightRule.AT_LEAST))
            .repeatHeader(true)
            .cantSplit(true)
            .build());

        table1.add(new TableRowBuilder()
            .add(cell("1", false, null))
            .add(cell("Данные в колонке B", false, null))
            .add(cell("100", false, null))
            .build());

        table1.add(new TableRowBuilder()
            .add(cell("2", false, null))
            .add(cell("Данные в колонке B", false, null))
            .add(cell("200", false, null))
            .build());

        table1.add(new TableRowBuilder()
            .add(cell("3", false, null))
            .add(cell("Данные в колонке B", false, null))
            .add(cell("300", false, null))
            .build());

        builder.content().add(table1.build());

        // 6.2. Объединение ячеек
        subheading("6.2. Объединение ячеек: columnSpan, verticalMerge, заливка, вертикальное выравнивание, отступы ячеек");

        TableBuilder table2 = new TableBuilder()
            .width(100)
            .borders(true)
            .column(25)
            .column(50)
            .column(25);

        table2.add(new TableRowBuilder()
            .add(new TableCellBuilder()
                .add(paragraph("Горизонтальное объединение (columnSpan = 2)", true))
                .columnSpan(2)
                .backgroundColor("FFF2CC")
                .verticalAlignment(CellVerticalAlignment.CENTER)
                .margins(new CellMargins(twips(120), twips(120), twips(120), twips(120)))
                .build())
            .add(cell("A", false, null))
            .build());

        table2.add(new TableRowBuilder()
            .add(new TableCellBuilder()
                .add(paragraph("Вертикальное объединение (verticalMerge)", true))
                .verticalMerge(CellVerticalMerge.RESTART)
                .backgroundColor("E2EFDA")
                .verticalAlignment(CellVerticalAlignment.CENTER)
                .build())
            .add(cell("B1", false, null))
            .add(cell("C1", false, null))
            .build());

        table2.add(new TableRowBuilder()
            .add(new TableCellBuilder()
                .verticalMerge(CellVerticalMerge.CONTINUE)
                .build())
            .add(cell("B2", false, null))
            .add(cell("C2", false, null))
            .build());

        builder.content().add(table2.build());

        // 6.3. Кастомные границы, отступ таблицы, межклеточные интервалы
        subheading("6.3. Кастомные границы (только горизонтальные), отступ таблицы, межклеточные интервалы");

        TableBuilder table3 = new TableBuilder()
            .width(90)
            .alignment(TableAlignment.LEFT)
            .borders(false)
            .tableBorders(new TableBorders(
                true,  // top
                true,  // bottom
                false, // left
                false, // right
                true,  // insideH
                false  // insideV
            ))
            .borderSize(new BorderSize(1.5, 1.5, 1.5, 1.5, 1.5, 1.5))
            .indent(new TableIndent(twips(500)))
            .cellSpacing(new TableCellSpacing(twips(100)))
            .column(50)
            .column(50);

        table3.add(new TableRowBuilder()
            .add(cell("Клетка 1", false, null))
            .add(cell("Клетка 2", false, null))
            .build());

        table3.add(new TableRowBuilder()
            .add(cell("Клетка 3", false, null))
            .add(cell("Клетка 4", false, null))
            .build());

        builder.content().add(table3.build());

        // ===== 7. Изображения =====
        heading("7. Изображения");

        subheading("7.1. Inline-изображение (PNG, 3\" × 2.25\")");

        builder.content().add(ImageContentBuilder.create()
            .data(Path.of("src/test/resources/images/test.png"))
            .name("test.png")
            .widthEmu(2743200L)
            .heightEmu(2057400L)
            .build());

        subheading("7.2. Плавающее изображение (JPG, 2\" × 1.5\") с обтеканием текстом (TextWrap.SQUARE)");

        builder.content().add(ImageContentBuilder.create()
            .data(Path.of("src/test/resources/images/test.jpg"))
            .name("test.jpg")
            .widthEmu(1828800L)
            .heightEmu(1371600L)
            .placement(ImagePlacement.FLOATING)
            .horizontalPositionEmu(0L)
            .verticalPositionEmu(0L)
            .wrapType(WrapType.SQUARE)
            .build());

        // Текст, обтекающий плавающее изображение
        builder.content().add(new ParagraphBuilder()
            .text("Этот текст обтекает плавающее изображение слева. Изображение закреплено в левом верхнем углу страницы (relativeFrom=\"page\"), а тип обтекания — SQUARE — позволяет тексту течь по обе стороны от него.")
            .build());

        // ===== Секция 2: A4 альбомная, поля 1 см, синяя пунктирная рамка,
        // номер страницы римскими цифрами сверху справа, независимая нумерация =====
        builder.section()
            .id("section-2")
            .name("Альбомная секция")
            .sectionBreak(SectionBreak.NEXT_PAGE)
            .pageSettings(pageSettings(
                PageFormat.A4, Orientation.LANDSCAPE, 29.7, 21.0,
                1.0, 1.0, 1.0, 1.0,
                true, 12, "0000FF", BorderStyle.DASHED, 24,
                PageNumberBuilder.create()
                    .enabled(true)
                    .startFrom(1)
                    .format(PageNumberFormat.UPPER_ROMAN)
                    .position(PageNumberPosition.HEADER_RIGHT)
                    .build()))
            .headerFooter(new HeaderFooterBuilder()
                .defaultHeader(new HeaderBuilder()
                    .add(new ParagraphBuilder()
                        .alignment(ParagraphAlignment.RIGHT)
                        .text("Секция 2 — альбомная")
                        .build())
                    .build())
                .defaultFooter(new FooterBuilder()
                    .add(new ParagraphBuilder()
                        .alignment(ParagraphAlignment.LEFT)
                        .text("Нумерация римскими цифрами, независимая от первой секции")
                        .build())
                    .build())
                .build())
            .apply();

        // ContentBuilder добавляет контент только в первую секцию
        // (перед последним разделительным абзацем), поэтому для последней
        // секции контент добавляется напрямую через docx4j API.
        context.getMainDocumentPart().getContent().add(simpleParagraph(
            "Секция 2 — альбомная ориентация (A4 Landscape), поля 1 см, синяя пунктирная рамка страницы.",
            14, true));

        // ===== Секция 3: A5 книжная, поля 3 см, зелёная двойная рамка =====
        builder.section()
            .id("section-3")
            .name("Секция A5")
            .sectionBreak(SectionBreak.NEXT_PAGE)
            .pageSettings(pageSettings(
                PageFormat.A5, Orientation.PORTRAIT, 14.8, 21.0,
                3.0, 3.0, 3.0, 3.0,
                true, 16, "008000", BorderStyle.DOUBLE, 24,
                null))
            .apply();

        context.getMainDocumentPart().getContent().add(simpleParagraph(
            "Секция 3 — формат A5, поля 3 см, зелёная двойная рамка страницы.",
            14, true));

        // ===== Применение документа: валидация и регистрация стилей =====
        // Без этого вызова styles.xml не содержит определённых стилей,
        // и ссылки w:pStyle в абзацах пункта 4 игнорируются Word.
        builder.apply();

        // ===== Сохранение =====
        Path docxFile = tempDir.resolve("demo.docx");
        try (FileOutputStream out = new FileOutputStream(docxFile.toFile())) {
            context.getWordPackage().save(out);
        }

        // Копия в target/test-docs для визуального просмотра
        Path targetDir = Path.of("target", "test-docs");
        java.nio.file.Files.createDirectories(targetDir);
        java.nio.file.Files.copy(
            docxFile,
            targetDir.resolve("demo.docx"),
            java.nio.file.StandardCopyOption.REPLACE_EXISTING);

        assertTrue(docxFile.toFile().length() > 0);
    }

    // ===== Вспомогательные методы =====

    private PageSettings pageSettings(
            PageFormat format,
            Orientation orientation,
            double widthCm,
            double heightCm,
            double marginTop,
            double marginBottom,
            double marginLeft,
            double marginRight,
            boolean borderEnabled,
            int borderSize,
            String borderColor,
            BorderStyle borderStyle,
            int borderSpace,
            PageNumberSettings pageNumber) {

        return new PageSettings(
            format,
            orientation,
            new PageSizeSettings(format, widthCm, heightCm),
            new MarginSettings(marginTop, marginBottom, marginLeft, marginRight, false),
            new GutterSettings(0, GutterPosition.LEFT),
            new HeaderFooterSettings(1.25, 1.25, false, false),
            new BorderSettings(
                borderEnabled, borderSize, borderColor, borderStyle,
                borderSpace, BorderDisplay.ALL_PAGES,
                true, true, true, true),
            VerticalAlignment.TOP,
            pageNumber);
    }

    private void heading(String text) {
        builderContent().add(new ParagraphBuilder()
            .keepNext(true)
            .spacing(twips(240), twips(120))
            .text(text, style(14).bold().color("1F4E79").build())
            .build());
    }

    private void subheading(String text) {
        builderContent().add(new ParagraphBuilder()
            .keepNext(true)
            .spacing(twips(120), twips(60))
            .text(text, style(11).bold().build())
            .build());
    }

    private ru.dev.docx4j_wrapper.builder.ContentBuilder builderContent() {
        return builder.content();
    }

    private StyleBuilder style(double fontSize) {
        return new StyleBuilder().fontSize(fontSize);
    }

    private BigInteger twips(long value) {
        return BigInteger.valueOf(value);
    }

    private ru.dev.docx4j_wrapper.content.ParagraphContent paragraph(String text, boolean bold) {
        return new ParagraphBuilder()
            .text(text, bold ? new StyleBuilder().bold().build() : null)
            .build();
    }

    private ru.dev.docx4j_wrapper.content.TableCellContent cell(
            String text,
            boolean bold,
            String backgroundColor) {

        TableCellBuilder cellBuilder = new TableCellBuilder()
            .add(paragraph(text, bold))
            .verticalAlignment(CellVerticalAlignment.CENTER);

        if (backgroundColor != null) {
            cellBuilder.backgroundColor(backgroundColor);
        }

        return cellBuilder.build();
    }

    /**
     * Простой абзац через docx4j API — для секций, в которые
     * ContentBuilder не может добавить контент.
     */
    private P simpleParagraph(String text, int fontSizePt, boolean bold) {
        ObjectFactory factory = org.docx4j.jaxb.Context.getWmlObjectFactory();

        P p = factory.createP();
        R r = factory.createR();
        RPr rPr = factory.createRPr();

        HpsMeasure sz = factory.createHpsMeasure();
        sz.setVal(BigInteger.valueOf(fontSizePt * 2));
        rPr.setSz(sz);

        if (bold) {
            BooleanDefaultTrue b = factory.createBooleanDefaultTrue();
            b.setVal(true);
            rPr.setB(b);
        }

        r.setRPr(rPr);

        Text t = factory.createText();
        t.setValue(text);
        t.setSpace("preserve");
        r.getContent().add(t);
        p.getContent().add(r);

        return p;
    }
}
