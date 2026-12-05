package io.student.rangiffler.network;

import com.microsoft.playwright.Route;

/**
 * Обработчик одного GraphQL route: своя операция — логика стаба, чужая — {@code fallback}/{@code resume}.
 */
@FunctionalInterface
public interface GqlOperation {

  void accept(Route route);
}
