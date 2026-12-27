package io.student.rangiffler.data.fixture;

import io.student.rangiffler.utils.AllureFixtures;

import java.util.Map;

/**
 * Allure-обёртка {@link CountryFixture}: create — before-фикстура, close — after-фикстура.
 */
public final class AllureCountryFixture implements AutoCloseable {

  private static final String CREATE_NAME = "Создать страну";
  private static final String DELETE_NAME = "Удалить страну";

  private final CountryFixture origin;

  public AllureCountryFixture(CountryFixture origin) {
    this.origin = origin;
  }

  public void create() {
    AllureFixtures.before(CREATE_NAME, origin::create, this::parameters);
  }

  public String country() {
    return origin.country();
  }

  @Override
  public void close() {
    AllureFixtures.after(DELETE_NAME, origin::close, this::parameters);
  }

  private Map<String, String> parameters() {
    return Map.of("code", origin.code(), "name", origin.name());
  }
}
