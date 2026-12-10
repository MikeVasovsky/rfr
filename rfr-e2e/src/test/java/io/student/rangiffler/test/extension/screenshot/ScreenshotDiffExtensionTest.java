package io.student.rangiffler.test.extension.screenshot;

import io.qameta.allure.Allure;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.AllureResultsWriter;
import io.qameta.allure.model.Attachment;
import io.qameta.allure.model.StepResult;
import io.qameta.allure.model.TestResult;
import io.qameta.allure.model.TestResultContainer;
import io.student.rangiffler.jupiter.probe.screenshot.ScreenshotMismatchAttachesCase;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.jupiter.api.parallel.ResourceAccessMode;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

/**
 * Оркестратор EngineTestKit для {@code ScreenshotDiffExtension}: мишень в {@code jupiter.probe.screenshot}.
 */
@Tag("fake")
@Isolated
@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock(value = "allure-lifecycle", mode = ResourceAccessMode.READ_WRITE)
class ScreenshotDiffExtensionTest {

  @Test
  @DisplayName("ScreenshotMismatchError → в Allure expected/actual/diff PNG")
  void attachesExpectedActualAndDiff() {
    CapturingWriter writer = new CapturingWriter();
    AllureLifecycle previous = Allure.getLifecycle();
    Allure.setLifecycle(new AllureLifecycle(writer));
    EngineExecutionResults results;
    Map<String, byte[]> attached;
    try {
      results = EngineTestKit.engine("junit-jupiter")
          .selectors(selectClass(ScreenshotMismatchAttachesCase.class))
          .execute();
      assertFalse(writer.results.isEmpty(), "Allure test result was not written");
      attached = attachments(writer);
    } finally {
      Allure.setLifecycle(previous);
    }

    Allure.step("Мишень упала", () ->
        results.testEvents().assertStatistics(stats -> stats.started(1).failed(1))
    );
    Map<String, byte[]> captured = attached;
    Allure.step("Есть expected/actual/diff с исходными байтами", () -> {
      assertEquals(3, captured.size(), () -> "attachments=" + captured.keySet());
      assertArrayEquals(
          ScreenshotMismatchAttachesCase.EXPECTED,
          captured.get(ScreenshotMismatchAttachesCase.NAME + "-expected"));
      assertArrayEquals(
          ScreenshotMismatchAttachesCase.ACTUAL,
          captured.get(ScreenshotMismatchAttachesCase.NAME + "-actual"));
      assertArrayEquals(
          ScreenshotMismatchAttachesCase.DIFF,
          captured.get(ScreenshotMismatchAttachesCase.NAME + "-diff"));
    });
  }

  private static Map<String, byte[]> attachments(CapturingWriter writer) {
    Map<String, byte[]> byName = new LinkedHashMap<>();
    for (TestResult result : writer.results) {
      collect(result.getAttachments(), result.getSteps(), writer.bodies, byName);
    }
    return byName;
  }

  private static void collect(
      List<Attachment> attachments,
      List<StepResult> steps,
      Map<String, byte[]> bodies,
      Map<String, byte[]> byName
  ) {
    for (Attachment attachment : attachments) {
      byte[] body = bodies.get(attachment.getSource());
      if (body != null) {
        byName.put(attachment.getName(), body);
      }
    }
    for (StepResult step : steps) {
      collect(step.getAttachments(), step.getSteps(), bodies, byName);
    }
  }

  private static final class CapturingWriter implements AllureResultsWriter {

    private final List<TestResult> results = new CopyOnWriteArrayList<>();
    private final Map<String, byte[]> bodies = new ConcurrentHashMap<>();

    @Override
    public void write(TestResult testResult) {
      results.add(copy(testResult));
    }

    @Override
    public void write(TestResultContainer testResultContainer) {
    }

    @Override
    public void write(String source, InputStream attachment) {
      try {
        bodies.put(source, attachment.readAllBytes());
      } catch (IOException failure) {
        throw new UncheckedIOException(failure);
      } finally {
        try {
          attachment.close();
        } catch (IOException ignored) {
        }
      }
    }

    private static TestResult copy(TestResult source) {
      return new TestResult()
          .setUuid(source.getUuid())
          .setName(source.getName())
          .setStatus(source.getStatus())
          .setAttachments(new ArrayList<>(source.getAttachments()))
          .setSteps(copySteps(source.getSteps()));
    }

    private static List<StepResult> copySteps(List<StepResult> steps) {
      List<StepResult> copied = new ArrayList<>();
      for (StepResult step : steps) {
        copied.add(new StepResult()
            .setName(step.getName())
            .setStatus(step.getStatus())
            .setAttachments(new ArrayList<>(step.getAttachments()))
            .setSteps(copySteps(step.getSteps())));
      }
      return copied;
    }
  }
}
