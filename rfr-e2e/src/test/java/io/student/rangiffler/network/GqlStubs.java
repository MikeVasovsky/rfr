package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;

/**
 * Реестр GraphQL-стабов Playwright для UI-теста; {@link #close()} снимает все зарегистрированные route.
 */
public interface GqlStubs extends AutoCloseable {

  static GqlStubs on(BrowserContext context) {
    return new BrowserGqlStubs(context);
  }

  HoldOperation hold(String operationName);

  StubberOperation stub(String operationName, String resourcePath);

  StubberOperation error(String operationName, String type, String text);

  @Override
  void close();
}
