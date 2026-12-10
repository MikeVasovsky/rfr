package io.student.rangiffler.visual;

/**
 * Падение скриншотного сравнения: эталон и фактический кадр не совпали.
 */
public final class ScreenshotMismatchError extends AssertionError {

  public ScreenshotMismatchError(String message) {
    super(message);
  }

  public ScreenshotMismatchError(String message, Throwable cause) {
    super(message, cause);
  }
}
