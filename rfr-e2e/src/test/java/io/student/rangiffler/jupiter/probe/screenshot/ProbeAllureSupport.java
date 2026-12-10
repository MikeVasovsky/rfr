package io.student.rangiffler.jupiter.probe.screenshot;

import io.qameta.allure.Allure;
import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.StatusDetails;
import io.qameta.allure.model.TestResult;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Открывает Allure test-case вокруг мишени EngineTestKit (без Launcher listener).
 */
public final class ProbeAllureSupport implements BeforeEachCallback, AfterEachCallback {

  private static final ExtensionContext.Namespace NAMESPACE =
      ExtensionContext.Namespace.create(ProbeAllureSupport.class);

  @Override
  public void beforeEach(ExtensionContext context) {
    AllureExternalKey key = AllureExternalKey.of(ProbeAllureSupport.class, context.getUniqueId());
    TestResult result = new TestResult().setName(context.getDisplayName());
    AllureLifecycle lifecycle = Allure.getLifecycle();
    lifecycle.scheduleTest(key, result);
    lifecycle.startTest(key);
    context.getStore(NAMESPACE).put("key", key);
  }

  @Override
  public void afterEach(ExtensionContext context) {
    AllureExternalKey key = context.getStore(NAMESPACE).get("key", AllureExternalKey.class);
    if (key == null) {
      return;
    }
    AllureLifecycle lifecycle = Allure.getLifecycle();
    lifecycle.updateTest(key, result -> {
      if (result.getStatus() != null) {
        return;
      }
      context.getExecutionException().ifPresentOrElse(
          error -> result
              .setStatus(Status.FAILED)
              .setStatusDetails(new StatusDetails().setMessage(error.toString())),
          () -> result.setStatus(Status.PASSED)
      );
    });
    lifecycle.stopTest(key);
    lifecycle.writeTest(key);
  }
}
