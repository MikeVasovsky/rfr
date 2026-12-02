package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Реализация {@link GqlStubs} на {@link BrowserContext}: хранит зарегистрированные стабы и снимает их в {@link #close()}.
 */
final class BrowserGqlStubs implements GqlStubs {

  private final BrowserContext context;
  private final List<AutoCloseable> stubs = new ArrayList<>();

  BrowserGqlStubs(BrowserContext context) {
    this.context = context;
  }

  @Override
  public HoldOperation hold(String operationName) {
    HoldOperation hold = new HoldOperation(context, operationName);
    stubs.add(hold);
    return hold;
  }

  @Override
  public StubberOperation stub(String operationName, String resourcePath) {
    StubberOperation stub = StubberOperation.fromResource(context, operationName, resourcePath);
    stubs.add(stub);
    return stub;
  }

  @Override
  public StubberOperation error(String operationName, String type, String text) {
    StubberOperation stub = StubberOperation.graphqlError(context, operationName, type, text);
    stubs.add(stub);
    return stub;
  }

  @Override
  public void close() {
    for (AutoCloseable stub : stubs) {
      try {
        stub.close();
      } catch (Exception ignored) {
        // каждый стаб снимаем независимо
      }
    }
    stubs.clear();
  }
}
