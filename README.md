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
        .add(new ParagraphBuilder().text("Второй абзац").build())
        .apply();

builder.apply();
context.getWordPackage().save(new File("output.docx"));
```

### 2. Абзац с форматированием текста

```java
ParagraphContent paragraph = new ParagraphBuilder()
        .text("Жирный курсив", new TextStyle()
                .bold(true).italic(true).fontSize(14).color("FF0000"))
        .alignment(ParagraphAlignment.CENTER)
        .indentation(...)
        .spacing(...)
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
        .position(PageNumberPosition.BOTTOM_CENTER)
        .build();
```

### 5. Таблицы

```java
new TableBuilder()
        .width(100.0)                                  // ширина в %
        .alignment(TableAlignment.CENTER)
        .borders(true)
        .columnWidth(50.0)
        .add(new TableRowBuilder()
                .height(...)
                .add(new TableCellBuilder()
                        .text("Ячейка 1")
                        .backgroundColor("EEEEEE")
                        .verticalMerge(CellVerticalMerge.RESTART)
                        .build())
                .add(new TableCellBuilder()
                        .text("Ячейка 2")
                        .verticalMerge(CellVerticalMerge.CONTINUE)
                        .build())
                .build())
        .build();
```

### 6. Изображения (inline и floating)

```java
// Inline-изображение в абзаце
new ParagraphBuilder()
        .addText("Текст перед ")
        .addImage(Files.readAllBytes(Path.of("logo.png")), 5, 5) // см × см
        .addText(" текст после")
        .build();

// FLOATING-изображение (обтекание)
ImageContent floating = ImageContentBuilder.create()
        .data(Path.of("photo.png"))
        .widthCm(8).heightCm(6)
        .placement(ImagePlacement.FLOATING)
        .wrapType(WrapType.SQUARE)
        .build();
```

### 7. Списки (нумерованные / маркированные)

```java
NumberingDefinition definition = NumberingBuilder.create()
        .level(1)
            .numFormat(NumberingFormat.DECIMAL)
            .levelText("%1.")
            .start(1)
        .build();

ParagraphContent item = new ParagraphBuilder()
        .text("Пункт списка")
        .numbering(new NumberingReference(definition.getId()))
        .build();
```

### 8. Именованные абзацные стили

```java
builder.addStyle(new ParagraphStyleBuilder()
        .id("Heading1").name("Заголовок 1")
        .bold(true).fontSize(16)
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

Поддерживаются плейсхолдеры, разбитые между несколькими `w:r`, таблицы
(включая вложенные), колонтитулы. Поля Word не затрагиваются.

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

### 11. Валидация макета

```java
LayoutValidator validator = new LayoutValidator(context);
ValidationResult result = validator.validate();  // STRICT / LENIENT
```

## Тесты и разработка

```bash
mvn test                                        # все тесты
mvn test -Dtest=DemoDocumentTest                # демо-документ → target/test-docs/demo.docx
mvn package -DskipTests                         # собрать jar
```

Round-trip-файлы тестов складываются в `target/test-docs/` для визуального
контроля в Word.

## Лицензия

Apache License 2.0 — см. [LICENSE](LICENSE).
