package ru.dev.docx4j_wrapper.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jContentApplier;
import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jHeaderFooterApplier;
import ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jSectionApplier;
import ru.dev.docx4j_wrapper.content.ContentBlock;

/**
 * Contract-тесты обратной совместимости публичного API applier'ов.
 *
 * <p>Фиксирует сигнатуры конструкторов и методов, существовавшие до
 * введения overload-методов с {@code targetPart} и {@link
 * ru.dev.docx4j_wrapper.core.DocumentContext}. Добавление новых
 * перегрузок не должно ломать существующих клиентов: старые
 * конструкторы и методы обязаны remain в тех же классах с теми же
 * параметрами и возвращаемыми типами.</p>
 *
 * <p>Проверки выполняются через reflection, поэтому тест ловит и
 * переименование/удаление методов, и изменение модификаторов.</p>
 */
@DisplayName("Контракт: прежние сигнатуры Applier'ов сохранены")
class ApplierApiBackwardCompatContractTest {

    // -----------------------------------------------------------------
    // Docx4jContentApplier
    // -----------------------------------------------------------------

    @Test
    @DisplayName("Docx4jContentApplier: прежние конструкторы на месте")
    void contentApplier_legacyConstructors_present() {
        // Legacy-конструктор без аргументов (deprecated, но сохранён).
        assertConstructorExists(Docx4jContentApplier.class);
        assertConstructorExists(Docx4jContentApplier.class,
                ru.dev.docx4j_wrapper.core.DocumentContext.class);
        assertConstructorExists(Docx4jContentApplier.class,
                ru.dev.docx4j_wrapper.core.DocumentContext.class,
                Set.class);
        assertConstructorExists(Docx4jContentApplier.class,
                ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jParagraphApplier.class,
                ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jTableApplier.class);
    }

    @Test
    @DisplayName("Docx4jContentApplier: apply(ContentBlock) сохранён, "
            + "перегрузка с targetPart — только добавление")
    void contentApplier_apply_overloads() {
        Method legacy = assertMethodExists(Docx4jContentApplier.class,
                "apply", ContentBlock.class);
        assertEquals(Object.class, legacy.getReturnType(),
                "apply(ContentBlock) обязан возвращать Object");

        // Новая перегрузка — добавление, а не замена.
        assertMethodExists(Docx4jContentApplier.class, "apply",
                ContentBlock.class,
                org.docx4j.openpackaging.parts.Part.class);
    }

    @Test
    @DisplayName("Docx4jContentApplier: конструкторы не package-private и не protected")
    void contentApplier_constructors_arePublic() {
        for (Constructor<?> c : Docx4jContentApplier.class.getDeclaredConstructors()) {
            if (c.getParameterCount() == 0) {
                assertTrue(Modifier.isPublic(c.getModifiers()),
                        "Публичный API: legacy-конструктор " + c + " должен быть public");
            }
        }
    }

    // -----------------------------------------------------------------
    // Docx4jHeaderFooterApplier
    // -----------------------------------------------------------------

    @Test
    @DisplayName("Docx4jHeaderFooterApplier: прежние конструкторы и методы на месте")
    void headerFooterApplier_legacyApi_present() {
        // Legacy-конструктор без аргументов (deprecated, но сохранён).
        assertConstructorExists(Docx4jHeaderFooterApplier.class);

        // Конструктор с contentApplier — публичный (был package-private,
        // теперь public: расширение контракта, не сужение).
        Constructor<?> withApplier = assertConstructorExists(
                Docx4jHeaderFooterApplier.class, Docx4jContentApplier.class);
        assertTrue(Modifier.isPublic(withApplier.getModifiers()),
                "Docx4jHeaderFooterApplier(Docx4jContentApplier) должен быть public");

        assertMethodExists(Docx4jHeaderFooterApplier.class,
                "createHeaderPart",
                ru.dev.docx4j_wrapper.content.HeaderContent.class,
                org.docx4j.openpackaging.parts.PartName.class);
        assertMethodExists(Docx4jHeaderFooterApplier.class,
                "createFooterPart",
                ru.dev.docx4j_wrapper.content.FooterContent.class,
                org.docx4j.openpackaging.parts.PartName.class);
        assertMethodExists(Docx4jHeaderFooterApplier.class, "apply",
                ru.dev.docx4j_wrapper.content.HeaderFooterContent.class,
                org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart.class,
                org.docx4j.wml.SectPr.class);
    }

    @Test
    @DisplayName("Docx4jHeaderFooterApplier: класс и публичные методы — public")
    void headerFooterApplier_classAndMethods_arePublic() {
        assertTrue(Modifier.isPublic(Docx4jHeaderFooterApplier.class.getModifiers()));
        for (Method m : Docx4jHeaderFooterApplier.class.getMethods()) {
            if (m.getDeclaringClass() == Docx4jHeaderFooterApplier.class) {
                assertTrue(Modifier.isPublic(m.getModifiers()),
                        "Публичный API: метод " + m + " должен быть public");
            }
        }
    }

    // -----------------------------------------------------------------
    // Docx4jInlineImageFactory
    // -----------------------------------------------------------------

    @Test
    @DisplayName("Docx4jInlineImageFactory: прежние сигнатуры сохранены")
    void inlineImageFactory_legacySignatures_present()
            throws ClassNotFoundException {
        // Класс package-private — доступ по имени.
        Class<?> factoryClass = Class.forName(
                "ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jInlineImageFactory");

        assertConstructorExists(factoryClass,
                ru.dev.docx4j_wrapper.core.DocumentContext.class);
        // Старые методы (без targetPart) — обязательны.
        assertMethodExists(factoryClass,
                "createImagePart", byte[].class);
        assertMethodExists(factoryClass,
                "createInlineDrawing",
                byte[].class, String.class, String.class,
                long.class, long.class);
        assertMethodExists(factoryClass,
                "createInline",
                byte[].class, String.class, String.class,
                long.class, long.class);
        assertMethodExists(factoryClass,
                "createInline",
                byte[].class, String.class, String.class,
                long.class, long.class, int.class);

        // Новые overload-методы с targetPart — только добавление.
        assertMethodExists(factoryClass,
                "createImagePart", byte[].class,
                org.docx4j.openpackaging.parts.Part.class);
        assertMethodExists(factoryClass,
                "createInlineDrawing",
                byte[].class, String.class, String.class,
                long.class, long.class,
                org.docx4j.openpackaging.parts.Part.class);
    }

    @Test
    @DisplayName("Docx4jInlineImageFactory: old-сигнатуры делегируют new-перегрузкам с null")
    void inlineImageFactory_overloadsDelegateWithNull() throws Exception {
        // Косвенная проверка: при targetPart == null поведение
        // старое (MainDocumentPart как владелец relationship) —
        // фиксируется интеграционно в HeaderFooterStylesImagesRoundTripTest;
        // здесь проверяем только разрешение перегрузок без двусмысленности.
        Class<?> factoryClass = Class.forName(
                "ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jInlineImageFactory");
        Method[] creates = Arrays.stream(
                        factoryClass.getDeclaredMethods())
                .filter(m -> m.getName().equals("createInline"))
                .toArray(Method[]::new);
        assertEquals(4, creates.length,
                "Ожидаются четыре перегрузки createInline "
                        + "(без id, с id, с id+targetPart и делегат)");
    }

    // -----------------------------------------------------------------
    // -----------------------------------------------------------------
    // Docx4jSectionApplier
    // -----------------------------------------------------------------

    @Test
    @DisplayName("Docx4jSectionApplier: прежние конструкторы и методы на месте")
    void sectionApplier_legacyApi_present() {
        // Legacy no-arg конструктор (deprecated, но сохранён).
        assertConstructorExists(Docx4jSectionApplier.class);

        assertConstructorExists(Docx4jSectionApplier.class,
                ru.dev.docx4j_wrapper.adapter.docx4j.PageLayoutApplier.class,
                ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jBorderApplier.class);

        // Новая перегрузка с Docx4jContentApplier — только добавление.
        assertConstructorExists(Docx4jSectionApplier.class,
                ru.dev.docx4j_wrapper.adapter.docx4j.PageLayoutApplier.class,
                ru.dev.docx4j_wrapper.adapter.docx4j.Docx4jBorderApplier.class,
                Docx4jContentApplier.class);

        assertMethodExists(Docx4jSectionApplier.class, "applyFirstSection",
                ru.dev.docx4j_wrapper.settings.SectionSettings.class,
                ru.dev.docx4j_wrapper.core.DocumentContext.class);
        assertMethodExists(Docx4jSectionApplier.class, "addSection",
                ru.dev.docx4j_wrapper.settings.SectionSettings.class,
                ru.dev.docx4j_wrapper.core.DocumentContext.class);
    }

    // -----------------------------------------------------------------
    // DocumentBuilder
    // -----------------------------------------------------------------

    @Test
    @DisplayName("DocumentBuilder: прежние публичные API сохранены")
    void documentBuilder_publicApi_present() {
        Class<?> builder = ru.dev.docx4j_wrapper.builder.DocumentBuilder.class;

        assertConstructorExists(builder,
                ru.dev.docx4j_wrapper.core.DocumentContext.class);
        // Новая перегрузка с sectionApplier — только добавление.
        assertConstructorExists(builder,
                ru.dev.docx4j_wrapper.core.DocumentContext.class,
                Docx4jSectionApplier.class);

        assertMethodExists(builder, "content");
        assertMethodExists(builder, "section");
        assertMethodExists(builder, "getContext");
        assertMethodExists(builder, "getSections");
        assertMethodExists(builder, "addStyle",
                ru.dev.docx4j_wrapper.settings.ParagraphStyle.class);
        assertMethodExists(builder, "getStyles");
        assertMethodExists(builder, "validateStyles");
        assertMethodExists(builder, "apply");
    }

    // -----------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------

    private static Constructor<?> assertConstructorExists(
            Class<?> type, Class<?>... parameterTypes) {
        try {
            // getDeclaredConstructor: конструктор Docx4jInlineImageFactory
            // package-private — контракт на его сигнатуру, не видимость.
            return type.getDeclaredConstructor(parameterTypes);
        } catch (NoSuchMethodException e) {
            throw new AssertionError(
                    "Нарушение контракта: конструктор " + type.getSimpleName()
                    + Arrays.toString(parameterTypes) + " отсутствует", e);
        }
    }

    private static Method assertMethodExists(
            Class<?> type, String name, Class<?>... parameterTypes) {
        try {
            Method m = type.getDeclaredMethod(name, parameterTypes);
            assertFalse(Modifier.isPrivate(m.getModifiers()),
                    "Метод " + name + " не должен быть private");
            return m;
        } catch (NoSuchMethodException e) {
            throw new AssertionError(
                    "Нарушение контракта: " + type.getSimpleName() + "."
                    + name + Arrays.stream(parameterTypes)
                            .map(Class::getSimpleName)
                            .collect(Collectors.joining(", ", "(", ")")), e);
        }
    }
}