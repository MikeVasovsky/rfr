package io.student.rangiffler.utils;

import io.qameta.allure.Allure;
import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.model.FixtureResult;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.StatusDetails;

import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import static io.student.rangiffler.utils.AllureSupport.parameter;
import static io.student.rangiffler.utils.AllureSupport.trace;

/**
 * Оформляет действие как Allure before/after-фикстуру текущего теста (scope на каждую фикстуру);
 * вложенные шаги (например SQL из {@code AllureSql}) попадают внутрь. Без активного теста — просто выполняет действие.
 */
public final class AllureFixtures {

  private AllureFixtures() {
  }

  public static void before(String name, Runnable action) {
    before(name, action, Map::of);
  }

  public static void before(String name, Runnable action, Supplier<Map<String, String>> parameters) {
    run(Allure.getLifecycle()::startBeforeFixture, name, action, parameters);
  }

  public static void after(String name, Runnable action) {
    after(name, action, Map::of);
  }

  public static void after(String name, Runnable action, Supplier<Map<String, String>> parameters) {
    run(Allure.getLifecycle()::startAfterFixture, name, action, parameters);
  }

  private static void run(
      FixtureStarter starter,
      String name,
      Runnable action,
      Supplier<Map<String, String>> parameters
  ) {
    AllureLifecycle lifecycle = Allure.getLifecycle();
    Optional<AllureExternalKey> test = lifecycle.getCurrentRootKey();
    if (test.isEmpty()) {
      action.run();
      return;
    }
    AllureExternalKey scope = AllureExternalKey.random(AllureFixtures.class);
    AllureExternalKey fixture = AllureExternalKey.random(AllureFixtures.class);
    lifecycle.registerScope(scope);
    lifecycle.addTestToScope(scope, test.get());
    starter.start(scope, fixture, new FixtureResult().setName(name));
    try {
      action.run();
      lifecycle.updateFixture(fixture, item -> {
        item.setStatus(Status.PASSED);
        parameters.get().forEach((key, value) -> item.getParameters().add(parameter(key, value)));
      });
    } catch (RuntimeException | Error e) {
      lifecycle.updateFixture(fixture, item -> item
          .setStatus(Status.FAILED)
          .setStatusDetails(new StatusDetails().setMessage(e.toString()).setTrace(trace(e))));
      throw e;
    } finally {
      lifecycle.stopFixture(fixture);
      lifecycle.writeScope(scope);
    }
  }

  @FunctionalInterface
  private interface FixtureStarter {

    void start(AllureExternalKey scope, AllureExternalKey fixture, FixtureResult result);
  }
}
