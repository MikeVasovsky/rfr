package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import io.qameta.allure.Allure;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;

import java.util.Optional;

/**
 * Включает тему {@link Theme} в основном контексте {@link BaseUiTest} до первой загрузки страницы.
 * <p>
 * MUI берёт режим из {@code localStorage["mui-mode"]}, а не из {@code prefers-color-scheme}, поэтому тема —
 * это init-скрипт контекста плюс согласованная эмуляция медиа для открытых и новых страниц.
 * Контекст {@code @Session} получает ту же тему из {@code SessionExtension} через {@link #apply}.
 */
public final class ThemeExtension implements BeforeEachCallback {

  @Override
  public void beforeEach(ExtensionContext context) {
    Optional<Theme.Mode> mode = mode(context);
    if (mode.isEmpty()) {
      return;
    }
    BrowserContext browserContext = BrowserLifecycleExtension.ensureStarted(context);
    if (browserContext == null) {
      throw new ExtensionConfigurationException("@Theme requires a test that extends BaseUiTest");
    }
    apply(browserContext, mode.get());
  }

  static Optional<Theme.Mode> mode(ExtensionContext context) {
    return AnnotationSupport.findAnnotation(context.getTestMethod(), Theme.class)
        .or(() -> AnnotationSupport.findAnnotation(
            context.getRequiredTestClass(), Theme.class, context.getEnclosingTestClasses()))
        .map(Theme::value);
  }

  static void apply(BrowserContext context, Theme.Mode mode) {
    Allure.step("Включить тему " + mode + " до первой загрузки страницы", () -> {
      context.addInitScript(mode.script());
      context.pages().forEach(page -> emulate(page, mode));
      context.onPage(page -> emulate(page, mode));
    });
  }

  private static void emulate(Page page, Theme.Mode mode) {
    page.emulateMedia(new Page.EmulateMediaOptions().setColorScheme(mode.scheme()));
  }
}
