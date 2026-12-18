package io.student.rangiffler.jupiter.probe.session;

import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Мишень: {@code @Session GuestSession} резолвится после обёртки {@code AllureSessionFixture}.
 */
@ProbeTarget
@UiTest
public class GuestSessionResolvesCase extends BaseUiTest {

  @Test
  void guestSessionResolves(@Session GuestSession guest, TestReporter reporter) {
    assertNotNull(guest.landingPage());
    reporter.publishEntry("event", "guest-session-resolved");
  }
}
