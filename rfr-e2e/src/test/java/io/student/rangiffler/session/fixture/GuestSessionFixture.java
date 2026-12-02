package io.student.rangiffler.session.fixture;

import com.microsoft.playwright.BrowserContext;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.session.GuestSession;

import java.util.Optional;

/**
 * Гостевая сессия: только открытый лендинг, без create пользователя в БД.
 */
public final class GuestSessionFixture implements SessionFixture<GuestSession> {

  private final BrowserContext context;
  private final Optional<GqlStubs> stubs;
  private LandingPage landingPage;

  public GuestSessionFixture(BrowserContext context, boolean useStubs) {
    this.context = context;
    this.stubs = useStubs ? Optional.of(GqlStubs.on(context)) : Optional.empty();
  }

  @Override
  public GuestSession session() {
    if (landingPage == null) {
      throw new IllegalStateException("Guest session was not created");
    }
    return new GuestSession(landingPage, stubs);
  }

  @Override
  public void create() {
    landingPage = new LandingPage(context.newPage()).open();
  }

  @Override
  public void close() {
    stubs.ifPresent(registered -> {
      try {
        registered.close();
      } catch (Exception ignored) {
        // context мог уже закрыться
      }
    });
    try {
      context.close();
    } catch (RuntimeException ignored) {
      // browser мог уже закрыться в BaseUiTest
    }
  }
}
