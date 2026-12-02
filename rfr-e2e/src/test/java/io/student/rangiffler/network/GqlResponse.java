package io.student.rangiffler.network;

import com.microsoft.playwright.Request;
import com.microsoft.playwright.Response;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

/**
 * Разбор GraphQL HTTP-запроса Playwright: матч по {@code operationName} из POST body.
 */
final class GqlResponse {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final String operationName;

  private GqlResponse(String operationName) {
    this.operationName = operationName;
  }

  static Optional<GqlResponse> of(Response response) {
    return of(response.request());
  }

  static Optional<GqlResponse> of(Request request) {
    if (!"POST".equalsIgnoreCase(request.method())
        || !request.url().contains("/graphql")) {
      return Optional.empty();
    }
    String postData = request.postData();
    if (postData == null || postData.isBlank()) {
      return Optional.empty();
    }
    try {
      String operationName = MAPPER.readTree(postData).path("operationName").asString();
      if (operationName.isBlank()) {
        return Optional.empty();
      }
      return Optional.of(new GqlResponse(operationName));
    } catch (RuntimeException ignored) {
      return Optional.empty();
    }
  }

  boolean hasOperation(String operationName) {
    return this.operationName.equals(operationName);
  }
}
