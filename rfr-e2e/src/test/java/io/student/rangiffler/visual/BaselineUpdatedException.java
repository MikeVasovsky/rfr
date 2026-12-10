package io.student.rangiffler.visual;

import org.opentest4j.TestAbortedException;

/**
 * Abort после перезаписи существующего эталона при {@code -Drfr.updateScreenshots=true}.
 */
public final class BaselineUpdatedException extends TestAbortedException {

  public BaselineUpdatedException(String message) {
    super(message);
  }

  public BaselineUpdatedException(String message, Throwable cause) {
    super(message, cause);
  }
}
