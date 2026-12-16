package io.student.rangiffler.data.db;

import com.p6spy.engine.spy.P6DataSource;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.student.rangiffler.config.TestConfig;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.util.Locale;

/**
 * JDBC-схемы e2e: {@link HikariDataSource}, обёрнутый в {@link P6DataSource} (SQL в Allure через
 * {@code data.db.spy.AllureSql}), {@link JdbcClient} и транзакции.
 */
public enum Databases {

  AUTH(TestConfig.getInstance().authJdbcUrl()),
  API(TestConfig.getInstance().apiJdbcUrl());

  private static final int POOL_SIZE = 4;

  private final DataSource dataSource;
  private final JdbcClient jdbcClient;
  private final TransactionTemplate transactionTemplate;

  Databases(String jdbcUrl) {
    TestConfig cfg = TestConfig.getInstance();
    var hikari = new HikariConfig();
    hikari.setPoolName("rfr-e2e-" + name().toLowerCase(Locale.ROOT));
    hikari.setDriverClassName("com.mysql.cj.jdbc.Driver");
    hikari.setJdbcUrl(jdbcUrl);
    hikari.setUsername(cfg.jdbcUser());
    hikari.setPassword(cfg.jdbcPassword());
    hikari.setMaximumPoolSize(POOL_SIZE);
    hikari.setMinimumIdle(0);
    hikari.setInitializationFailTimeout(-1);
    var pool = new HikariDataSource(hikari);
    Runtime.getRuntime().addShutdownHook(new Thread(pool::close));
    var ds = new P6DataSource(pool);
    this.dataSource = ds;
    this.jdbcClient = JdbcClient.create(ds);
    this.transactionTemplate = new TransactionTemplate(new DataSourceTransactionManager(ds));
  }

  public DataSource dataSource() {
    return dataSource;
  }

  public JdbcClient jdbcClient() {
    return jdbcClient;
  }

  public void run(Runnable action) {
    transactionTemplate.executeWithoutResult(status -> action.run());
  }
}
