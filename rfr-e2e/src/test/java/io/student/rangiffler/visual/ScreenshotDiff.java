package io.student.rangiffler.visual;

/**
 * Полезная нагрузка расхождения скриншота: эталон, факт и diff-картинка (PNG).
 */
public record ScreenshotDiff(String name, byte[] expected, byte[] actual, byte[] diff) {
}
