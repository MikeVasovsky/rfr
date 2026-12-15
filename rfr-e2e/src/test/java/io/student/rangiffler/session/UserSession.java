package io.student.rangiffler.session;

import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.page.MainPage;

import java.util.Optional;

/**
 * Авторизованная dual UI-сессия: пользователь из фикстуры и {@link MainPage} после UI-login.
 * {@link #stubs()} non-empty только при {@code @Session(useStubs = true)}.
 */
public record UserSession(TestUser user, MainPage mainPage, Optional<GqlStubs> stubs) {
}
