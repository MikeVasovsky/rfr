package io.student.rangiffler.jupiter.extension;

import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import io.student.rangiffler.visual.ScreenshotDiff;
import io.student.rangiffler.visual.ScreenshotMismatchError;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.opentest4j.MultipleFailuresError;

/**
 * При падении скриншотного сравнения кладёт в Allure expected, actual и diff PNG
 * (в том числе из {@code assertAll} / {@link MultipleFailuresError}).
 */
@Order(450)
public final class ScreenshotDiffExtension implements AfterTestExecutionCallback {

  @Override
  public void afterTestExecution(ExtensionContext context) {
    context.getExecutionException().ifPresent(ScreenshotDiffExtension::attach);
  }

  private static void attach(Throwable failure) {
    for (ScreenshotMismatchError error : mismatches(failure)) {
      ScreenshotDiff diff = error.diff();
      if (diff == null) {
        continue;
      }
      attachPng(diff.name() + "-expected", diff.expected());
      attachPng(diff.name() + "-actual", diff.actual());
      attachPng(diff.name() + "-diff", diff.diff());
    }
  }

  private static void attachPng(String name, byte[] png) {
    Allure.attachment(
        name,
        "image/png",
        new ByteArrayInputStream(png),
        AttachmentOptions.withFileExtension(".png"));
  }

  private static List<ScreenshotMismatchError> mismatches(Throwable failure) {
    List<ScreenshotMismatchError> found = new ArrayList<>();
    collect(failure, found);
    return found;
  }

  private static void collect(Throwable failure, List<ScreenshotMismatchError> found) {
    if (failure == null) {
      return;
    }
    if (failure instanceof ScreenshotMismatchError mismatch) {
      found.add(mismatch);
      return;
    }
    if (failure instanceof MultipleFailuresError multiple) {
      for (Throwable nested : multiple.getFailures()) {
        collect(nested, found);
      }
      return;
    }
    collect(failure.getCause(), found);
    for (Throwable suppressed : failure.getSuppressed()) {
      collect(suppressed, found);
    }
  }
}
