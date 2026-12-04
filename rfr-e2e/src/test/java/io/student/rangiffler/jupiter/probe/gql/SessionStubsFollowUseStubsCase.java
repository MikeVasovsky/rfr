package io.student.rangiffler.jupiter.probe.gql;

import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Мишень: {@code @Session} без {@code useStubs} — пустой {@code stubs()}; с {@code useStubs=true} — нет.
 */
@ProbeTarget
@UiTest
public class SessionStubsFollowUseStubsCase extends BaseUiTest {

  @Test
  void sessionStubsFollowUseStubs(
      @Session GuestSession withoutStubs,
      @Session(useStubs = true) GuestSession withStubs,
      TestReporter reporter
  ) {
    assertTrue(withoutStubs.stubs().isEmpty());
    assertFalse(withStubs.stubs().isEmpty());
    reporter.publishEntry("event", "session-stubs-useStubs");
  }
}
