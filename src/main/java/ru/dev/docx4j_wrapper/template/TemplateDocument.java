package ru.dev.docx4j_wrapper.template;

import java.nio.file.Path;
import java.util.Objects;

import org.docx4j.openpackaging.exceptions.Docx4JException;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTextReplacer;

/**
 * Загруженный DOCX-шаблон с заменой текста.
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
 * мутирует документ на месте через {@link Docx4jTextReplacer} и
 * возвращает {@code this} для цепочек; повторный вызов применяет новый
 * набор замен к текущему состоянию документа.</p>
 */
public final class TemplateDocument {

    private final WordprocessingMLPackage wordPackage;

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
     * Применяет замены текста к документу.
     *
     * <p>Мутирует загруженный DOCX на месте и возвращает {@code this}.
     * Повторный вызов применяет новый набор замен к текущему состоянию
     * документа.</p>
     *
     * @param replacements замены; обязательны
     * @return этот же документ для цепочек
     * @throws NullPointerException  если {@code replacements} — {@code null}
     * @throws IllegalStateException если замена не удалась (исходная причина — в cause)
     */
    public TemplateDocument replace(TemplateReplacements replacements) {
        Objects.requireNonNull(replacements,
                "Replacements must not be null");
        try {
            new Docx4jTextReplacer(wordPackage, replacements).replace();
        } catch (RuntimeException e) {
            throw new IllegalStateException("Failed to replace placeholders", e);
        }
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