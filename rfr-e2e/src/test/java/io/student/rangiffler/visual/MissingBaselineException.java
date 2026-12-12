package io.student.rangiffler.visual;

import org.opentest4j.TestAbortedException;

/**
 * Abort скриншотного теста, когда эталона нет, а запись не включена ({@code -Drfr.updateScreenshots=true}).
 */
public final class MissingBaselineException extends TestAbortedException {

  public MissingBaselineException(String message) {
    super(message);
  }

  public MissingBaselineException(String message, Throwable cause) {
    super(message, cause);
  }
}
