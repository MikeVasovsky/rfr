package io.student.rangiffler.jupiter.probe.theme;

import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

/**
 * Мишень: без {@code @Theme} — страница светлая, как в остальных тестах.
 */
@ProbeTarget
public class NoThemeCase extends BaseUiTest {

  @Test
  void rendersLight(TestReporter reporter) {
    ThemeObservation.publishMain(this, reporter);
  }
}
