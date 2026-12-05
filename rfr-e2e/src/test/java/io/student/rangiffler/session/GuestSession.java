package io.student.rangiffler.session;

import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.page.LandingPage;

import java.util.Optional;

/**
 * Гостевая dual UI-сессия: открытый лендинг без UI-login и без create в БД.
 * {@link #stubs()} non-empty только при {@code @Session(useStubs = true)}.
 */
public record GuestSession(LandingPage landingPage, Optional<GqlStubs> stubs) {
}
