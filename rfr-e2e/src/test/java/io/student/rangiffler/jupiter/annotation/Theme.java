package io.student.rangiffler.jupiter.annotation;

import com.microsoft.playwright.options.ColorScheme;
import io.student.rangiffler.jupiter.extension.ThemeExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Тема приложения как условие теста: метод сильнее класса, внешний класс действует во {@code @Nested}.
 * Без аннотации тест идёт в светлой теме. Подробности — {@link ThemeExtension}.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(ThemeExtension.class)
public @interface Theme {

  Mode value();

  enum Mode {
    LIGHT("light", ColorScheme.LIGHT),
    DARK("dark", ColorScheme.DARK);

    private final String value;
    private final ColorScheme scheme;

    Mode(String value, ColorScheme scheme) {
      this.value = value;
      this.scheme = scheme;
    }

    public ColorScheme scheme() {
      return scheme;
    }

    public String script() {
      return "window.localStorage.setItem('mui-mode', '" + value + "');";
    }

    @Override
    public String toString() {
      return value;
    }
  }
}
