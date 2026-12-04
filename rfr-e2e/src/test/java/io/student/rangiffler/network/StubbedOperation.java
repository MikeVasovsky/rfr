package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Route;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Полная подмена GraphQL-ответа для операции: classpath JSON или error ({@code classification} + message).
 */
public final class StubbedOperation implements GqlOperation, AutoCloseable {

  private final String operationName;
  private final String body;
  private final AutoCloseable routeRegistration;

  StubbedOperation(BrowserContext context, String operationName, String body) {
    this.operationName = operationName;
    this.body = body;
    this.routeRegistration = context.route("**/graphql", this::accept);
  }

  static StubbedOperation fromResource(BrowserContext context, String operationName, String resourcePath) {
    return new StubbedOperation(context, operationName, readResource(resourcePath));
  }

  static StubbedOperation graphqlError(BrowserContext context, String operationName, GqlErrorType type, String text) {
    String escapedType = escapeJson(type.name());
    String escapedText = escapeJson(text);
    String body = """
        {"errors":[{"message":"%s","extensions":{"classification":"%s"}}]}
        """.formatted(escapedText, escapedType).trim();
    return new StubbedOperation(context, operationName, body);
  }

  @Override
  public void accept(Route route) {
    if (new GqlRequest(route.request()).matches(operationName)) {
      route.fulfill(new Route.FulfillOptions()
          .setStatus(200)
          .setContentType("application/json")
          .setBody(body));
      return;
    }
    route.fallback();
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
