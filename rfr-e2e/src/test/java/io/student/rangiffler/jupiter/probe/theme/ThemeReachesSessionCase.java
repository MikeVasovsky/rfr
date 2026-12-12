package io.student.rangiffler.jupiter.probe.theme;

import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

/**
 * Мишень: {@code @Theme(DARK)} и {@code @Session GuestSession} — страница сессии тёмная.
 */
@ProbeTarget
public class ThemeReachesSessionCase extends BaseUiTest {

  @Test
  @Theme(Theme.Mode.DARK)
  void sessionRendersDark(@Session GuestSession guest, TestReporter reporter) {
    ThemeObservation.publishSession(this, reporter);
  }
}
