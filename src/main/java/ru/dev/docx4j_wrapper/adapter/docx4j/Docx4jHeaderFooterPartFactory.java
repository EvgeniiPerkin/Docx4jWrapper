package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.Objects;
import java.util.Set;

import org.docx4j.jaxb.Context;
import org.docx4j.openpackaging.exceptions.InvalidFormatException;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.PartName;
import org.docx4j.openpackaging.parts.WordprocessingML.FooterPart;
import org.docx4j.openpackaging.parts.WordprocessingML.HeaderPart;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.relationships.Relationship;
import org.docx4j.wml.FooterReference;
import org.docx4j.wml.Ftr;
import org.docx4j.wml.Hdr;
import org.docx4j.wml.HdrFtrRef;
import org.docx4j.wml.HeaderReference;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.SectPr;

/**
 * Фабрика частей колонтитулов и подвалов.
 *
 * <p>Отвечает за инфраструктурную часть работы с частями:
 * создание {@code HeaderPart}/{@code FooterPart}, назначение уникальных
 * {@code PartName}, регистрацию частей в пакете, создание relationship
 * и добавление {@code HeaderReference}/{@code FooterReference} в {@code SectPr}.</p>
 *
 * <p>Логика обработки содержимого ({@code HeaderFooterContent}),
 * выбора FIRST/DEFAULT/EVEN и установки {@code titlePg}/{@code evenAndOddHeaders}
 * остаётся в {@link Docx4jHeaderFooterApplier}.</p>
 */
final class Docx4jHeaderFooterPartFactory {

    static final String HEADER_PART_PREFIX = "/word/header";
    static final String FOOTER_PART_PREFIX = "/word/footer";

    /**
     * Создаёт пустую {@code HeaderPart} с заданным именем.
     *
     * <p>Часть создаётся с пустым {@code Hdr}-элементом; наполнение
     * содержимым выполняется вызывающим кодом.</p>
     *
     * @param partName имя части; не может быть {@code null}
     * @return созданная часть с пустым {@code Hdr}
     * @throws NullPointerException если {@code partName} равен {@code null}
     */
    HeaderPart createHeaderPart(PartName partName) {
        Objects.requireNonNull(partName, "PartName must not be null");

        ObjectFactory factory = Context.getWmlObjectFactory();
        Hdr hdr = factory.createHdr();

        HeaderPart part;
        try {
            part = new HeaderPart(partName);
        } catch (InvalidFormatException e) {
            throw new IllegalStateException(
                    "Не удалось создать имя части HeaderPart: " + partName, e);
        }
        part.setJaxbElement(hdr);
        return part;
    }

    /**
     * Создаёт пустую {@code FooterPart} с заданным именем.
     *
     * <p>Часть создаётся с пустым {@code Ftr}-элементом; наполнение
     * содержимым выполняется вызывающим кодом.</p>
     *
     * @param partName имя части; не может быть {@code null}
     * @return созданная часть с пустым {@code Ftr}
     * @throws NullPointerException если {@code partName} равен {@code null}
     */
    FooterPart createFooterPart(PartName partName) {
        Objects.requireNonNull(partName, "PartName must not be null");

        ObjectFactory factory = Context.getWmlObjectFactory();
        Ftr ftr = factory.createFtr();

        FooterPart part;
        try {
            part = new FooterPart(partName);
        } catch (InvalidFormatException e) {
            throw new IllegalStateException(
                    "Не удалось создать имя части FooterPart: " + partName, e);
        }
        part.setJaxbElement(ftr);
        return part;
    }

    /**
     * Возвращает следующее доступное имя для части колонтитула.
     *
     * <p>Имена формируются по шаблону {@code /word/header{N}.xml},
     * где {@code N} — первый свободный номер.</p>
     *
     * @param mainDocumentPart основная часть документа
     * @return новое уникальное имя части
     * @throws NullPointerException если {@code mainDocumentPart} равен {@code null}
     */
    PartName nextAvailableHeaderPartName(MainDocumentPart mainDocumentPart) {
        return nextAvailablePartName(HEADER_PART_PREFIX, mainDocumentPart);
    }

    /**
     * Возвращает следующее доступное имя для части подвала.
     *
     * <p>Имена формируются по шаблону {@code /word/footer{N}.xml},
     * где {@code N} — первый свободный номер.</p>
     *
     * @param mainDocumentPart основная часть документа
     * @return новое уникальное имя части
     * @throws NullPointerException если {@code mainDocumentPart} равен {@code null}
     */
    PartName nextAvailableFooterPartName(MainDocumentPart mainDocumentPart) {
        return nextAvailablePartName(FOOTER_PART_PREFIX, mainDocumentPart);
    }

    /**
     * Регистрирует {@code HeaderPart} в пакете, создаёт relationship
     * и добавляет {@code HeaderReference} в {@code SectPr}.
     *
     * @param mainDocumentPart основная часть документа
     * @param part             часть колонтитула
     * @param sectPr           свойства секции, в которые добавляется ссылка
     * @param type             тип ссылки (FIRST/DEFAULT/EVEN)
     * @throws NullPointerException если любой аргумент равен {@code null}
     */
    void addHeaderPart(
            MainDocumentPart mainDocumentPart,
            HeaderPart part,
            SectPr sectPr,
            HdrFtrRef type) {

        Objects.requireNonNull(mainDocumentPart, "mainDocumentPart must not be null");
        Objects.requireNonNull(part, "part must not be null");
        Objects.requireNonNull(sectPr, "sectPr must not be null");
        Objects.requireNonNull(type, "type must not be null");

        Relationship relationship = addTargetPart(mainDocumentPart, part);
        HeaderReference reference = new HeaderReference();
        reference.setId(relationship.getId());
        reference.setType(type);
        sectPr.getEGHdrFtrReferences().add(reference);
    }

    /**
     * Регистрирует {@code FooterPart} в пакете, создаёт relationship
     * и добавляет {@code FooterReference} в {@code SectPr}.
     *
     * @param mainDocumentPart основная часть документа
     * @param part             часть подвала
     * @param sectPr           свойства секции, в которые добавляется ссылка
     * @param type             тип ссылки (FIRST/DEFAULT/EVEN)
     * @throws NullPointerException если любой аргумент равен {@code null}
     */
    void addFooterPart(
            MainDocumentPart mainDocumentPart,
            FooterPart part,
            SectPr sectPr,
            HdrFtrRef type) {

        Objects.requireNonNull(mainDocumentPart, "mainDocumentPart must not be null");
        Objects.requireNonNull(part, "part must not be null");
        Objects.requireNonNull(sectPr, "sectPr must not be null");
        Objects.requireNonNull(type, "type must not be null");

        Relationship relationship = addTargetPart(mainDocumentPart, part);
        FooterReference reference = new FooterReference();
        reference.setId(relationship.getId());
        reference.setType(type);
        sectPr.getEGHdrFtrReferences().add(reference);
    }

    /**
     * Возвращает первое свободное имя части вида {@code prefix + N + ".xml"}
     * (N начинается с 1), не занятное в пакете.
     */
    private PartName nextAvailablePartName(
            String prefix,
            MainDocumentPart mainDocumentPart) {

        Objects.requireNonNull(prefix, "prefix must not be null");
        Objects.requireNonNull(mainDocumentPart, "mainDocumentPart must not be null");

        Set<PartName> existing = mainDocumentPart.getPackage()
                .getParts().getParts().keySet();
        int n = 1;
        while (true) {
            PartName candidate;
            try {
                candidate = new PartName(prefix + n + ".xml");
            } catch (InvalidFormatException e) {
                throw new IllegalStateException(
                        "Не удалось создать PartName: " + prefix + n + ".xml", e);
            }
            if (!existing.contains(candidate)) {
                return candidate;
            }
            n++;
        }
    }

    private Relationship addTargetPart(
            MainDocumentPart mainDocumentPart,
            Part part) {

        try {
            return mainDocumentPart.addTargetPart(part);
        } catch (InvalidFormatException e) {
            throw new IllegalStateException(
                    "Не удалось зарегистрировать часть: " + part.getPartName(), e);
        }
    }
}
