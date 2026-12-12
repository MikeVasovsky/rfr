package io.student.rangiffler.jupiter.probe.theme;

import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

/**
 * Мишень: {@code @Theme(DARK)} на методе — гостевая страница основного контекста тёмная.
 */
@ProbeTarget
public class DarkThemeOnMethodCase extends BaseUiTest {

  @Test
  @Theme(Theme.Mode.DARK)
  void rendersDark(TestReporter reporter) {
    ThemeObservation.publishMain(this, reporter);
  }
}
