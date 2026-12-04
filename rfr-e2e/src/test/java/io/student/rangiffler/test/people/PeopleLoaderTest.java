package io.student.rangiffler.test.people;

import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.user.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.network.HeldOperation;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.MainPage;
import io.student.rangiffler.page.PeoplePage;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Лоадер вкладки All People: GetPeople на паузе до проверки UI, затем {@link HeldOperation#release()}.
 */
@UiTest
public class PeopleLoaderTest extends BaseUiTest {

  @Test
  @DisplayName("На All People виден лоадер, пока GetPeople на паузе")
  void shouldShowLoaderWhileGetPeopleHeld(@User TestUser user, GqlStubs stubs) {
    new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(user.username(), user.password())
        .clickSignIn()
        .checkThatUserIsAuthorized();

    PeoplePage people = new MainPage(page).clickPeople();

    HeldOperation getPeople = stubs.hold("GetPeople");
    people.clickAllPeopleTab().checkThatLoadingUsers();

    getPeople.release();
    people.checkThatLoadingUsersHidden();
  }
}
