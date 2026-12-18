package io.student.rangiffler.session.fixture;

import io.student.rangiffler.utils.AllureFixtures;

/**
 * Декоратор {@link SessionFixture}: {@link #create()} — Allure before-фикстура «Открыть сессию …»,
 * {@link #close()} — after-фикстура «Закрыть сессию …». Вне активного Allure-теста просто делегирует.
 */
public final class AllureSessionFixture<T> implements SessionFixture<T> {

  private final SessionFixture<T> origin;
  private final String name;

  public AllureSessionFixture(SessionFixture<T> origin, String name) {
    this.origin = origin;
    this.name = name;
  }

  @Override
  public T session() {
    return origin.session();
  }

  @Override
  public void create() {
    AllureFixtures.before("Открыть сессию " + name, origin::create);
  }

  @Override
  public void close() {
    AllureFixtures.after("Закрыть сессию " + name, origin::close);
  }
}
