package io.student.rangiffler.jupiter.extension;

import io.student.rangiffler.data.fixture.AllureCountryFixture;
import io.student.rangiffler.data.fixture.CountryFixture;
import io.student.rangiffler.jupiter.annotation.TemporaryCountry;
import net.datafaker.Faker;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.lang.reflect.Parameter;

/**
 * Жизненный цикл временной страны: фикстура кладётся в Store до {@code create()},
 * в тест уходит имя страны, {@code close()} удаляет строку даже при падении подготовки.
 */
public final class CountryExtension implements BeforeEachCallback, ParameterResolver, AfterEachCallback {

  private static final ExtensionContext.Namespace NAMESPACE =
      ExtensionContext.Namespace.create(CountryExtension.class);
  private static final Faker FAKER = new Faker();

  @Override
  public void beforeEach(ExtensionContext context) {
    Parameter[] parameters = context.getRequiredTestMethod().getParameters();
    for (int index = 0; index < parameters.length; index++) {
      if (parameters[index].getAnnotation(TemporaryCountry.class) == null) {
        continue;
      }
      AllureCountryFixture fixture = new AllureCountryFixture(
          new CountryFixture(randomCode(), randomName())
      );
      store(context).put(key(index), fixture);
      fixture.create();
    }
  }

  @Override
  public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
    return parameterContext.isAnnotated(TemporaryCountry.class)
        && String.class.equals(parameterContext.getParameter().getType())
        && extensionContext.getTestMethod()
        .filter(parameterContext.getDeclaringExecutable()::equals)
        .isPresent();
  }

  @Override
  public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
    AllureCountryFixture fixture = store(extensionContext)
        .get(key(parameterContext.getIndex()), AllureCountryFixture.class);
    if (fixture == null) {
      throw new ParameterResolutionException(
          "No country was created for parameter " + parameterContext.getIndex()
              + " of " + extensionContext.getRequiredTestMethod()
      );
    }
    return fixture.country();
  }

  @Override
  public void afterEach(ExtensionContext context) {
    Parameter[] parameters = context.getRequiredTestMethod().getParameters();
    for (int index = 0; index < parameters.length; index++) {
      if (parameters[index].getAnnotation(TemporaryCountry.class) == null) {
        continue;
      }
      AllureCountryFixture fixture = store(context).remove(key(index), AllureCountryFixture.class);
      if (fixture != null) {
        fixture.close();
      }
    }
  }

  private static String randomCode() {
    return "rfr_" + FAKER.regexify("[A-Z0-9]{8}");
  }

  private static String randomName() {
    return "Rfrland " + FAKER.regexify("[A-Za-z]{8}");
  }

  private static String key(int index) {
    return "country-" + index;
  }

  private static ExtensionContext.Store store(ExtensionContext context) {
    return context.getStore(NAMESPACE);
  }
}
