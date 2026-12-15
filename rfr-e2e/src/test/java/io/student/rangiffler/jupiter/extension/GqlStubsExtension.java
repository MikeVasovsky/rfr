package io.student.rangiffler.jupiter.extension;

import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.lang.reflect.Parameter;
import java.util.Arrays;

/**
 * Инжектит ровно один {@link GqlStubs} основного BrowserContext UI-теста.
 * Стабы dual-сессии — только внутри {@code UserSession}/{@code GuestSession} при {@code @Session(useStubs = true)}.
 */
public final class GqlStubsExtension implements ParameterResolver {

  private static final ExtensionContext.Namespace NAMESPACE =
      ExtensionContext.Namespace.create(GqlStubsExtension.class);
  private static final String KEY = "gql-stubs";

  @Override
  public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
    return parameterContext.getParameter().getType() == GqlStubs.class
        && extensionContext.getTestMethod()
        .filter(parameterContext.getDeclaringExecutable()::equals)
        .isPresent()
        && extensionContext.getTestInstance().filter(BaseUiTest.class::isInstance).isPresent();
  }

  @Override
  public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
    if (gqlStubsCount(extensionContext) > 1) {
      throw new ExtensionConfigurationException(
          "At most one GqlStubs parameter is allowed (main BrowserContext); "
              + "session stubs belong in @Session(useStubs = true) UserSession/GuestSession: "
              + extensionContext.getRequiredTestMethod()
      );
    }
    GqlStubs stubs = GqlStubs.on(
        ((BaseUiTest) extensionContext.getRequiredTestInstance()).context()
    );
    extensionContext.getStore(NAMESPACE).put(KEY, stubs);
    return stubs;
  }

  private static long gqlStubsCount(ExtensionContext extensionContext) {
    return Arrays.stream(extensionContext.getRequiredTestMethod().getParameters())
        .map(Parameter::getType)
        .filter(type -> type == GqlStubs.class)
        .count();
  }
}
