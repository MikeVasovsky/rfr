package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;
import io.qameta.allure.Step;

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
  public HeldOperation hold(String operationName) {
    HeldOperation hold = new HeldOperation(context, operationName);
    stubs.add(hold);
    return hold;
  }

  @Override
  public GqlStubs shouldReturnBody(String operationName, String resourcePath) {
    StubbedOperation stub = StubbedOperation.fromResource(context, operationName, resourcePath);
    stubs.add(stub);
    return this;
  }

  @Override
  @Step("Подменить в ответе GraphQL-операции {operationName} значение {path} на {value}")
  public GqlStubs shouldPatchBody(String operationName, String path, Object value) {
    PatchedOperation patch = new PatchedOperation(context, operationName, path, value);
    stubs.add(patch);
    return this;
  }

  @Override
  public GqlStubs error(String operationName, GqlErrorType type, String text) {
    StubbedOperation stub = StubbedOperation.graphqlError(context, operationName, type, text);
    stubs.add(stub);
    return this;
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
