package ru.dev.docx4j_wrapper.adapter.docx4j;

import org.docx4j.jaxb.Context;
import org.docx4j.wml.FldChar;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.R;
import org.docx4j.wml.RPr;
import org.docx4j.wml.STFldCharType;
import org.docx4j.wml.Text;

/**
 * Фабрика поля {@code PAGE}: единая структура run'а с {@code w:fldChar}
 * и {@code w:instrText} для всех applier'ов.
 *
 * <p>Используется {@link Docx4jPageNumberApplier} (поле в колонтитуле/
 * подвале) и {@link Docx4jParagraphApplier} (поле в потоке абзаца).
 * Класс не имеет состояния — все методы статические.</p>
 */
final class Docx4jPageNumberFieldFactory {

    private Docx4jPageNumberFieldFactory() {
        // Утилитарный класс: только статические методы.
    }

    /**
     * Создаёт run с полем номера страницы ({@code PAGE}).
     *
     * <p>Структура поля: {@code w:fldChar(BEGIN)} →
     * {@code w:instrText(" PAGE ")} → {@code w:fldChar(SEPARATE)} →
     * {@code w:t("1")} → {@code w:fldChar(END)}. Кэшированный результат
     * {@code "1"} задаёт начальное отображаемое значение до пересчёта
     * поля текстовым процессором.</p>
     *
     * @param rPr форматирование текста поля ({@code w:rPr});
     *            {@code null} — не задавать
     * @return собранный run с полным циклом поля
     */
    static R createPageNumberRun(RPr rPr) {
        ObjectFactory factory = Context.getWmlObjectFactory();

        R run = factory.createR();
        if (rPr != null) {
            run.setRPr(rPr);
        }

        run.getContent().add(createFldChar(factory, STFldCharType.BEGIN));
        run.getContent().add(createInstrText(factory, " PAGE "));
        run.getContent().add(createFldChar(factory, STFldCharType.SEPARATE));
        run.getContent().add(createCachedResult(factory, "1"));
        run.getContent().add(createFldChar(factory, STFldCharType.END));

        return run;
    }

    /**
     * Создаёт абзац, содержащий единственный run с полем {@code PAGE}
     * без индивидуального форматирования.
     *
     * @return абзац {@code w:p} с полем номера страницы
     */
    static P createPageNumberFieldParagraph() {
        ObjectFactory factory = Context.getWmlObjectFactory();

        P paragraph = factory.createP();
        paragraph.getContent().add(createPageNumberRun(null));
        return paragraph;
    }

    /**
     * Создаёт элемент {@code w:fldChar} заданного типа.
     */
    private static FldChar createFldChar(ObjectFactory factory, STFldCharType type) {
        FldChar fldChar = factory.createFldChar();
        fldChar.setFldCharType(type);
        return fldChar;
    }

    /**
     * Создаёт элемент {@code w:instrText} с заданной инструкцией поля.
     *
     * <p>Устанавливается {@code xml:space="preserve"}, чтобы сохранить
     * пробелы в инструкции.</p>
     */
    private static jakarta.xml.bind.JAXBElement<Text> createInstrText(
            ObjectFactory factory, String instruction) {
        Text text = factory.createText();
        text.setValue(instruction);
        text.setSpace("preserve");
        return factory.createRInstrText(text);
    }

    /**
     * Создаёт кэшированный результат поля ({@code w:t}) с заданным значением.
     *
     * <p>Задаёт начальное отображаемое значение до пересчёта поля Word.</p>
     */
    private static jakarta.xml.bind.JAXBElement<Text> createCachedResult(
            ObjectFactory factory, String value) {
        Text text = factory.createText();
        text.setValue(value);
        text.setSpace("preserve");
        return factory.createRT(text);
    }
}
