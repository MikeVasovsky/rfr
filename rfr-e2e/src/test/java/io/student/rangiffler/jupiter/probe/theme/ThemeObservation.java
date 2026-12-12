package io.student.rangiffler.jupiter.probe.theme;

import com.microsoft.playwright.Page;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.TestReporter;

import java.util.List;
import java.util.Map;

/**
 * Что видит гостевая страница: класс темы у {@code <html>} и цвет фона {@code body}.
 * Мишени публикуют это через {@link TestReporter}; оркестратор проверяет увиденное, а не вызовы extension.
 */
final class ThemeObservation {

  static final String EVENT = "theme-observed";

  private ThemeObservation() {
  }

  static void publishMain(BaseUiTest test, TestReporter reporter) {
    new LandingPage(test.page()).open();
    publish(test.page(), reporter);
  }

  static void publishSession(BaseUiTest test, TestReporter reporter) {
    List<Page> pages = test.browser().contexts().stream()
        .filter(context -> context != test.context())
        .flatMap(context -> context.pages().stream())
        .toList();
    if (pages.size() != 1) {
      throw new IllegalStateException("Expected exactly one session page, found " + pages.size());
    }
    publish(pages.get(0), reporter);
  }

  private static void publish(Page page, TestReporter reporter) {
    new LandingPage(page).checkThatLoginIsVisible();
    page.waitForFunction(
        "document.documentElement.classList.contains('light')"
            + " || document.documentElement.classList.contains('dark')");
    @SuppressWarnings("unchecked")
    Map<String, Object> observed = (Map<String, Object>) page.evaluate("""
        () => ({
          htmlClass: document.documentElement.className,
          background: getComputedStyle(document.body).backgroundColor
        })
        """);
    reporter.publishEntry(Map.of(
        "event", EVENT,
        "htmlClass", String.valueOf(observed.get("htmlClass")),
        "background", String.valueOf(observed.get("background"))
    ));
  }
}
