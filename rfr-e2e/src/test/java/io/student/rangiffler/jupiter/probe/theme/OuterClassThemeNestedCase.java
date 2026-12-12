package io.student.rangiffler.jupiter.probe.theme;

import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

/**
 * Мишень: {@code DARK} на внешнем классе, тест во {@code @Nested} — страница тёмная.
 */
@ProbeTarget
@Theme(Theme.Mode.DARK)
public class OuterClassThemeNestedCase {

  @Nested
  class Inner extends BaseUiTest {

    @Test
    void rendersDark(TestReporter reporter) {
      ThemeObservation.publishMain(this, reporter);
    }
  }
}
