package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;

/**
 * Реестр GraphQL-стабов Playwright для UI-теста; {@link #close()} снимает все зарегистрированные route.
 */
public interface GqlStubs extends AutoCloseable {

  static GqlStubs on(BrowserContext context) {
    return new BrowserGqlStubs(context);
  }

  HeldOperation hold(String operationName);

  GqlStubs shouldReturnBody(String operationName, String resourcePath);

  GqlStubs shouldPatchBody(String operationName, String path, Object value);

  GqlStubs error(String operationName, GqlErrorType type, String text);

  @Override
  void close();
}
