package io.student.rangiffler.test.extension.theme;

import io.qameta.allure.Allure;
import io.student.rangiffler.jupiter.probe.theme.DarkThemeOnMethodCase;
import io.student.rangiffler.jupiter.probe.theme.MethodThemeOverridesClassCase;
import io.student.rangiffler.jupiter.probe.theme.NoThemeCase;
import io.student.rangiffler.jupiter.probe.theme.OuterClassThemeNestedCase;
import io.student.rangiffler.jupiter.probe.theme.ThemeReachesSessionCase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.testkit.engine.EngineTestKit;
import org.junit.platform.testkit.engine.Event;
import org.junit.platform.testkit.engine.Events;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

/**
 * Оркестратор EngineTestKit для {@code @Theme} / {@code ThemeExtension}: мишени в {@code jupiter.probe.theme}.
 * Нужен живой фронт: проверяем то, что видит страница (класс у {@code <html>} и фон {@code body}).
 */
@Tag("ui")
class ThemeExtensionTest {

  private static final Pattern RGB = Pattern.compile("rgba?\\((\\d+),\\s*(\\d+),\\s*(\\d+)");

  @Test
  @DisplayName("@Theme(DARK) на методе — страница тёмная")
  void darkThemeOnMethodRendersDarkPage() {
    assertPage(DarkThemeOnMethodCase.class, "dark");
  }

  @Test
  @DisplayName("Тема метода перекрывает тему класса")
  void methodThemeOverridesClassTheme() {
    assertPage(MethodThemeOverridesClassCase.class, "light");
  }

  @Test
  @DisplayName("Без @Theme страница светлая")
  void pageWithoutThemeIsLight() {
    assertPage(NoThemeCase.class, "light");
  }

  @Test
  @DisplayName("Тема внешнего класса действует во @Nested")
  void outerClassThemeReachesNestedClass() {
    assertPage(OuterClassThemeNestedCase.class, "dark");
  }

  @Test
  @DisplayName("Тема доходит до контекста @Session")
  void themeReachesSessionContext() {
    assertPage(ThemeReachesSessionCase.class, "dark");
  }

  private static void assertPage(Class<?> target, String expectedTheme) {
    Events testEvents = EngineTestKit.engine("junit-jupiter")
        .selectors(selectClass(target))
        .execute()
        .testEvents();
    Allure.step("Мишень успешна", () -> {
      testEvents.failed().stream().forEach(event ->
          event.getRequiredPayload(TestExecutionResult.class).getThrowable().ifPresent(error -> {
            throw new AssertionError("мишень " + target.getSimpleName() + " упала", error);
          }));
      testEvents.assertStatistics(stats -> stats.started(1).succeeded(1));
    });
    Map<String, String> observed = observed(testEvents);
    Allure.step("Страница в теме " + expectedTheme + ": " + observed, () -> {
      String htmlClass = observed.get("htmlClass");
      boolean dark = "dark".equals(expectedTheme);
      assertAll(
          () -> assertTrue(
              List.of(htmlClass.split("\\s+")).contains(expectedTheme),
              () -> "html class должен содержать " + expectedTheme + ", был: " + htmlClass),
          () -> assertEquals(
              dark, brightness(observed.get("background")) < 128,
              () -> "фон body " + observed.get("background") + " не соответствует теме " + expectedTheme)
      );
    });
  }

  private static Map<String, String> observed(Events testEvents) {
    List<Map<String, String>> published = new ArrayList<>();
    for (Event event : testEvents.reportingEntryPublished().list()) {
      published.add(event.getRequiredPayload(org.junit.platform.engine.reporting.ReportEntry.class).getKeyValuePairs());
    }
    return published.stream()
        .filter(entry -> "theme-observed".equals(entry.get("event")))
        .findFirst()
        .orElseThrow(() -> new AssertionError("мишень не опубликовала theme-observed: " + published));
  }

  private static int brightness(String cssColor) {
    Matcher matcher = RGB.matcher(cssColor);
    if (!matcher.find()) {
      throw new AssertionError("неожиданный формат цвета: " + cssColor);
    }
    return (Integer.parseInt(matcher.group(1))
        + Integer.parseInt(matcher.group(2))
        + Integer.parseInt(matcher.group(3))) / 3;
  }
}
