package io.student.rangiffler.jupiter.probe.theme;

import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

/**
 * Мишень: {@code DARK} на классе, {@code LIGHT} на методе — метод сильнее, страница светлая.
 */
@ProbeTarget
@Theme(Theme.Mode.DARK)
public class MethodThemeOverridesClassCase extends BaseUiTest {

  @Test
  @Theme(Theme.Mode.LIGHT)
  void rendersLight(TestReporter reporter) {
    ThemeObservation.publishMain(this, reporter);
  }
}
