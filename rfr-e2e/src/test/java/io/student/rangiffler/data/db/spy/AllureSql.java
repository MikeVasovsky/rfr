package io.student.rangiffler.data.db.spy;

import com.p6spy.engine.common.StatementInformation;
import com.p6spy.engine.event.SimpleJdbcEventListener;
import io.qameta.allure.Allure;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.StatusDetails;
import io.qameta.allure.model.StepResult;

import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.TimeUnit;

import static io.student.rangiffler.utils.AllureSupport.parameter;
import static io.student.rangiffler.utils.AllureSupport.trace;

/**
 * p6spy-слушатель: каждый SQL-вызов — шаг Allure, упавший запрос — FAILED с деталями ошибки.
 * Вне активного Allure-объекта (suite-guards, Flyway) шаг не создаётся.
 */
public final class AllureSql extends SimpleJdbcEventListener {

  private static final ThreadLocal<Deque<Boolean>> STARTED = ThreadLocal.withInitial(ArrayDeque::new);

  @Override
  public void onBeforeAnyExecute(StatementInformation info) {
    AllureLifecycle lifecycle = Allure.getLifecycle();
    boolean active = lifecycle.getCurrentExecutableKey().isPresent();
    STARTED.get().push(active);
    if (active) {
      lifecycle.startStep(new StepResult().setName("SQL: " + oneLine(info.getSqlWithValues())));
    }
  }

  @Override
  public void onAfterAnyExecute(StatementInformation info, long timeElapsedNanos, SQLException error) {
    Deque<Boolean> started = STARTED.get();
    if (started.isEmpty() || !started.pop()) {
      return;
    }
    AllureLifecycle lifecycle = Allure.getLifecycle();
    lifecycle.updateStep(step -> {
      step.getParameters().add(parameter("elapsed", TimeUnit.NANOSECONDS.toMillis(timeElapsedNanos) + " ms"));
      if (error == null) {
        step.setStatus(Status.PASSED);
        return;
      }
      step.setStatus(Status.FAILED);
      step.getParameters().add(parameter("sqlState", String.valueOf(error.getSQLState())));
      step.getParameters().add(parameter("errorCode", String.valueOf(error.getErrorCode())));
      step.setStatusDetails(new StatusDetails().setMessage(error.getMessage()).setTrace(trace(error)));
    });
    lifecycle.stopStep();
  }

  private static String oneLine(String sql) {
    return sql == null ? "" : sql.strip().replaceAll("\\s+", " ");
  }
}
