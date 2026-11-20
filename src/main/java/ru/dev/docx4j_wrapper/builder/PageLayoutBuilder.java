package ru.dev.docx4j_wrapper.builder;

public class PageLayoutBuilder {
    /*
    Метод	                    Назначение
    create()	                Создание билдера
    format()	                Формат страницы
    orientation()	            Ориентация
    customSize()	            Пользовательский размер
    margins()	                Все поля
    top()	                    Верхнее поле
    bottom()	                Нижнее поле
    left()	                    Левое поле
    right()	                    Правое поле
    gutter()	                Переплётное поле
    gutterPosition()	        Положение переплёта
    mirrorMargins()	            Зеркальные поля
    headerMargin()	            Положение верхнего колонтитула
    footerMargin()	            Положение нижнего колонтитула
    differentFirstPage()	    Отдельная первая страница
    differentOddAndEvenPages()	Разные чётные и нечётные колонтитулы
    verticalAlignment()	        Вертикальное выравнивание
    pageBorder()	            Рамка страницы
    preset()	                Готовая конфигурация
    validate()	                Проверка настроек
    apply()	                    Применение к документу
    
    Пример использования

    PageLayoutBuilder.create()
        .format(PageFormat.A4)
        .orientation(Orientation.PORTRAIT)

        .margins(2.0, 2.0, 3.0, 1.5)

        .gutter(0.5)
        .gutterPosition(GutterPosition.LEFT)
        .mirrorMargins(true)

        .headerMargin(1.0)
        .footerMargin(1.0)

        .differentFirstPage(true)
        .differentOddAndEvenPages(true)

        .verticalAlignment(VerticalAlignment.TOP)

        .validationMode(ValidationMode.STRICT)

        .apply(wordMLPackage);
    */
}
