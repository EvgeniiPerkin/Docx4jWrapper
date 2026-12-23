package ru.dev.docx4j_wrapper.builder;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jUnitConverter;
import ru.dev.docx4j_wrapper.content.ImageContent;
import ru.dev.docx4j_wrapper.content.InlineImage;
import ru.dev.docx4j_wrapper.content.HyperlinkContent;
import ru.dev.docx4j_wrapper.content.PageBreakRun;
import ru.dev.docx4j_wrapper.content.PageNumberRun;
import ru.dev.docx4j_wrapper.content.ParagraphContent;
import ru.dev.docx4j_wrapper.content.ParagraphContentElement;
import ru.dev.docx4j_wrapper.content.TabRun;
import ru.dev.docx4j_wrapper.content.TextRun;
import ru.dev.docx4j_wrapper.content.markup.TextMarkupParser;
import ru.dev.docx4j_wrapper.settings.LineSpacing;
import ru.dev.docx4j_wrapper.settings.NumberingReference;
import ru.dev.docx4j_wrapper.settings.ParagraphSettings;
import ru.dev.docx4j_wrapper.settings.TabStop;
import ru.dev.docx4j_wrapper.settings.TextStyle;
import ru.dev.docx4j_wrapper.settings.enums.ImagePlacement;
import ru.dev.docx4j_wrapper.settings.enums.ParagraphAlignment;
import ru.dev.docx4j_wrapper.settings.enums.SpecialCharacter;
import ru.dev.docx4j_wrapper.settings.enums.TabAlignment;

/*
    Пример использования:
    ParagraphContent paragraph = new ParagraphBuilder()
        .alignment(ParagraphAlignment.CENTER)
        .spacing(BigInteger.ZERO, BigInteger.valueOf(200))
        .text("Обычный текст ")
        .text(
            "жирный текст",
            new StyleBuilder()
                .fontSize(14)
                .bold()
                .build()
        )
        .text(
            " курсивный текст",
            new StyleBuilder()
                .italic()
                .color("0000FF")
                .build()
        )
        .build();
*/
/**
 * Флюентный билдер абзаца {@code ParagraphContent}.
 *
 * <p>Текст и стили, изображения, поля номера страницы, гиперссылки,
 * разметка {@code textMarkup}, табуляторы ({@code tabStop}/{@code addTab}),
 * выравнивание, отступы, интервалы,
 * keepNext и ссылки на нумерацию/стили.</p>
 */
public final class ParagraphBuilder {

    private final List<ParagraphContentElement> elements = new ArrayList<>();

    private ParagraphAlignment alignment;
    private BigInteger leftIndent;
    private BigInteger rightIndent;
    private BigInteger firstLineIndent;
    private BigInteger spacingBefore;
    private BigInteger spacingAfter;
    private Boolean keepNext;
    private NumberingReference numbering;
    private String styleId;
    private LineSpacing lineSpacing;
    private final List<TabStop> tabStops = new ArrayList<>();

    /**
     * Добавляет текст без индивидуального форматирования.
     */
    public ParagraphBuilder text(String text) {
        return text(text, null);
    }

    /**
     * Добавляет текст с индивидуальным форматированием.
     */
    public ParagraphBuilder text(String text, TextStyle style) {
        elements.add(new TextRun(
                Objects.requireNonNull(text, "Text must not be null"),
                style));

        return this;
    }

    /**
     * Добавляет текстовый фрагмент в общую последовательность элементов.
     *
     * <p>Алиас {@link #text(String)} для явного добавления в упорядоченный
     * список элементов абзаца.</p>
     */
    public ParagraphBuilder addText(String text) {
        return addText(text, null);
    }

    /**
     * Добавляет форматированный текстовый фрагмент в общую последовательность.
     */
    public ParagraphBuilder addText(String text, TextStyle style) {
        return text(text, style);
    }

    /**
     * Добавляет символ с указанным Unicode code point.
     *
     * <p>Символ добавляется отдельным {@link TextRun} без индивидуального
     * форматирования. Корректно работает с символами вне BMP (например,
     * U+1F600): строка создаётся через {@link Character#toChars(int)},
     * приведение к {@code char} не используется.</p>
     *
     * @throws IllegalArgumentException если {@code codePoint} некорректен:
     *         вне диапазона 0–0x10FFFF или попадает на суррогатную зону
     *         U+D800–U+DFFF
     */
    public ParagraphBuilder addUnicode(int codePoint) {
        if (!Character.isValidCodePoint(codePoint)
                || Character.isSurrogate((char) codePoint)) {
            throw new IllegalArgumentException(
                    "Invalid code point: 0x"
                            + Integer.toHexString(codePoint)
                            + " (surrogates U+D800–U+DFFF are not allowed)");
        }

        return text(new String(Character.toChars(codePoint)));
    }

    /**
     * Добавляет специальный символ Word (тире, неразрывный пробел и т.п.).
     *
     * <p>Делегирует в {@link #addUnicode(int)} — единый путь добавления
     * Unicode-символов с общей проверкой входных данных.</p>
     *
     * @param character специальный символ; {@code null} — ошибка
     */
    public ParagraphBuilder addSpecialCharacter(SpecialCharacter character) {
        Objects.requireNonNull(character, "SpecialCharacter must not be null");
        return addUnicode(character.getCodePoint());
    }

    /**
     * Добавляет текстовые фрагменты с декларативной разметкой.
     *
     * <p>Строка с разметкой разбирается {@link TextMarkupParser} и
     * добавляется в общую последовательность элементов абзаца как
     * отдельные {@link TextRun} (без объединения соседних фрагментов).
     * Поведение {@link #text(String)} и {@link #addText(String)} не
     * затрагивается.</p>
     *
     * <p>Пример: {@code "Обычный {+b}жирный{/b} текст"} — три фрагмента.
     * Синонимы разметки см. в Javadoc {@link TextMarkupParser}.</p>
     *
     * @param markup строка с разметкой; {@code null} — ошибка
     * @throws IllegalArgumentException при ошибках разметки (см.
     *         {@link TextMarkupParser#parse(String)})
     */
    public ParagraphBuilder textMarkup(String markup) {
        for (TextRun run : new TextMarkupParser().parse(markup)) {
            text(run.getText(), run.getStyle());
        }
        return this;
    }

    /**
     * Добавляет inline-изображение в общую последовательность элементов.
     */
    public ParagraphBuilder addImage(InlineImage image) {
        elements.add(Objects.requireNonNull(image, "Image must not be null"));
        return this;
    }

    /**
     * Добавляет изображение из самостоятельного блока документа.
     *
     * <p>Принимается только {@link ImagePlacement#INLINE}: плавающее
     * изображение не является элементом текстового потока абзаца.</p>
     *
     * @throws IllegalArgumentException если {@code placement} — FLOATING
     */
    public ParagraphBuilder addImage(ImageContent image) {
        Objects.requireNonNull(image, "Image must not be null");

        if (image.getPlacement() != ImagePlacement.INLINE) {
            throw new IllegalArgumentException(
                    "Only INLINE placement is allowed inside a paragraph");
        }

        elements.add(new InlineImage(
                image.getData(), image.getName(), image.getAltText(),
                image.getWidthEmu(), image.getHeightEmu()));
        return this;
    }

    /**
     * Добавляет inline-изображение из бинарных данных.
     *
     * @param widthEmu  ширина в EMU (914400 EMU = 1 дюйм); должна быть положительной
     * @param heightEmu высота в EMU; должна быть положительной
     */
    public ParagraphBuilder addImage(
            byte[] data, long widthEmu, long heightEmu) {

        elements.add(new InlineImage(data, null, null, widthEmu, heightEmu));
        return this;
    }

    /**
     * Добавляет inline-изображение из потока.
     *
     * <p>Поток читается полностью, но не закрывается: ответственность
     * закрытия остаётся у вызывающего кода.</p>
     *
     * @throws IllegalArgumentException если данные не читаются или пустые
     */
    public ParagraphBuilder addImage(
            InputStream inputStream, long widthEmu, long heightEmu) {

        Objects.requireNonNull(inputStream, "InputStream must not be null");

        byte[] data;
        try {
            data = inputStream.readAllBytes();
        } catch (IOException e) {
            throw new IllegalArgumentException(
                    "Failed to read image data from InputStream", e);
        }

        return addImage(data, widthEmu, heightEmu);
    }

    /**
     * Добавляет inline-изображение из файла.
     *
     * <p>Файл читается сразу при вызове; ресурсы закрываются
     * автоматически ({@link Files#readAllBytes(Path)}).</p>
     *
     * @throws IllegalArgumentException если файл не существует или не читается
     */
    public ParagraphBuilder addImage(
            Path path, long widthEmu, long heightEmu) {

        Objects.requireNonNull(path, "Path must not be null");

        byte[] data;
        try {
            data = Files.readAllBytes(path);
        } catch (IOException e) {
            throw new IllegalArgumentException(
                    "Failed to read image file: " + path, e);
        }

        return addImage(data, widthEmu, heightEmu);
    }

    /**
     * Добавляет в общую последовательность элементов поле номера страницы.
     *
     * <p>При применении создаётся поле {@code PAGE}: отображаемое значение
     * вычисляется текстовым процессором для каждой страницы отдельно.</p>
     */
    public ParagraphBuilder addPageNumber() {
        return addPageNumber(null);
    }

    /**
     * Добавляет поле номера страницы с индивидуальным форматированием.
     *
     * @param style форматирование текста поля; {@code null} — «не задано»
     */
    public ParagraphBuilder addPageNumber(TextStyle style) {
        elements.add(new PageNumberRun(style));
        return this;
    }

    /**
     * Добавляет разрыв страницы в общую последовательность элементов.
     *
     * <p>При применении создаётся run {@code w:r} с элементом
     * {@code w:br type="page"}: содержимое после разрыва
     * отображается на следующей странице. Разрыв не создаёт новую
     * секцию (см. {@link ru.dev.docx4j_wrapper.settings.enums.SectionBreak}).</p>
     */
    public ParagraphBuilder addPageBreak() {
        elements.add(new PageBreakRun());
        return this;
    }

    /**
     * Добавляет гиперссылку на внешний сайт без индивидуального
     * форматирования.
     *
     * @param text отображаемый текст ссылки; пустая строка допустима
     * @param uri  абсолютный http/https-адрес
     */
    public ParagraphBuilder hyperlink(String text, URI uri) {
        return hyperlink(text, uri, null);
    }

    /**
     * Добавляет гиперссылку на внешний сайт с индивидуальным
     * форматированием.
     *
     * <p>Ссылка добавляется в общую последовательность элементов
     * абзаца: порядок относительно {@link #text(String)},
     * {@link #addImage(InlineImage)} и других элементов сохраняется.</p>
     *
     * @param text  отображаемый текст ссылки; пустая строка допустима
     * @param uri   абсолютный http/https-адрес
     * @param style форматирование текста ссылки; {@code null} — «не задано»
     * @throws IllegalArgumentException если {@code uri} некорректен
     *         (см. {@link HyperlinkContent})
     */
    public ParagraphBuilder hyperlink(
            String text, URI uri, TextStyle style) {

        elements.add(new HyperlinkContent(text, uri, style));
        return this;
    }

    /**
     * Добавляет run с символом табуляции ({@code w:r > w:tab}) в общую
     * последовательность элементов абзаца.
     *
     * <p>Позиция сдвига задаётся табуляторами абзаца
     * ({@link #tabStop(BigInteger, TabAlignment)}); без табуляторов
     * символ табуляции сдвигает текст к позициям по умолчанию
     * (наследуемым из стиля).</p>
     */
    public ParagraphBuilder addTab() {
        return addTab(null);
    }

    /**
     * Добавляет run с символом табуляции и индивидуальным
     * форматированием.
     *
     * <p>Подчёркнутый tab-run (например, {@code underline(true)})
     * даёт сплошную подчёркнутую линию до табулятора — канонический
     * способ оформить строку «текст ———— текст» на всю ширину.</p>
     *
     * @param style форматирование run'а; {@code null} — «не задано»
     */
    public ParagraphBuilder addTab(TextStyle style) {
        elements.add(new TabRun(style));
        return this;
    }

    /**
     * Добавляет табулятор абзаца ({@code w:tabs/w:tab}).
     *
     * <p>Позиция задаётся в twips (1/20 пункта) — расстояние от
     * левого края текстовой области абзаца. Табуляторы обязаны
     * задаваться в порядке строгого возрастания позиций.</p>
     *
     * @throws IllegalArgumentException если позиция не больше нуля
     *         (см. {@link TabStop}) или нарушен порядок возрастания
     */
    public ParagraphBuilder tabStop(BigInteger positionTwips, TabAlignment alignment) {
        TabStop tabStop = new TabStop(positionTwips, alignment);

        if (!tabStops.isEmpty()
                && tabStops.get(tabStops.size() - 1)
                        .getPosition().compareTo(tabStop.getPosition()) >= 0) {
            throw new IllegalArgumentException(
                    "Tab stop positions must be in strictly increasing order");
        }

        tabStops.add(tabStop);
        return this;
    }

    /**
     * Добавляет табулятор абзаца с позицией в сантиметрах
     * (конвертация в twips через
     * {@code Docx4jUnitConverter.cmToDxa}).
     *
     * @throws IllegalArgumentException если позиция не больше нуля
     *         или нарушен порядок возрастания
     */
    public ParagraphBuilder tabStopCm(double positionCm, TabAlignment alignment) {
        return tabStop(BigInteger.valueOf(Docx4jUnitConverter.cmToDxa(positionCm)),
                alignment);
    }

    public ParagraphBuilder alignment(ParagraphAlignment alignment) {
        this.alignment = Objects.requireNonNull(
                alignment, "Alignment must not be null");
        return this;
    }

    /**
     * Значения задаются в twips (1/20 пункта).
     */
    public ParagraphBuilder indentation(
            BigInteger left,
            BigInteger right,
            BigInteger firstLine) {

        this.leftIndent = left;
        this.rightIndent = right;
        this.firstLineIndent = firstLine;

        return this;
    }

    /**
     * Значения задаются в twips.
     */
    public ParagraphBuilder spacing(
            BigInteger before,
            BigInteger after) {

        this.spacingBefore = before;
        this.spacingAfter = after;

        return this;
    }

    /**
     * Устанавливает межстрочный интервал.
     *
     * @param lineSpacing межстрочный интервал;
     *                    {@code null} — сбросить настройку (наследовать по умолчанию)
     * @return этот билдер
     */
    public ParagraphBuilder lineSpacing(LineSpacing lineSpacing) {
        this.lineSpacing = lineSpacing;
        return this;
    }

    /**
     * Устанавливает кратность стандартного межстрочного интервала
     * (правило {@code auto}): 1.0, 1.15, 1.5, 2.0 и т.п.
     */
    public ParagraphBuilder lineSpacingMultiple(double factor) {
        return lineSpacing(LineSpacing.multiple(factor));
    }

    /**
     * Устанавливает точную высоту строки (правило {@code exact}),
     * в пунктах (конвертация в twips через
     * {@code Docx4jUnitConverter.ptToDxa}).
     */
    public ParagraphBuilder lineSpacingExact(double pt) {
        return lineSpacing(LineSpacing.exact(
                BigInteger.valueOf(Docx4jUnitConverter.ptToDxa(pt))));
    }

    /**
     * Устанавливает минимальную высоту строки (правило {@code atLeast}),
     * в пунктах (конвертация в twips через
     * {@code Docx4jUnitConverter.ptToDxa}).
     */
    public ParagraphBuilder lineSpacingAtLeast(double pt) {
        return lineSpacing(LineSpacing.atLeast(
                BigInteger.valueOf(Docx4jUnitConverter.ptToDxa(pt))));
    }

    public ParagraphBuilder keepNext(boolean value) {
        this.keepNext = value;
        return this;
    }

    /**
     * Устанавливает ссылку на нумерацию списка.
     *
     * @param numbering ссылка на нумерацию; {@code null} — без нумерации
     * @return этот билдер
     */
    public ParagraphBuilder numbering(NumberingReference numbering) {
        this.numbering = numbering;
        return this;
    }

    /**
     * Устанавливает ссылку на именованный стиль абзаца.
     *
     * @param styleId идентификатор стиля в реестре документа;
     *                {@code null} — стиль не задан
     * @return этот билдер
     */
    public ParagraphBuilder style(String styleId) {
        this.styleId = styleId;
        return this;
    }

    /**
     * Создаёт независимую модель абзаца.
     */
    public ParagraphContent build() {
        ParagraphSettings settings = new ParagraphSettings(
            alignment,
            leftIndent,
            rightIndent,
            firstLineIndent,
            spacingBefore,
            spacingAfter,
            keepNext,
            numbering,
            styleId,
            lineSpacing,
            tabStops.isEmpty() ? null : List.copyOf(tabStops)
        );

        return ParagraphContent.of(elements, settings);
    }
}
