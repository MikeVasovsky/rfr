package io.student.rangiffler.visual;

import org.opentest4j.TestAbortedException;

/**
 * Abort после записи эталона (нового или перезаписанного) при {@code -Drfr.updateScreenshots=true}.
 */
public final class BaselineWrittenException extends TestAbortedException {

  public BaselineWrittenException(String message) {
    super(message);
  }

  public BaselineWrittenException(String message, Throwable cause) {
    super(message, cause);
  }
}
