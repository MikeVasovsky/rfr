package io.student.rangiffler.visual;

/**
 * Падение скриншотного сравнения: эталон и фактический кадр не совпали.
 */
public final class ScreenshotMismatchError extends AssertionError {

  private final ScreenshotDiff diff;

  public ScreenshotMismatchError(String message) {
    super(message);
    this.diff = null;
  }

  public ScreenshotMismatchError(String message, ScreenshotDiff diff) {
    super(message);
    this.diff = diff;
  }

  public ScreenshotMismatchError(String message, Throwable cause) {
    super(message, cause);
    this.diff = null;
  }

  public ScreenshotDiff diff() {
    return diff;
  }
}
