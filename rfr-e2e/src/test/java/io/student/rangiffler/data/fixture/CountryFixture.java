package io.student.rangiffler.data.fixture;

import io.student.rangiffler.data.db.Country;

/**
 * Временная страна справочника: {@link #create()} пишет строку, {@link #close()} удаляет её по code.
 */
public final class CountryFixture implements AutoCloseable {

  private final String code;
  private final String name;
  private Country country;

  public CountryFixture(String code, String name) {
    this.code = code;
    this.name = name;
  }

  public void create() {
    country = Country.create(code, name);
  }

  public String country() {
    if (country == null) {
      throw new IllegalStateException("Страна ещё не создана");
    }
    return country.name();
  }

  public String code() {
    return code;
  }

  public String name() {
    return name;
  }

  @Override
  public void close() {
    if (country != null) {
      country.delete();
      country = null;
    }
  }
}
