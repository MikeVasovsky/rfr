package io.student.rangiffler.network;

import com.microsoft.playwright.Request;
import tools.jackson.databind.ObjectMapper;

/**
 * Разбор GraphQL HTTP-запроса Playwright: матч по {@code operationName} из POST body.
 */
final class GqlRequest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final String operationName;

  GqlRequest(Request request) {
    this.operationName = parseOperationName(request);
  }

  boolean matches(String operation) {
    return operationName != null && operationName.equals(operation);
  }

  private static String parseOperationName(Request request) {
    if (!"POST".equalsIgnoreCase(request.method())
        || !request.url().contains("/graphql")) {
      return null;
    }
    String postData = request.postData();
    if (postData == null || postData.isBlank()) {
      return null;
    }
    try {
      String operationName = MAPPER.readTree(postData).path("operationName").asString();
      return operationName.isBlank() ? null : operationName;
    } catch (RuntimeException ignored) {
      return null;
    }
  }
}
