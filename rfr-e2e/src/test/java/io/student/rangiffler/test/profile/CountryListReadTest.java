package io.student.rangiffler.test.profile;

import io.student.rangiffler.data.db.Country;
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
 * Читающий сценарий справочника стран: число пунктов Location совпадает с таблицей {@code country}.
 */
@UiTest
@ResourceLock(value = "rangiffler-api.country", mode = ResourceAccessMode.READ)
public class CountryListReadTest extends BaseUiTest {

  @Test
  @DisplayName("Список стран профиля совпадает со справочником")
  void profileCountryListMatchesCatalog(@User TestUser user) {
    login(user);

    ProfilePage profile = new ProfilePage(page)
        .open()
        .openLocationList()
        .checkThatCountryListed("Canada");
    profile.checkThatCountriesCount(Country.count());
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
