package ru.dev.docx4j_wrapper.settings.enums;

/**
 * Правило межстрочного интервала ({@code w:lineRule}).
 */
public enum LineSpacingRule {
    /** Кратность стандартного межстрочного интервала ({@code w:lineRule="auto"}). */
    AUTO,
    /** Точная высота строки ({@code w:lineRule="exact"}). */
    EXACT,
    /** Минимальная высота строки ({@code w:lineRule="atLeast"}). */
    AT_LEAST
}