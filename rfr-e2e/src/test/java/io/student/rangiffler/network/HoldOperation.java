package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Route;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Удержание GraphQL-запросов с заданным {@code operationName} до {@link #release()} ({@code Route.resume}).
 */
public final class HoldOperation implements AutoCloseable {

  private final String operationName;
  private final AutoCloseable routeRegistration;
  private final List<Route> held = new ArrayList<>();
  private boolean open;

  HoldOperation(BrowserContext context, String operationName) {
    this.operationName = operationName;
    this.routeRegistration = context.route("**/graphql", this::handle);
  }

  private void handle(Route route) {
    synchronized (held) {
      if (!open && GqlResponse.of(route.request()).filter(gql -> gql.hasOperation(operationName)).isPresent()) {
        held.add(route);
        return;
      }
    }
    route.resume();
  }

  public void release() {
    synchronized (held) {
      open = true;
    }
    drain(Route::resume);
  }

  @Override
  public void close() {
    synchronized (held) {
      open = true;
    }
    drain(Route::abort);
    try {
      routeRegistration.close();
    } catch (Exception ignored) {
      // unroute best-effort
    }
  }

  private void drain(Consumer<Route> action) {
    List<Route> routes;
    synchronized (held) {
      routes = List.copyOf(held);
      held.clear();
    }
    for (Route route : routes) {
      try {
        action.accept(route);
      } catch (RuntimeException ignored) {
        // route мог уже завершиться
      }
    }
  }
}
