package io.student.rangiffler.data.fixture.user;

import io.student.rangiffler.data.db.AuthAccount;
import io.student.rangiffler.data.db.Profile;
import io.student.rangiffler.data.fixture.TearDown;
import io.student.rangiffler.model.TestProfile;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.utils.RandomDataUtils;

/**
 * Владелец api-профиля: {@link #ensureFor} для уже существующего пользователя,
 * {@link #createRelated} — новый партнёр с auth+профилем (можно логинить в UI);
 * {@link #close()} удаляет профиль и auth-учётку.
 */
public final class ProfileFixture implements AutoCloseable {

  private final Profile apiProfile;
  private final TearDown tearDown;

  private ProfileFixture(Profile apiProfile, TearDown tearDown) {
    this.apiProfile = apiProfile;
    this.tearDown = tearDown;
  }

  public static Profile ensureFor(TestUser user) {
    Profile profile = Profile.of(user);
    if (profile.exists()) {
      return profile;
    }
    return Profile.create(user, RandomDataUtils.createProfile());
  }

  public static ProfileFixture createRelated() {
    TestUser user = RandomDataUtils.createUser();
    AuthAccount account = AuthAccount.create(user);
    try {
      TestProfile profile = RandomDataUtils.createProfile();
      Profile handle = Profile.create(user, profile);
      return new ProfileFixture(handle, new TearDown()
          .with(handle::delete)
          .with(account::delete));
    } catch (RuntimeException | Error failure) {
      try {
        account.delete();
      } catch (RuntimeException suppressed) {
        failure.addSuppressed(suppressed);
      }
      throw failure;
    }
  }

  public TestUser user() {
    return apiProfile.user();
  }

  @Override
  public void close() {
    tearDown.close();
  }
}
