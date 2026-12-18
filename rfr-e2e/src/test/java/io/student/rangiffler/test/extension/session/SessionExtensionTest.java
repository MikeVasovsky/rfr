package io.student.rangiffler.test.extension.session;

import com.sun.net.httpserver.HttpServer;
import io.qameta.allure.Allure;
import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.AllureResultsWriter;
import io.qameta.allure.model.FixtureResult;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.TestResult;
import io.qameta.allure.model.TestResultContainer;
import io.student.rangiffler.jupiter.probe.session.GuestSessionResolvesCase;
import io.student.rangiffler.session.fixture.AllureSessionFixture;
import io.student.rangiffler.session.fixture.SessionFixture;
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
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;
import org.junit.platform.testkit.engine.Event;
import org.junit.platform.testkit.engine.Events;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

/**
 * Оркестратор EngineTestKit / unit для {@link AllureSessionFixture} и {@code SessionExtension}.
 */
@Tag("fake")
@Isolated
@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock(value = Resources.SYSTEM_PROPERTIES, mode = ResourceAccessMode.READ_WRITE)
@ResourceLock(value = "allure-lifecycle", mode = ResourceAccessMode.READ_WRITE)
class SessionExtensionTest {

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
  @DisplayName("AllureSessionFixture: create/close → Set up / Tear down с именем сессии")
  void allureSessionFixtureReportsOpenAndClose() {
    CapturingWriter writer = new CapturingWriter();
    RecordingFixture origin = new RecordingFixture();
    AllureLifecycle previous = Allure.getLifecycle();
    AllureLifecycle lifecycle = new AllureLifecycle(writer);
    Allure.setLifecycle(lifecycle);
    try {
      AllureExternalKey testKey = AllureExternalKey.random(SessionExtensionTest.class);
      lifecycle.scheduleTest(testKey, new TestResult().setName("session-fixture"));
      lifecycle.startTest(testKey);

      AllureSessionFixture<String> wrapped = new AllureSessionFixture<>(origin, "guest");
      wrapped.create();
      assertEquals("ready", wrapped.session());
      wrapped.close();

      lifecycle.updateTest(testKey, result -> result.setStatus(Status.PASSED));
      lifecycle.stopTest(testKey);
      lifecycle.writeTest(testKey);
    } finally {
      Allure.setLifecycle(previous);
    }

    Allure.step("В Set up есть «Открыть сессию guest»", () ->
        assertTrue(
            writer.beforeNames().contains("Открыть сессию guest"),
            () -> "befores=" + writer.beforeNames()
        )
    );
    Allure.step("В Tear down есть «Закрыть сессию guest»", () ->
        assertTrue(
            writer.afterNames().contains("Закрыть сессию guest"),
            () -> "afters=" + writer.afterNames()
        )
    );
    Allure.step("origin.create/close вызваны ровно по разу", () -> {
      assertTrue(origin.wasCreated());
      assertTrue(origin.wasClosed());
    });
  }

  @Test
  @DisplayName("GuestSession через SessionExtension резолвится после Allure-обёртки")
  void guestSessionStillResolves() {
    Events testEvents = execute(GuestSessionResolvesCase.class).testEvents();
    Allure.step("Мишень успешна", () ->
        testEvents.assertStatistics(stats -> stats.started(1).succeeded(1))
    );
    Allure.step("В отчёте event=guest-session-resolved", () ->
        requireReported(testEvents, Map.of("event", "guest-session-resolved"))
    );
  }

  private static EngineExecutionResults execute(Class<?> testClass) {
    return EngineTestKit.engine("junit-jupiter")
        .selectors(selectClass(testClass))
        .execute();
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
      byte[] body = "ok".getBytes();
      exchange.getResponseHeaders().add("Content-Type", "text/plain");
      exchange.sendResponseHeaders(200, body.length);
      try (OutputStream out = exchange.getResponseBody()) {
        out.write(body);
      }
    });
    server.setExecutor(Executors.newCachedThreadPool());
    server.start();
    return new FrontStub(server);
  }

  private static Map<String, String> frontProps(FrontStub stub) {
    Map<String, String> props = new HashMap<>();
    props.put("rfr.frontUrl", stub.url());
    props.put("rfr.standCheck", "false");
    props.put("rfr.schemaCheck", "false");
    return props;
  }

  private static Map<String, String> applyProps(Map<String, String> props) {
    Map<String, String> previous = new HashMap<>();
    props.forEach((key, value) -> {
      previous.put(key, System.getProperty(key));
      System.setProperty(key, value);
    });
    return previous;
  }

  private static void restoreProps(Map<String, String> previous) {
    previous.forEach((key, value) -> {
      if (value == null) {
        System.clearProperty(key);
      } else {
        System.setProperty(key, value);
      }
    });
  }

  private record FrontStub(HttpServer server) implements AutoCloseable {
    String url() {
      return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @Override
    public void close() {
      server.stop(0);
    }
  }

  private static final class RecordingFixture implements SessionFixture<String> {
    private final AtomicBoolean created = new AtomicBoolean();
    private final AtomicBoolean closed = new AtomicBoolean();

    boolean wasCreated() {
      return created.get();
    }

    boolean wasClosed() {
      return closed.get();
    }

    @Override
    public String session() {
      if (!created.get()) {
        throw new IllegalStateException("not created");
      }
      return "ready";
    }

    @Override
    public void create() {
      created.set(true);
    }

    @Override
    public void close() {
      closed.set(true);
    }
  }

  private static final class CapturingWriter implements AllureResultsWriter {
    private final List<TestResultContainer> containers = new CopyOnWriteArrayList<>();

    @Override
    public void write(TestResult testResult) {
    }

    @Override
    public void write(TestResultContainer container) {
      containers.add(container);
    }

    @Override
    public void write(String source, InputStream attachment) {
      try {
        attachment.close();
      } catch (IOException failure) {
        throw new UncheckedIOException(failure);
      }
    }

    List<String> beforeNames() {
      List<String> names = new ArrayList<>();
      for (TestResultContainer container : containers) {
        for (FixtureResult fixture : container.getBefores()) {
          names.add(fixture.getName());
        }
      }
      return names;
    }

    List<String> afterNames() {
      List<String> names = new ArrayList<>();
      for (TestResultContainer container : containers) {
        for (FixtureResult fixture : container.getAfters()) {
          names.add(fixture.getName());
        }
      }
      return names;
    }
  }
}
