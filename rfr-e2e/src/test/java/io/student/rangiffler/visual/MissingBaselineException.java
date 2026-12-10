package io.student.rangiffler.visual;

import org.opentest4j.TestAbortedException;

/**
 * Abort скриншотного теста, когда эталона ещё нет (например, его только записали).
 */
public final class MissingBaselineException extends TestAbortedException {

  public MissingBaselineException(String message) {
    super(message);
  }

  public MissingBaselineException(String message, Throwable cause) {
    super(message, cause);
  }
}
