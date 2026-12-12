package io.student.rangiffler.test.travels;

import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import org.junit.jupiter.api.Nested;

/**
 * Скриншотные проверки mock-ленты My Travels в двух темах: тесты в {@link AbstractMyTravelsVisualTest},
 * тема и суффикс эталона ({@code -light} / {@code -dark}) — от {@code @Theme} вложенного класса.
 */
@UiTest
public class MyTravelsVisualTest {

  @Nested
  @Theme(Theme.Mode.LIGHT)
  class Light extends AbstractMyTravelsVisualTest {
  }

  @Nested
  @Theme(Theme.Mode.DARK)
  class Dark extends AbstractMyTravelsVisualTest {
  }
}
