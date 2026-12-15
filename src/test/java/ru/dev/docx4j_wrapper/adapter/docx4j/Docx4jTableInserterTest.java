package ru.dev.docx4j_wrapper.adapter.docx4j;

import static org.junit.jupiter.api.Assertions.*;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.Tbl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

@DisplayName("Docx4jTableInserter")
class Docx4jTableInserterTest {

    private WordprocessingMLPackage pkg;
    private Docx4jTableInserter inserter;
    private final ObjectFactory factory = new ObjectFactory();

    @BeforeEach
    void setUp() throws Exception {
        pkg = WordprocessingMLPackage.createPackage();
        inserter = new Docx4jTableInserter(pkg);
    }

    @Test
    @DisplayName("append добавляет таблицу в конец тела")
    void shouldAppendTable() {
        Tbl table = factory.createTbl();
        inserter.append(table);
        List<Object> content = pkg.getMainDocumentPart()
                .getJaxbElement().getBody().getContent();
        assertSame(table, content.get(content.size() - 1));
    }

    @Test
    @DisplayName("insertAfter вставляет после указанной таблицы")
    void shouldInsertAfterReference() {
        Tbl first = factory.createTbl();
        Tbl inserted = factory.createTbl();
        List<Object> content = pkg.getMainDocumentPart()
                .getJaxbElement().getBody().getContent();
        content.add(first);
        content.add(factory.createP());

        inserter.insertAfter(first, inserted);

        assertEquals(3, content.size());
        assertSame(first, content.get(0));
        assertSame(inserted, content.get(1));
        assertInstanceOf(P.class, content.get(2));
    }

    @Test
    @DisplayName("Порядок существующих элементов сохраняется")
    void shouldPreserveOrder() {
        Tbl first = factory.createTbl();
        Tbl newTable = factory.createTbl();
        List<Object> content = pkg.getMainDocumentPart()
                .getJaxbElement().getBody().getContent();
        content.add(first);

        inserter.insertAfter(first, newTable);

        assertSame(first, content.get(0));
        assertSame(newTable, content.get(1));
    }

    @Test
    @DisplayName("Исходная таблица не изменяется при вставке")
    void shouldNotMutateSource() {
        Tbl source = factory.createTbl();
        Tbl newTable = factory.createTbl();
        List<Object> content = pkg.getMainDocumentPart()
                .getJaxbElement().getBody().getContent();
        content.add(source);

        int before = source.getContent().size();
        inserter.insertAfter(source, newTable);

        assertEquals(before, source.getContent().size());
    }

    @Test
    @DisplayName("insertAfter: reference не в теле → IllegalArgumentException")
    void shouldRejectForeignReference() {
        Tbl foreign = factory.createTbl();
        Tbl newTable = factory.createTbl();
        assertThrows(IllegalArgumentException.class,
                () -> inserter.insertAfter(foreign, newTable));
    }

    @Test
    @DisplayName("null-аргументы → NullPointerException")
    void shouldRejectNulls() {
        Tbl table = factory.createTbl();
        assertThrows(NullPointerException.class, () -> inserter.append(null));
        assertThrows(NullPointerException.class,
                () -> inserter.insertAfter(null, table));
        assertThrows(NullPointerException.class,
                () -> inserter.insertAfter(table, null));
        assertThrows(NullPointerException.class,
                () -> new Docx4jTableInserter(null));
    }
}