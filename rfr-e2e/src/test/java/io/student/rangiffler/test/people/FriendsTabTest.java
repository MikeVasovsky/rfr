package io.student.rangiffler.test.people;

import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.jupiter.annotation.user.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.MyTravelsPage;
import io.student.rangiffler.page.PeoplePage;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.test.BaseUiTest;
import io.student.rangiffler.test.SharedPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * UI-проверки вкладки Friends на People: состав, отсутствие чужих связей, Remove, пустое состояние.
 */
@UiTest
public class FriendsTabTest extends BaseUiTest {

  @Test
  @DisplayName("Без друзей вкладка Friends пустая")
  void shouldShowEmptyFriends(@User TestUser user) {
    SharedPage.page = page;
    login(user);

    new PeoplePage(SharedPage.page)
        .open()
        .clickFriendsTab()
        .checkThatNoUsersYet();
  }

  @Test
  @DisplayName("На Friends только друг с Remove, без чужих invitations")
  void shouldShowOnlyFriendWithRemove(
      @User(friends = 1, incomeInvitations = 1, outcomeInvitations = 1) TestUser user
  ) {
    SharedPage.page = page;
    login(user);

    TestUser friend = user.friends().get(0);
    TestUser income = user.incomeInvitations().get(0);
    TestUser outcome = user.outcomeInvitations().get(0);

    new PeoplePage(SharedPage.page)
        .open()
        .clickFriendsTab()
        .checkThatUsersCount(1)
        .checkThatStatus(friend.username(), FriendStatus.FRIEND)
        .checkThatUserAbsent(income.username())
        .checkThatUserAbsent(outcome.username());
  }

  @Test
  @DisplayName("ARIA snapshot строки друга на Friends совпадает со строгим шаблоном")
  void friendRowMatchesAriaSnapshot(@User(friends = 1) TestUser user) {
    SharedPage.page = page;
    login(user);

    TestUser friend = user.friends().getFirst();
    new PeoplePage(SharedPage.page)
        .open()
        .clickFriendsTab()
        .checkThatAriaSnapshot(
            friend.username(),
            friend.profile().firstname(),
            friend.profile().surname(),
            friend.profile().country(),
            FriendStatus.FRIEND
        );
  }

  private void login(TestUser user) {
    new LandingPage(SharedPage.page)
        .open()
        .clickLogin()
        .fillLoginForm(user.username(), user.password())
        .clickSignIn()
        .checkThatUrl(MyTravelsPage.URL);
  }
}
