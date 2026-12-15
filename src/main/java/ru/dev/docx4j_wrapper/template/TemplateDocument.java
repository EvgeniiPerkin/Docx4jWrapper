package ru.dev.docx4j_wrapper.template;

import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

import org.docx4j.openpackaging.exceptions.Docx4JException;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;

/**
 * Загруженный DOCX-шаблон с набором замен текста.
 *
 * <p>Публичный контракт сценария «открыть шаблон → заменить участки
 * текста → сохранить»:</p>
 *
 * <pre>{@code
 * TemplateDocument document = TemplateDocument.load(Path.of("template.docx"));
 * document.replace(new TemplateReplacements(Map.of("client", "ООО Ромашка")))
 *         .save(Path.of("result.docx"));
 * }</pre>
 *
 * <p>Загруженный {@link WordprocessingMLPackage} хранится внутри и не
 * раскрывается в публичном API. {@link #replace(TemplateReplacements)}
 * на текущем этапе только сохраняет переданные замены (алгоритм замены
 * текста будет подключён позднее) и возвращает {@code this} для цепочек.
 * Документ при замене не мутируется.</p>
 */
public final class TemplateDocument {

    private final WordprocessingMLPackage wordPackage;
    private TemplateReplacements replacements = new TemplateReplacements(Map.of());
    // Поле replacements будет использовано Docx4jTextReplacer на следующем шаге.

    private TemplateDocument(WordprocessingMLPackage wordPackage) {
        this.wordPackage = wordPackage;
    }

    /**
     * Загружает DOCX-шаблон из файла.
     *
     * @param path путь к файлу .docx; обязателен
     * @return загруженный шаблон
     * @throws NullPointerException     если {@code path} — {@code null}
     * @throws IllegalStateException    если файл не удалось прочитать или
     *         распарсить (исходная причина — в cause)
     */
    public static TemplateDocument load(Path path) {
        Objects.requireNonNull(path, "Path must not be null");

        try {
            WordprocessingMLPackage pkg =
                    WordprocessingMLPackage.load(path.toFile());
            return new TemplateDocument(pkg);
        } catch (Docx4JException e) {
            throw new IllegalStateException(
                    "Failed to load DOCX template: " + path, e);
        }
    }

    /**
     * Задаёт замены текста для документа.
     *
     * <p>На текущем этапе замены только сохраняются и будут применены
     * при подключении replacer'а; сам документ не изменяется.</p>
     *
     * @param replacements замены; обязательны
     * @return этот же документ для цепочек
     * @throws NullPointerException если {@code replacements} — {@code null}
     */
    public TemplateDocument replace(TemplateReplacements replacements) {
        Objects.requireNonNull(replacements,
                "Replacements must not be null");
        this.replacements = replacements;
        return this;
    }

    /**
     * Сохраняет документ в файл.
     *
     * @param path путь для сохранения; обязателен
     * @throws NullPointerException     если {@code path} — {@code null}
     * @throws IllegalStateException    если сохранить не удалось
     *         (исходная причина — в cause)
     */
    public void save(Path path) {
        Objects.requireNonNull(path, "Path must not be null");

        try {
            wordPackage.save(path.toFile());
        } catch (Docx4JException e) {
            throw new IllegalStateException(
                    "Failed to save DOCX template: " + path, e);
        }
    }
}