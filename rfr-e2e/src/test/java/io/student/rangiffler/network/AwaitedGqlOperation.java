package io.student.rangiffler.network;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;

/**
 * Ожидание HTTP-ответа на GraphQL-операцию с заданным {@code operationName} (только в UI-тестах, не в PO).
 */
public final class AwaitedGqlOperation {

  public static final AwaitedGqlOperation GET_FEED = new AwaitedGqlOperation("GetFeed");
  public static final AwaitedGqlOperation GET_PEOPLE = new AwaitedGqlOperation("GetPeople");

  private final String operationName;

  public AwaitedGqlOperation(String operationName) {
    this.operationName = operationName;
  }

  public String operationName() {
    return operationName;
  }

  public Response await(Page page, Runnable action) {
    return page.waitForResponse(
        response -> new GqlRequest(response.request()).matches(operationName),
        action
    );
  }

  @Override
  public String toString() {
    return "AwaitedGqlOperation{operationName=" + operationName + "}";
  }
}
