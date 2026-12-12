package io.student.rangiffler.test.people;

import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import org.junit.jupiter.api.Nested;

/**
 * Скриншотные проверки People в двух темах: тест в {@link AbstractPeopleVisualTest},
 * тема и суффикс эталона ({@code -light} / {@code -dark}) — от {@code @Theme} вложенного класса.
 */
@UiTest
public class PeopleVisualTest {

  @Nested
  @Theme(Theme.Mode.LIGHT)
  class Light extends AbstractPeopleVisualTest {
  }

  @Nested
  @Theme(Theme.Mode.DARK)
  class Dark extends AbstractPeopleVisualTest {
  }
}
