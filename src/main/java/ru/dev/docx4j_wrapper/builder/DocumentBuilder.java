package ru.dev.docx4j_wrapper.builder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jDocumentWiring;
import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jSectionApplier;
import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.settings.DocumentLanguage;
import ru.dev.docx4j_wrapper.settings.ParagraphStyle;
import ru.dev.docx4j_wrapper.settings.SectionSettings;
import ru.dev.docx4j_wrapper.settings.enums.StyleType;

/**
 * Флюентный билдер документа: секции, содержимое и реестр стилей.
 *
 * <p>Держит {@link DocumentContext}, список секций и стили
 * ({@code addStyle}/{@code validateStyles}). {@code apply()} валидирует
 * стили и регистрирует их в {@code styles.xml}.</p>
 */
public final class DocumentBuilder {

    private final DocumentContext context;
    private final Docx4jSectionApplier sectionApplier;
    // null, если билдеру передан кастомный sectionApplier
    private final Docx4jDocumentWiring wiring;
    private ContentBuilder contentBuilder;

    private final List<SectionSettings> sections = new ArrayList<>();
    private final Set<String> sectionIds = new HashSet<>();

    private final List<ParagraphStyle> styles = new ArrayList<>();
    private final Map<String, ParagraphStyle> stylesById = new LinkedHashMap<>();

    // null, если язык документа не задан — docDefaults остаётся без изменений
    private DocumentLanguage language;

    public DocumentBuilder(DocumentContext context) {
        this.context = Objects.requireNonNull(
                context, "DocumentContext must not be null");

        // Живой вид реестра стилей: стили, добавленные после создания
        // билдера, тоже попадут в проверку абзацев в теле и в колонтитулах.
        this.wiring = new Docx4jDocumentWiring(context, stylesById.keySet());
        this.sectionApplier = wiring.sectionApplier();
    }

    public DocumentBuilder(
            DocumentContext context,
            Docx4jSectionApplier sectionApplier) {

        this.context = Objects.requireNonNull(
                context, "DocumentContext must not be null");

        this.wiring = null;
        this.sectionApplier = Objects.requireNonNull(
                sectionApplier, "Docx4jSectionApplier must not be null");
    }

    public ContentBuilder content() {
        if (contentBuilder == null) {
            contentBuilder = wiring != null
                    ? new ContentBuilder(context, wiring.contentApplier())
                    : new ContentBuilder(context, stylesById.keySet());
        }
        return contentBuilder;
    }
    
    public SectionBuilder section() {
        return new SectionBuilder(this);
    }

    void addSection(SectionSettings settings) {

        Objects.requireNonNull(settings, "SectionSettings must not be null");

        String id = Objects.requireNonNull(
                settings.getId(), "Section id must not be null");

        if (id.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Section id must not be empty");
        }

        if (sectionIds.contains(id)) {
            throw new IllegalArgumentException(
                    "Section with id '" + id + "' already exists");
        }

        int expectedOrder = sections.size() + 1;

        if (settings.getOrder() != expectedOrder) {
            throw new IllegalArgumentException(
                    "Invalid section order. Expected: " + expectedOrder
                    + ", actual: " + settings.getOrder());
        }

        if (sections.isEmpty()) {
            sectionApplier.applyFirstSection(settings, context);
        } else {
            sectionApplier.addSection(settings, context);
        }

        sections.add(settings);
        sectionIds.add(id);
    }

    public DocumentContext getContext() {
        return context;
    }

    public List<SectionSettings> getSections() {
        return Collections.unmodifiableList(sections);
    }

    /**
     * Задаёт язык документа для проверки правописания ({@code w:lang}
     * в {@code docDefaults} {@code styles.xml}).
     *
     * <p>Язык применяется при {@link #apply()}; до применения в документ
     * не попадает. Если язык не задавать, {@code docDefaults} остаются
     * такими, как создал docx4j (по умолчанию {@code en-US}).</p>
     *
     * @param language описание языка; {@code null} запрещён
     * @return этот билдер (fluent-цепочка)
     */
    public DocumentBuilder language(DocumentLanguage language) {
        this.language = Objects.requireNonNull(
                language, "DocumentLanguage must not be null");
        return this;
    }

    /**
     * Возвращает заданный язык документа или {@code null}, если не задан.
     */
    public DocumentLanguage getLanguage() {
        return language;
    }

    /**
     * Регистрирует именованный стиль в контексте документа.
     *
     * <p>Стили можно регистрировать в любом порядке: ссылки {@code basedOn}
     * и циклы наследования проверяются позже, при применении документа
     * (см. {@link #validateStyles()}).
     *
     * @param style описание стиля; {@code null} запрещён
     * @return этот билдер (fluent-цепочка)
     * @throws IllegalArgumentException если {@code style == null} или
     *         стиль с таким {@code id} уже зарегистрирован
     */
    public DocumentBuilder addStyle(ParagraphStyle style) {

        Objects.requireNonNull(style, "ParagraphStyle must not be null");

        if (stylesById.containsKey(style.getId())) {
            throw new IllegalArgumentException(
                    "Style with id '" + style.getId() + "' already exists");
        }

        styles.add(style);
        stylesById.put(style.getId(), style);
        return this;
    }

    /**
     * Возвращает зарегистрированные стили в порядке регистрации.
     */
    public List<ParagraphStyle> getStyles() {
        return Collections.unmodifiableList(styles);
    }

    /**
     * Проверяет целостность реестра стилей: тип стиля, existence и
     * отсутствие циклов в цепочках {@code basedOn}.
     *
     * <p>Вызывается перед применением документа; не вызывается при
     * {@link #addStyle(ParagraphStyle)}, чтобы стили можно было
     * регистрировать в любом порядке.
     *
     * @throws IllegalStateException если тип стиля не {@code PARAGRAPH},
     *         {@code basedOn} ссылается на незарегистрированный стиль или
     *         обнаружен цикл наследования (включая самоссылку)
     */
    public void validateStyles() {

        for (ParagraphStyle style : styles) {

            if (style.getStyleType() != StyleType.PARAGRAPH) {
                throw new IllegalStateException(
                        "Unsupported style type " + style.getStyleType()
                        + " for style id '" + style.getId() + "'");
            }
        }

        for (ParagraphStyle style : styles) {
            validateBasedOnChain(style);
        }
    }

    /**
     * Применяет документ к контексту: проверяет реестр стилей,
     * применяет язык документа (если задан), регистрирует стили
     * в {@code styles.xml}.
     *
     * <p>Содержимое применяется ранее, через {@link #content()},
     * поэтому порядок этапов такой: валидация → язык → регистрация стилей.
     * Ссылки абзацев на стили ({@code w:pStyle}) проставляются
     * при применении содержимого по живому виду реестра.</p>
     *
     * @throws IllegalStateException если реестр стилей некорректен
     */
    public void apply() {
        validateStyles();

        if (language != null) {
            new ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jLanguageApplier()
                    .apply(language, context);
        }

        new ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jStyleRegistryApplier()
                .applyStyles(styles, context);
    }

    private void validateBasedOnChain(ParagraphStyle style) {
        Set<String> visited = new HashSet<>();
        ParagraphStyle current = style;

        while (current != null) {
            if (!visited.add(current.getId())) {
                throw new IllegalStateException(
                        "Circular style inheritance detected at style id '"
                        + current.getId() + "'");
            }

            String basedOn = current.getBasedOn();
            if (basedOn == null) {
                return;
            }

            ParagraphStyle parent = stylesById.get(basedOn);
            if (parent == null) {
                throw new IllegalStateException(
                        "Style id '" + current.getId()
                        + "' references unregistered basedOn style '"
                        + basedOn + "'");
            }

            current = parent;
        }
    }
}
