package io.student.rangiffler.data.db;

import static io.student.rangiffler.data.db.Databases.API;

/**
 * Строка справочника {@code rangiffler-api.country}: create / count / delete.
 */
public final class Country {

  private final String code;
  private final String name;

  private Country(String code, String name) {
    this.code = code;
    this.name = name;
  }

  public static Country create(String code, String name) {
    API.run(() -> {
      int inserted = API.jdbcClient()
          .sql(Sql.load("sql/api/create_country.sql"))
          .params(code, name)
          .update();
      if (inserted != 1) {
        throw new IllegalStateException("Не удалось создать страну " + code);
      }
    });
    return new Country(code, name);
  }

  public static int count() {
    Integer total = API.jdbcClient()
        .sql(Sql.load("sql/api/count_countries.sql"))
        .query(Integer.class)
        .optional()
        .orElse(null);
    if (total == null) {
      throw new IllegalStateException("Не удалось прочитать число стран");
    }
    return total;
  }

  public String code() {
    return code;
  }

  public String name() {
    return name;
  }

  public void delete() {
    API.run(() -> API.jdbcClient()
        .sql(Sql.load("sql/api/delete_country.sql"))
        .param(code)
        .update());
  }
}
