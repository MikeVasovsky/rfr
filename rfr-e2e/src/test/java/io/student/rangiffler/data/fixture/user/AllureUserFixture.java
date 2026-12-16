package io.student.rangiffler.data.fixture.user;

import io.student.rangiffler.data.fixture.UserFixture;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.utils.AllureFixtures;

import java.util.Map;

/**
 * Внешний декоратор дерева: {@link #create()} — Allure before-фикстура, {@link #close()} — after-фикстура;
 * SQL ({@code AllureSql}) ложится шагами внутрь неё. Вне активного Allure-теста просто делегирует.
 */
public final class AllureUserFixture implements UserFixture {

  private static final String CREATE_NAME = "Создать пользователя";
  private static final String DELETE_NAME = "Удалить пользователя";

  private final UserFixture origin;

  private AllureUserFixture(UserFixture origin) {
    this.origin = origin;
  }

  public static UserFixture wrap(UserFixture origin) {
    return new AllureUserFixture(origin);
  }

  @Override
  public void create() {
    AllureFixtures.before(CREATE_NAME, origin::create, this::parameters);
  }

  @Override
  public TestUser user() {
    return origin.user();
  }

  @Override
  public void close() {
    AllureFixtures.after(DELETE_NAME, origin::close, this::parameters);
  }

  private Map<String, String> parameters() {
    try {
      return Map.of("username", origin.user().username());
    } catch (IllegalStateException notCreated) {
      return Map.of();
    }
  }
}
