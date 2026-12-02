package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Route;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Полная подмена GraphQL-ответа для {@code operationName}: classpath JSON или error ({@code classification} + message).
 */
public final class StubberOperation implements AutoCloseable {

  private final String operationName;
  private final String body;
  private final AutoCloseable routeRegistration;

  StubberOperation(BrowserContext context, String operationName, String body) {
    this.operationName = operationName;
    this.body = body;
    this.routeRegistration = context.route("**/graphql", this::handle);
  }

  static StubberOperation fromResource(BrowserContext context, String operationName, String resourcePath) {
    return new StubberOperation(context, operationName, readResource(resourcePath));
  }

  static StubberOperation graphqlError(BrowserContext context, String operationName, String type, String text) {
    String escapedType = escapeJson(type);
    String escapedText = escapeJson(text);
    String body = """
        {"errors":[{"message":"%s","extensions":{"classification":"%s"}}]}
        """.formatted(escapedText, escapedType).trim();
    return new StubberOperation(context, operationName, body);
  }

  private void handle(Route route) {
    if (GqlResponse.of(route.request()).filter(gql -> gql.hasOperation(operationName)).isPresent()) {
      route.fulfill(new Route.FulfillOptions()
          .setStatus(200)
          .setContentType("application/json")
          .setBody(body));
      return;
    }
    route.resume();
  }

  @Override
  public void close() {
    try {
      routeRegistration.close();
    } catch (Exception ignored) {
      // unroute best-effort
    }
  }

  private static String readResource(String resourcePath) {
    String path = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
    try (InputStream stream = Thread.currentThread().getContextClassLoader().getResourceAsStream(path)) {
      if (stream == null) {
        throw new IllegalArgumentException("Classpath resource not found: " + resourcePath);
      }
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to read classpath resource: " + resourcePath, e);
    }
  }

  private static String escapeJson(String value) {
    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t");
  }
}
