# Docx4jWrapper

Обёртка над [docx4j](https://plutext.docx4j.org/) для построения DOCX-документов
(WordprocessingML) через флюентный API **без прямого обращения к JAXB-объектам**
`org.docx4j.wml.*`.

**Архитектура в одном предложении:** пользователь собирает *модель* документа
(неизменяемые классы `content` + `settings`) через *билдеры* (`builder`),
а *адаптеры* (`adapter/docx4j`) превращают модель в JAXB-объекты docx4j и вставляют
их в `WordprocessingMLPackage`.

## Требования

| Параметр | Значение |
|---|---|
| Java | 21+ |
| Сборка | Maven 3.x |
| Зависимости | `org.docx4j:docx4j-JAXB-ReferenceImpl:17.3.5` (единственная runtime-зависимость) |

## Установка

### Из исходников

```bash
git clone <url-репозитория>
cd Docx4jWrapper
mvn package -DskipTests
```

Готовый jar: `target/docx4j-wrapper-0.0.1-SNAPSHOT.jar`

### Подключение к проекту

Maven:

```xml
<dependency>
    <groupId>ru.dev</groupId>
    <artifactId>docx4j-wrapper</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

## Примеры использования

### 1. Минимальный документ

```java
import ru.dev.docx4j_wrapper.core.DocumentFactory;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.builder.DocumentBuilder;
import ru.dev.docx4j_wrapper.builder.ContentBuilder;
import ru.dev.docx4j_wrapper.builder.ParagraphBuilder;
import java.io.File;

DocumentContext context = DocumentFactory.create();
DocumentBuilder builder = new DocumentBuilder(context);

builder.content()
        .add(new ParagraphBuilder().text("Привет, мир!").build())
        .add(new ParagraphBuilder().text("Второй абзац").build());

builder.apply();
context.getWordPackage().save(new File("output.docx"));
```

### 2. Абзац с форматированием текста

```java
ParagraphContent paragraph = new ParagraphBuilder()
        .text("Жирный курсив", new TextStyleBuilder()
                .bold(true).italic(true).fontSize(14).color("FF0000")
                .build())
        .alignment(ParagraphAlignment.CENTER)
        .keepNext(true)
        .build();
```

### 3. Колонтитулы (6 вариантов: FIRST/DEFAULT/EVEN × Header/Footer)

```java
DocumentContext context = DocumentFactory.create();
DocumentBuilder builder = new DocumentBuilder(context);

builder.section()
        .id("section-1")
        .pageSettings(pageSettings)
        .headerFooter(new HeaderFooterBuilder()
                .defaultHeader(new HeaderBuilder()
                        .add(new TableBuilder()
                                .borders(true)
                                .add(new TableRowBuilder()
                                        .add(new TableCellBuilder()
                                                .add(new ParagraphBuilder()
                                                        .text("Логотип").build())
                                                .build())
                                        .add(new TableCellBuilder()
                                                .add(new ParagraphBuilder()
                                                        .text("Раздел 1").build())
                                                .build())
                                        .build())
                                .build())
                        .build())
                .defaultFooter(new FooterBuilder()
                        .add(new ParagraphBuilder()
                                .text("Страница 1 из 10").build())
                        .build())
                .build())
        .apply();

context.getWordPackage().save(new File("output.docx"));
```

### 4. Параметры страницы и номера страниц

```java
// Компоновка страницы
PageSettings pageSettings = PageLayoutBuilder.create()
        .format(PageFormat.A4)
        .orientation(Orientation.LANDSCAPE)
        .margins(...)
        .gutter(0)
        .build();

// Нумерация страниц
PageNumberSettings pageNumberSettings = PageNumberBuilder.create()
        .enabled(true)
        .startFrom(1)
        .format(PageNumberFormat.DECIMAL)
        .position(PageNumberPosition.FOOTER_CENTER)
        .build();
```

### 5. Таблицы

Ширины задаются **процентами** (сумма колонок = 100) либо **абсолютно в см**.
Способы взаимоисключаются.

#### 5.1 Проценты (классический способ)

```java
new TableBuilder()
        .width(100.0)                                  // ширина таблицы, %
        .alignment(TableAlignment.CENTER)
        .borders(true)
        .column(30.0)                                  // ширины колонок, %, сумма = 100
        .column(70.0)
        .add(new TableRowBuilder()
                .heightCm(0.8, RowHeightRule.AT_LEAST) // высота строки, см
                .add(new TableCellBuilder()
                        .add(new ParagraphBuilder().text("Ячейка 1").build())
                        .backgroundColor("EEEEEE")
                        .build())
                .add(new TableCellBuilder()
                        .add(new ParagraphBuilder().text("Ячейка 2").build())
                        .build())
                .build())
        .build();
```

#### 5.2 Абсолютные ширины в сантиметрах

```java
// Таблица шириной 12 см с колонками 4 + 4 + 4 см.
// В документ уходит w:tblW type="dxa" и сетка w:gridCol в dxa.
TableContent table = new TableBuilder()
        .widthCm(12.0)
        .columnsCm(12.0, 4.0, 4.0, 4.0)   // total, затем ширины колонок (сумма = total)
        .borders(true)
        .add(new TableRowBuilder()
                .repeatHeader(true)        // заголовок повторять на новых страницах
                .add(cell("№"))
                .add(cell("Товар"))
                .add(cell("Цена, руб"))
                .build())
        .add(new TableRowBuilder()
                .heightCm(1.0, RowHeightRule.AT_LEAST)   // минимум 1 см, текст может вырастить строку
                .add(cell("1")).add(cell("Ноутбук")).add(cell("75 000"))
                .build())
        .build();

// Вспомогательный хелпер ячейки
private static TableCellContent cell(String text) {
    return new TableCellBuilder()
            .add(new ParagraphBuilder().text(text).build())
            .build();
}
```

Высоты строк:

```java
.heightCm(1.0, RowHeightRule.AT_LEAST)  // минимум 1 см (567 twips); строка может вырасти
.heightCm(2.0, RowHeightRule.EXACT)     // ровно 2 см независимо от содержимого
.height(new RowHeight(BigInteger.valueOf(567), RowHeightRule.AUTO)) // twips напрямую
```

Правила:
- `columnsCm(total, w1, w2, …)` — каждая ширина `> 0`, сумма обязана равняться
  `total` (внутренний допуск 0.001 см); ошибки — `IllegalArgumentException`;
- `width(%)` и `widthCm(см)` одновременно задать нельзя —
  `IllegalStateException` в `build()`;
- без `widthCm` поведение прежнее: `w:tblW type="pct"`, ширины колонок — проценты;
- 1 см = 567 twips (конвертация через `Docx4jUnitConverter.cmToDxa`).

Визуальный пример: `mvn test -Dtest=TableWidthVisualDemo` создаёт
`target/test-docs/table-width-cm-demo.docx` с таблицами обоих способов
и тремя вариантами высоты строк.

#### 5.3 Вертикальная позиция плавающей таблицы

```java
// Аналог VBA: .VerticalPosition = 660; .RelativeVerticalPosition = 1 (wdRelativeVerticalPositionPage)
TableContent table = new TableBuilder()
        .widthCm(10.0)
        .verticalPositionPt(660, RelativeVerticalPosition.PAGE)
        // → <w:tblpPr w:vertAnchor="page" w:tblpY="13200"/> (660 pt × 20 = 13200 twips)
        .add(new TableRowBuilder().add(cell("Таблица")).build())
        .build();
```

Точка привязки: `PAGE`, `MARGIN`, `TEXT` (`settings.enums.RelativeVerticalPosition`).
`w:tblpPr` делает таблицу плавающей; координата в пунктах, конвертация в twips —
в адаптере (`Docx4jUnitConverter.ptToDxa`).

#### 5.4 Объединение ячеек, отступы и вертикальное выравнивание

```java
import java.math.BigInteger;

// Заголовок на две колонки (w:gridSpan)
new TableCellBuilder()
        .add(new ParagraphBuilder().text("Итого").build())
        .columnSpan(2)                        // → w:gridSpan
        .backgroundColor("EEEEEE")
        .build();

// Вертикальное объединение: RESTART — начало, CONTINUE — продолжение
// (цепочки валидируются в TableBuilder.build())
new TableCellBuilder()
        .verticalMerge(CellVerticalMerge.RESTART)
        .verticalAlignment(CellVerticalAlignment.CENTER)
        .add(new ParagraphBuilder().text("Объединено по вертикали").build())
        .build();
// в следующей строке на той же позиции:
new TableCellBuilder()
        .verticalMerge(CellVerticalMerge.CONTINUE)
        .build();

// Индивидуальные отступы ячейки в twips (1/20 пункта): top, right, bottom, left
new TableCellBuilder()
        .margins(new CellMargins(
                BigInteger.valueOf(57),   // ~1 мм сверху
                BigInteger.valueOf(113),  // ~2 мм справа
                BigInteger.valueOf(57),
                BigInteger.valueOf(113)))
        .add(new ParagraphBuilder().text("С отступами").build())
        .build();
```

Вертикальное объединение `CONTINUE` обязано иметь «донора» `RESTART`/`CONTINUE`
в предыдущей строке с тем же `columnSpan`, иначе `IllegalStateException` в `build()`.

### 6. Изображения (inline и floating)

```java
// Inline-изображение в абзаце: размеры в EMU (914400 EMU = 1 дюйм)
new ParagraphBuilder()
        .addText("Текст перед ")
        .addImage(Path.of("logo.png"), 914400L, 914400L) // 2,54 × 2,54 см
        .addText(" текст после")
        .build();

// Inline-изображение с размерами в см — через ImageContentBuilder
// (в абзаце допускается только INLINE; FLOATING → IllegalArgumentException)
ImageContent inline = ImageContentBuilder.create()
        .data(Path.of("logo.png"))
        .widthCm(3).heightCm(3)             // есть также widthMm/widthInches/widthEmu
        .name("Логотип").altText("Логотип компании")
        .build();
new ParagraphBuilder().addImage(inline).build();

// FLOATING-изображение (обтекание) — размеры можно задавать в см
ImageContent floating = ImageContentBuilder.create()
        .data(Path.of("photo.png"))
        .widthCm(8).heightCm(6)
        .placement(ImagePlacement.FLOATING)
        .wrapType(WrapType.SQUARE)
        .build();
```

Размеры задаются в любой единице (`widthEmu`/`widthCm`/`widthMm`/`widthInches`,
аналогично для высоты); обе стороны обязательны, автопропорций нет.
Визуальный пример: `mvn test -Dtest=ImageContentIntegrationTest` создаёт
DOCX с inline, floating и смешанным расположением.

### 7. Списки (нумерованные / маркированные)

```java
NumberingDefinition definition = NumberingBuilder.create()
        .level(0)
            .numFormat(NumberingFormat.DECIMAL)
            .levelText("%1.")
            .start(1)
            .suffix(NumberSuffix.TAB)
        .build();

NumberingReference reference = new NumberingReference(definition, 0);

ParagraphContent item = new ParagraphBuilder()
        .text("Пункт списка")
        .numbering(reference)
        .build();
```

### 8. Именованные абзацные стили

```java
builder.addStyle(ParagraphStyleBuilder.create()
        .id("Heading1").name("Заголовок 1")
        .textStyle(new StyleBuilder().bold().fontSize(16).build())
        .build());
builder.validateStyles();

ParagraphContent p = new ParagraphBuilder()
        .text("Заголовок")
        .style("Heading1")
        .build();
```

### 9. Шаблон DOCX с заменой плейсхолдеров `{{key}}`

```java
TemplateDocument template = TemplateDocument.load(Path.of("template.docx"));
template.replace(new TemplateReplacements(Map.of(
        "name", "Иван Иванов",
        "date", "01.01.2025")));
template.save(Path.of("result.docx"));
```

Замену `Docx4jTextReplacer` выполняет во всех поддерживаемых контейнерах
документа:

- обычный текст абзацев, включая плейсхолдеры, разбитые между несколькими `w:r`;
- таблицы (включая вложенные);
- колонтитулы (Header/Footer всех шести позиций);
- сноски и концевые сноски (`w:footnotes`, `w:endnotes`);
- текст внутри гиперссылок (`w:hyperlink`);
- простые поля (`w:fldSimple`) и поля со `w:instrText`/`w:fldChar` (текст поля
  обрабатывается, команды полей не затрагиваются);
- структурные документы: `w:sdt` (run- и block-уровни);
- текстовые блоки DrawingML (`w:drawing`/`w:txbxContent`) и VML (`w:pict`),
  включая `mc:AlternateContent`.

#### Замены с форматированием

Значением может быть не только строка, но и `FormattedValue` — текст вместе
со стилем (`TextStyle`). Тогда заменённый текст принимает заданное
форматирование:

```java
template.replace(TemplateReplacements.ofFormatted(Map.of(
        "name", new FormattedValue("Иван Иванов",
                new TextStyleBuilder().bold(true).color("C00000").build()),
        "date", new FormattedValue("01.01.2025"))));
```

Плейсхолдер после замены может сохранять форматирование исходного `w:r`
(если явный стиль не задан).

Границы замены: плейсхолдер ищется по склеенному тексту сегмента; границы
предложений и разрывы run'ов учитываются; поле `PAGE` и другие команды полей
(«`PAGE`», `w:instrText`) из склейки исключаются.

Итоговый интеграционный тест — `FullIntegrationRoundTripTest` — строит один
DOCX со всеми контейнерами выше и проверяет полный цикл
save → reload → replace → результаты во всех контейнерах
(`target/test-docs/full-integration-roundtrip.docx`).

Не поддерживаются намеренно: комментарии (`CommentsPart`),
custom XML, AltChunk, диаграммы (`ChartsPart`), стили/нумерация, `w:smartTag`,
режим правок (`w:ins`/`w:del`).

### 10. Поиск, извлечение и перенос таблиц

```java
TableTransfer transfer = new TableTransfer(context);

List<TableSearchResult> found = transfer.find(
        new TableSearchCriteria(List.of("Заказы")));
TableData data = transfer.extract(found.get(0));
transfer.buildTable(data, new TableSettings(100.0, TableAlignment.CENTER, true));
transfer.append();                    // или transfer.insertAfter(result)
```

#### Импорт таблицы из одного документа в другой (упрощённый пример)

```java
// Документ-источник: сохранён как source.docx (таблица 3×10 с ценами)
DocumentContext source = DocumentFactory.from(loadPackage("source.docx"));
TableTransfer sourceTransfer = new TableTransfer(source);

// Найти таблицу по заголовку, извлечь данные
TableData data = sourceTransfer.extract(
        sourceTransfer.find(new TableSearchCriteria(List.of("Товар"))).get(0));

// Документ-приёмник: вставить таблицу в конец
DocumentContext target = DocumentFactory.create();
TableTransfer targetTransfer = new TableTransfer(target);
targetTransfer.buildTable(data, new TableSettings(100.0, TableAlignment.CENTER, true))
        .append();

target.getWordPackage().save(new File("target.docx"));
```

Полный пример с форматированием цен (добавление «₽» к третьей колонке)
см. `TableImportVisualDemo` в тестах.

### 11. Гиперссылки

```java
ParagraphContent p = new ParagraphBuilder()
        .text("Документация: ")
        .hyperlink("docx4j", URI.create("https://www.docx4java.org/docx4j/"),
                new TextStyleBuilder().color("0563C1").build())
        .build();
```

Ссылка — абсолютный http/https-адрес (`TargetMode="External"`); другой
схема не допускается (`IllegalArgumentException`). Плейсхолдер `{{key}}`
внутри гиперссылки заменяется механизмом шаблонов.

### 12. Разметка текста и специальные символы

#### 12.1 Декларативная разметка `textMarkup`

```java
new ParagraphBuilder()
        .textMarkup("{+b}Жирный{/b} и {+i}курсив{/i}")
        .addUnicode(0x2122)                       // ™
        .addSpecialCharacter(SpecialCharacter.EM_DASH)
        .build();
```

`textMarkup` разбирает строку с тегами форматирования (закрывающий тег —
`{/имя}`; теги вкладываются, стиль фрагмента — объединение всех открытых):

| Разметка | Значение |
|---|---|
| `{+b}…{/b}`, `{+i}`, `{+u}`, `{+s}` | жирный, курсив, подчёркнутый, зачёркнутый |
| `{+sub}…{/sub}`, `{+sup}…{/sup}` | нижний / верхний индекс |
| `{+color=RRGGBB}…{/color}` | цвет текста |
| `{+size=NN}…{/size}` | размер шрифта (пункты) |
| `{nbsp}`, `{nbhyph}`, `{mdash}`, `{ndash}`, `{ensp}`, `{emsp}`, `{thinsp}` | именованные спецсимволы |
| `{u+XXXX}` | символ по code point (1–6 HEX-цифр, `0x20–0x10FFFF`) |
| `{{` и `}}` | литеральные `{` и `}` |

Ошибки разметки (незакрытый/неизвестный тег, неверный цвет или размер,
невалидный HEX) — `IllegalArgumentException`.

#### 12.2 Именованные спецсимволы

```java
// Неразрывный дефис: слово не разрывается переносом
new ParagraphBuilder()
        .textMarkup("Кто{nbhyph}то — неразрывный дефис")
        .build();

// Или через enum, без разметки
new ParagraphBuilder()
        .addSpecialCharacter(SpecialCharacter.NON_BREAKING_HYPHEN)
        .build();
```

Доступные именованные символы (`SpecialCharacter`): `NON_BREAKING_SPACE`
(`{nbsp}`), `NON_BREAKING_HYPHEN` (`{nbhyph}`), `EM_DASH` (`{mdash}`),
`EN_DASH` (`{ndash}`), `EM_SPACE` (`{emsp}`), `EN_SPACE` (`{ensp}`),
`THIN_SPACE` (`{thinsp}`), а также ZWSP/ZWNJ/ZWJ и разделители строк
(последние три — только через `addSpecialCharacter`/`addUnicode`).

#### 12.3 Юникод-escape `{u+XXXX}`

Escape вставляет **любой** печатный символ Юникода — в том числе тот, которого
нет в `SpecialCharacter` (мягкий перенос, ZWSP) и тот, что лежит вне BMP:

```java
new ParagraphBuilder()
        .textMarkup("сло{u+00AD}во")        // мягкий перенос (U+00AD)
        .textMarkup("текст{u+200B}без пробела") // zero-width space (U+200B)
        .textMarkup("эмодзи {u+1F600}")     // символ вне BMP (суррогатная пара)
        .textMarkup("не{u+2011}разрывный")  // то же, что {nbhyph}
        .build();
```

Правила: префикс `u+` или `U+`, 1–6 шестнадцатеричных цифр, допустимый
диапазон `0x20–0x10FFFF` (управляющие символы и суррогаты отклоняются —
`IllegalArgumentException`). Именованные ключи остаются предпочтительным
путём для частых символов, `{u+…}` — escape для редких.

Витрина всех возможностей разметки: `mvn test -Dtest=TextMarkupShowcaseTest`
создаёт `target/test-docs/text-markup-showcase.docx`.

### 13. Номер страницы в потоке абзаца и межстрочный интервал

```java
new ParagraphBuilder()
        .text("Страница ")
        .addPageNumber()                          // поле PAGE
        .text(" из 10")
        .build();

new ParagraphBuilder()
        .text("Полуторный интервал")
        .lineSpacingMultiple(1.5)                 // или lineSpacingExact(pt),
        .build();                                 // lineSpacingAtLeast(pt)
```

### 14. Табуляторы абзаца (`w:tabs`)

Канонический способ оформить строку «текст ———— текст» с подчёркиванием
на всю ширину (подписи, «должность ———— ФИО»): **правый табулятор** на
позиции правого края текста + **подчёркнутый tab-run**. Word растягивает
область табуляции до позиции табулятора и подчёркивает её — линия
автоматически адаптируется к полям страницы и длине значений.

```java
// A4 (21 см) с полями по 2 см: ширина текстовой области = 21 − 2 − 2 = 17 см
new ParagraphBuilder()
        .tabStopCm(17.0, TabAlignment.RIGHT)   // правый табулятор; есть и tabStop(twips, …)
        .text("Начальник отдела")
        .addTab(new TextStyleBuilder().underline().build()) // подчёркнутый \t
        .text("Перкин В.В.")
        .build();
```

В DOCX это `w:pPr/w:tabs/w:tab` (`w:val="right"`, `w:pos` в twips) и run
`w:r` с `w:rPr` (`w:u`) и `w:tab`. Правила:

- позиция — в twips (`tabStop`) или см (`tabStopCm`), строго больше нуля
  (`IllegalArgumentException`);
- табуляторы задаются в порядке строгого возрастания позиций —
  иначе `IllegalArgumentException`;
- поддерживаются все выравнивания `TabAlignment`: `LEFT`, `CENTER`, `RIGHT`;
- `addTab()` без стиля — обычный символ табуляции без оформления.

Визуальный пример: `mvn test -Dtest=TabStopsRoundTripTest` создаёт
`target/test-docs/tab-stops.docx`.

### 15. Разрыв страницы

```java
new ParagraphBuilder()
        .text("Конец первой страницы")
        .addPageBreak()                          // w:br type="page"
        .text("Начало второй страницы")
        .build();
```

Разрыв — обычный элемент текстового потока абзаца (`PageBreakRun`):
порядок элементов сохраняется, разрыв работает также внутри ячеек таблиц
и колонтитулов. Новый секцию не создаёт и параметры страницы не меняет —
для смены настроек страницы на новой странице используйте разрыв секции
(`SectionBuilder.sectionBreak(SectionBreak.NEXT_PAGE)`).

Визуальный пример: `mvn test -Dtest=PageBreakRoundTripTest` создаёт
`target/test-docs/page-break.docx`.

### 16. Валидация макета

```java
List<SectionSettings> sections = builder.getSections();
ValidationResult result = new LayoutValidator().validate(
        sections, new ValidationSettings(ValidationMode.STRICT));
if (!result.isValid()) {
    result.getErrors().forEach(System.err::println);
}
```

### 17. Язык документа (правописание)

```java
DocumentContext context = DocumentFactory.create();
DocumentBuilder builder = new DocumentBuilder(context);

// Язык проверки правописания — BCP-47-тег; применяется к w:lang
// в docDefaults styles.xml и покрывает весь документ:
// абзацы, таблицы, колонтитулы
builder.language(new DocumentLanguage("ru-RU"));

builder.content()
        .add(new ParagraphBuilder().text("Текст на русском").build());

builder.apply();
context.getWordPackage().save(new File("output.docx"));
```

Без `language()` в `docDefaults` остаётся `en-US` (значение по умолчанию
из стилей docx4j), и Word проверяет русский текст по английскому словарю —
слова подчёркиваются красным. Язык можно задать явно и для другого языка:

```java
builder.language(new DocumentLanguage("en-US"));

// Полный вариант: основной тег + слоты восточноазиатского
// и bidi-направления (nullable = «не задано», не изменяются)
builder.language(new DocumentLanguage("ru-RU", "zh-CN", "ar-SA"));
```

Пустой или `null`-тег языка — `IllegalArgumentException` /
`NullPointerException` соответственно. Проверка языка в Word требует
установленных в Office средств проверки соответствующего языка.

## Тесты и разработка

```bash
mvn test                                        # все тесты
mvn test -Dtest=DemoDocumentTest                # демо-документ → target/test-docs/demo.docx
mvn test -Dtest=TextMarkupShowcaseTest          # витрина разметки → target/test-docs/text-markup-showcase.docx
mvn package -DskipTests                         # собрать jar
```

Round-trip-файлы тестов складываются в `target/test-docs/` для визуального
контроля в Word.

## Лицензия

Apache License 2.0 — см. [LICENSE](LICENSE).
