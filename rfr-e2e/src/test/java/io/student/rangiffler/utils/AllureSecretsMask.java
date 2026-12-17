package io.student.rangiffler.utils;

import io.qameta.allure.listener.ContainerLifecycleListener;
import io.qameta.allure.listener.TestLifecycleListener;
import io.qameta.allure.model.FixtureResult;
import io.qameta.allure.model.Parameter;
import io.qameta.allure.model.StatusDetails;
import io.qameta.allure.model.StepResult;
import io.qameta.allure.model.TestResult;
import io.qameta.allure.model.TestResultContainer;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Allure-listener: вычищает пароли из результатов ДО записи JSON в {@code allure-results}.
 * <p>
 * Работает в {@code beforeTestWrite} (тест) и {@code beforeContainerWrite} (before/after-фикстуры).
 * Порядок важен: сначала по дереву собираются значения параметров {@code password} (источник секрета),
 * затем они заменяются в именах шагов, параметрах и statusDetails, и только потом сам параметр
 * получает маску. Хеши {@code {bcrypt}…} из SQL-шагов режутся регэкспом.
 * <p>
 * Регистрация — по файлу на каждый интерфейс: {@code META-INF/services/io.qameta.allure.listener.TestLifecycleListener}
 * и {@code ...ContainerLifecycleListener} (Allure 3 грузит их по отдельности).
 * Не покрывает attachments (скриншоты, Playwright trace.zip).
 */
public final class AllureSecretsMask implements TestLifecycleListener, ContainerLifecycleListener {

  static final String MASK = "***";

  private static final Set<String> SECRET_PARAMETERS = Set.of("password");
  private static final Pattern BCRYPT_HASH = Pattern.compile("\\{bcrypt\\}[^'\"\\s,)]+");

  @Override
  public void beforeTestWrite(TestResult result) {
    Set<String> secrets = newSecrets();
    collect(result.getParameters(), result.getSteps(), secrets);
    result.setName(mask(result.getName(), secrets));
    maskItem(result.getParameters(), result.getSteps(), result.getStatusDetails(), secrets);
  }

  @Override
  public void beforeContainerWrite(TestResultContainer container) {
    container.getBefores().forEach(AllureSecretsMask::maskFixture);
    container.getAfters().forEach(AllureSecretsMask::maskFixture);
  }

  private static void maskFixture(FixtureResult fixture) {
    Set<String> secrets = newSecrets();
    collect(fixture.getParameters(), fixture.getSteps(), secrets);
    fixture.setName(mask(fixture.getName(), secrets));
    maskItem(fixture.getParameters(), fixture.getSteps(), fixture.getStatusDetails(), secrets);
  }

  private static Set<String> newSecrets() {
    return new TreeSet<>(Comparator.comparingInt(String::length).reversed().thenComparing(Comparator.naturalOrder()));
  }

  private static void collect(List<Parameter> parameters, List<StepResult> steps, Set<String> secrets) {
    for (Parameter parameter : parameters) {
      if (isSecret(parameter) && parameter.getValue() != null && !parameter.getValue().isBlank()) {
        secrets.add(parameter.getValue());
      }
    }
    for (StepResult step : steps) {
      collect(step.getParameters(), step.getSteps(), secrets);
    }
  }

  private static void maskItem(
      List<Parameter> parameters, List<StepResult> steps, StatusDetails details, Set<String> secrets) {
    for (Parameter parameter : parameters) {
      parameter.setValue(isSecret(parameter) ? MASK : mask(parameter.getValue(), secrets));
    }
    if (details != null) {
      details.setMessage(mask(details.getMessage(), secrets));
      details.setTrace(mask(details.getTrace(), secrets));
    }
    for (StepResult step : steps) {
      step.setName(mask(step.getName(), secrets));
      maskItem(step.getParameters(), step.getSteps(), step.getStatusDetails(), secrets);
    }
  }

  private static boolean isSecret(Parameter parameter) {
    return parameter.getName() != null && SECRET_PARAMETERS.contains(parameter.getName().toLowerCase());
  }

  private static String mask(String text, Set<String> secrets) {
    if (text == null) {
      return null;
    }
    String masked = text;
    for (String secret : secrets) {
      masked = masked.replace(secret, MASK);
    }
    return BCRYPT_HASH.matcher(masked).replaceAll(MASK);
  }
}
