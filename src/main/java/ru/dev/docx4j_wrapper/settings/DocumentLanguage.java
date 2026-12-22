package ru.dev.docx4j_wrapper.settings;

import java.util.Objects;

/**
 * Язык документа для проверки правописания ({@code w:lang}).
 *
 * <p>Язык задаётся BCP-47-тегом (например, {@code ru-RU}, {@code en-US})
 * и применяется к {@code w:docDefaults} в {@code styles.xml}: Word
 * использует его для проверки правописания всего документа, если run
 * или стиль не задают собственный язык.</p>
 *
 * <p>Поля {@code eastAsia} и {@code bidi} — необязательные:
 * {@code null} означает «не задано» — соответствующий атрибут
 * {@code w:lang} не изменяется.</p>
 */
public class DocumentLanguage {

    private final String val;
    private final String eastAsia;
    private final String bidi;

    /**
     * Создаёт язык документа только с основным тегом.
     *
     * @param val BCP-47-тег языка (например, {@code ru-RU});
     *        {@code null} или пустая строка запрещены
     */
    public DocumentLanguage(String val) {
        this(val, null, null);
    }

    /**
     * Создаёт язык документа с основным тегом и слотами восточноазиатского
     * и bidi-направлений.
     *
     * @param val BCP-47-тег языка; {@code null} или пустая строка запрещены
     * @param eastAsia тег для восточноазиатских письменностей;
     *        {@code null} = «не задано»
     * @param bidi тег для правописаний bidirectional;
     *        {@code null} = «не задано»
     */
    public DocumentLanguage(String val, String eastAsia, String bidi) {
        this.val = Objects.requireNonNull(val, "Language must not be null");

        if (val.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Language must not be empty");
        }

        this.eastAsia = eastAsia;
        this.bidi = bidi;
    }

    public String getVal() {
        return val;
    }

    public String getEastAsia() {
        return eastAsia;
    }

    public String getBidi() {
        return bidi;
    }
}