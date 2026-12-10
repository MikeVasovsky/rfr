package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.options.ColorScheme;
import com.microsoft.playwright.options.ReducedMotion;
import io.student.rangiffler.config.TestConfig;

/**
 * Общие {@link Browser.NewContextOptions} для стабильных скриншотов (DPR, locale, TZ, motion).
 */
public final class BrowserOptions {

  private static final TestConfig CFG = TestConfig.getInstance();

  private BrowserOptions() {
  }

  public static Browser.NewContextOptions contextOptions() {
    return new Browser.NewContextOptions()
        .setViewportSize(CFG.viewportWidth(), CFG.viewportHeight())
        .setDeviceScaleFactor(1.0)
        .setLocale("en-US")
        .setTimezoneId("UTC")
        .setColorScheme(ColorScheme.LIGHT)
        .setReducedMotion(ReducedMotion.REDUCE);
  }
}
