package io.student.rangiffler.test.extension.gql;

import com.sun.net.httpserver.HttpServer;
import io.qameta.allure.Allure;
import io.student.rangiffler.jupiter.probe.gql.SessionStubsFollowUseStubsCase;
import io.student.rangiffler.jupiter.probe.gql.StubsOfBothContextsCloseCleanlyCase;
import io.student.rangiffler.jupiter.probe.gql.TwoMainGqlStubsCase;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.jupiter.api.parallel.ResourceAccessMode;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;
import org.junit.platform.testkit.engine.Event;
import org.junit.platform.testkit.engine.Events;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

/**
 * Оркестратор EngineTestKit для {@code GqlStubsExtension} / session stubs: мишени в {@code jupiter.probe.gql}.
 * Один front-stub на класс: {@code LandingPage.URL} кеширует {@code frontUrl} при загрузке класса.
 */
@Tag("fake")
@Isolated
@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock(value = Resources.SYSTEM_PROPERTIES, mode = ResourceAccessMode.READ_WRITE)
class GqlStubsExtensionTest {

  private static FrontStub front;
  private static Map<String, String> previousProps = Map.of();

  @BeforeAll
  static void startFront() throws IOException {
    front = startFrontStub();
    previousProps = applyProps(frontProps(front));
  }

  @AfterAll
  static void stopFront() {
    restoreProps(previousProps);
    if (front != null) {
      front.close();
    }
  }

  @Test
  @DisplayName("Два параметра GqlStubs падают с ParameterResolutionException")
  void twoMainStubsFailTest() {
    EngineExecutionResults results = execute(TwoMainGqlStubsCase.class);
    String failure = failureText(results);
    Allure.step("Тест упал при резолве параметров", () ->
        results.testEvents().assertStatistics(stats -> stats.started(1).succeeded(0).failed(1))
    );
    Allure.step("В ошибке ParameterResolutionException / At most one GqlStubs", () ->
        assertTrue(
            failure.contains("ParameterResolutionException") || failure.contains("At most one GqlStubs"),
            () -> "unexpected failure: " + failure
        )
    );
  }

  @Test
  @DisplayName("Сообщение про два GqlStubs указывает на @Session(useStubs = true)")
  void twoMainStubsPointToSessionStubs() {
    EngineExecutionResults results = execute(TwoMainGqlStubsCase.class);
    String failure = failureText(results);
    Allure.step("В сообщении есть @Session(useStubs = true)", () ->
        assertTrue(
            failure.contains("@Session(useStubs = true)"),
            () -> "expected session stubs hint, was: " + failure
        )
    );
  }

  @Test
  @DisplayName("GuestSession.stubs() следует за useStubs")
  void sessionStubsFollowUseStubs() {
    Events testEvents = execute(SessionStubsFollowUseStubsCase.class).testEvents();
    Allure.step("Мишень успешна", () ->
        testEvents.assertStatistics(stats -> stats.started(1).succeeded(1))
    );
    Allure.step("В отчёте event=session-stubs-useStubs", () ->
        requireReported(testEvents, Map.of("event", "session-stubs-useStubs"))
    );
  }

  @Test
  @DisplayName("Стабы обоих context закрываются без ошибок")
  void stubsOfBothContextsCloseCleanly() {
    Events testEvents = execute(StubsOfBothContextsCloseCleanlyCase.class).testEvents();
    Allure.step("Мишень успешна", () ->
        testEvents.assertStatistics(stats -> stats.started(1).succeeded(1))
    );
    Allure.step("В отчёте event=stubs-close-cleanly", () ->
        requireReported(testEvents, Map.of("event", "stubs-close-cleanly"))
    );
  }

  private static Map<String, String> frontProps(FrontStub stub) {
    return Map.of(
        "rfr.schemaCheck", "false",
        "rfr.standCheck", "false",
        "rfr.frontUrl", stub.baseUrl
    );
  }

  private static Map<String, String> applyProps(Map<String, String> properties) {
    Map<String, String> previous = new HashMap<>();
    for (Map.Entry<String, String> entry : properties.entrySet()) {
      previous.put(entry.getKey(), System.getProperty(entry.getKey()));
      System.setProperty(entry.getKey(), entry.getValue());
    }
    return previous;
  }

  private static void restoreProps(Map<String, String> previous) {
    for (Map.Entry<String, String> entry : previous.entrySet()) {
      if (entry.getValue() == null) {
        System.clearProperty(entry.getKey());
      } else {
        System.setProperty(entry.getKey(), entry.getValue());
      }
    }
  }

  private static EngineExecutionResults execute(Class<?> testClass) {
    return EngineTestKit.engine("junit-jupiter")
        .configurationParameter("junit.jupiter.extensions.autodetection.enabled", "true")
        .selectors(selectClass(testClass))
        .execute();
  }

  private static String failureText(EngineExecutionResults results) {
    StringBuilder text = new StringBuilder();
    for (Event event : results.allEvents().failed().list()) {
      event.getPayload(TestExecutionResult.class).ifPresent(result ->
          result.getThrowable().ifPresent(error -> {
            text.append(error).append('\n');
            Throwable cause = error.getCause();
            while (cause != null) {
              text.append(cause).append('\n');
              cause = cause.getCause();
            }
          })
      );
    }
    return text.toString();
  }

  private static Map<String, String> requireReported(Events testEvents, Map<String, String> expected) {
    List<Map<String, String>> published = new ArrayList<>();
    for (Event event : testEvents.reportingEntryPublished().list()) {
      ReportEntry entry = event.getRequiredPayload(ReportEntry.class);
      published.add(entry.getKeyValuePairs());
    }
    return published.stream()
        .filter(actual -> actual.entrySet().containsAll(expected.entrySet()))
        .findFirst()
        .orElseThrow(() -> new AssertionError(
            "expected reporting entry containing " + expected + " but was " + published
        ));
  }

  private static FrontStub startFrontStub() throws IOException {
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/", exchange -> {
      byte[] body = new byte[0];
      exchange.sendResponseHeaders(200, body.length);
      try (OutputStream os = exchange.getResponseBody()) {
        os.write(body);
      }
    });
    server.setExecutor(Executors.newCachedThreadPool());
    server.start();
    return new FrontStub(server, "http://127.0.0.1:" + server.getAddress().getPort());
  }

  private record FrontStub(HttpServer server, String baseUrl) implements AutoCloseable {
    @Override
    public void close() {
      server.stop(0);
    }
  }
}
