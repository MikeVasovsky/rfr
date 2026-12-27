package io.student.rangiffler.test.profile;

import io.student.rangiffler.jupiter.annotation.TemporaryCountry;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.user.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.MyTravelsPage;
import io.student.rangiffler.page.ProfilePage;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceAccessMode;
import org.junit.jupiter.api.parallel.ResourceLock;

/**
 * Пишущий сценарий справочника стран: временная страна должна появиться в Location профиля.
 */
@UiTest
@ResourceLock(value = "rangiffler-api.country", mode = ResourceAccessMode.READ_WRITE)
public class CountryListWriteTest extends BaseUiTest {

  @Test
  @DisplayName("Новая страна справочника появляется в списке профиля")
  void newCountryAppearsInProfileList(@User TestUser user, @TemporaryCountry String country) {
    login(user);

    new ProfilePage(page)
        .open()
        .openLocationList()
        .checkThatCountryListed(country);
  }

  private void login(TestUser user) {
    new LandingPage(page)
        .open()
        .clickLogin()
        .fillLoginForm(user.username(), user.password())
        .clickSignIn()
        .checkThatUrl(MyTravelsPage.URL);
  }
}
