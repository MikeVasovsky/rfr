package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.util.Locale;

/**
 * Поднимает и гасит Playwright-браузер {@link BaseUiTest} в {@code BeforeEach}/{@code AfterEach},
 * чтобы другие extension'ы (timeout, trace) видели контекст уже в {@code BeforeEachCallback}.
 */
@Order(200)
public final class BrowserLifecycleExtension implements BeforeEachCallback, AfterEachCallback {

  private static final TestConfig CFG = TestConfig.getInstance();

  @Override
  public void beforeEach(ExtensionContext context) {
    ensureStarted(context);
  }

  /**
   * Поднимает браузер {@link BaseUiTest}, если он ещё не запущен, и возвращает основной контекст.
   * Идемпотентно: extension'ы, которым нужен контекст (например {@link ThemeExtension}), не зависят
   * от порядка регистрации относительно этого callback'а (внешний класс {@code @Nested} регистрируется раньше).
   *
   * @return основной контекст или {@code null}, если тест не наследует {@link BaseUiTest}
   */
  static BrowserContext ensureStarted(ExtensionContext context) {
    Object instance = context.getTestInstance().orElse(null);
    if (!(instance instanceof BaseUiTest uiTest)) {
      return null;
    }
    if (uiTest.context() != null) {
      return uiTest.context();
    }
    Playwright playwright = Playwright.create();
    playwright.selectors().setTestIdAttribute("data-test-id");
    Browser browser = browserType(playwright).launch(
        new BrowserType.LaunchOptions().setHeadless(CFG.headless())
    );
    BrowserContext browserContext = browser.newContext(BrowserOptions.contextOptions());
    Page page = browserContext.newPage();
    uiTest.bindBrowser(playwright, browser, browserContext, page);
    return browserContext;
  }

  @Override
  public void afterEach(ExtensionContext context) {
    Object instance = context.getTestInstance().orElse(null);
    if (instance instanceof BaseUiTest uiTest) {
      uiTest.stopBrowser();
    }
  }

  private static BrowserType browserType(Playwright playwright) {
    return switch (CFG.browser().toLowerCase(Locale.ROOT)) {
      case "firefox" -> playwright.firefox();
      case "webkit" -> playwright.webkit();
      default -> playwright.chromium();
    };
  }
}
