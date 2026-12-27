package io.student.rangiffler.test.people;

import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.jupiter.annotation.user.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.MyTravelsPage;
import io.student.rangiffler.page.PeopleTab;
import io.student.rangiffler.page.PeoplePage;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.test.BaseUiTest;
import io.student.rangiffler.test.SharedPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * UI-проверки вкладки Income invitations: состав, отсутствие чужих связей, Accept/Decline, пустое состояние.
 */
@UiTest
public class IncomeInvitationsTabTest extends BaseUiTest {

  @Test
  @DisplayName("Без входящих invitations вкладка Income invitations пустая")
  void shouldShowEmptyIncomeInvitations(@User TestUser user) {
    SharedPage.page = page;
    login(user);

    new PeoplePage(SharedPage.page)
        .open()
        .clickIncomeInvitationsTab()
        .checkThatNoUsersYet();
  }

  @Test
  @DisplayName("На Income invitations только заявка с Accept/Decline, без чужих связей")
  void shouldShowOnlyIncomeInvitationWithAcceptDecline(
      @User(friends = 1, incomeInvitations = 1, outcomeInvitations = 1) TestUser user
  ) {
    SharedPage.page = page;
    login(user);

    TestUser friend = user.friends().get(0);
    TestUser income = user.incomeInvitations().get(0);
    TestUser outcome = user.outcomeInvitations().get(0);

    new PeoplePage(SharedPage.page)
        .open()
        .clickIncomeInvitationsTab()
        .checkThatUsersCount(1)
        .checkThatStatus(income.username(), FriendStatus.INVITATION_RECEIVED)
        .checkThatUserAbsent(friend.username())
        .checkThatUserAbsent(outcome.username());
  }

  @Test
  @DisplayName("ARIA snapshot входящей заявки совпадает со строгим шаблоном")
  void incomeRowMatchesAriaSnapshot(@User(incomeInvitations = 1) TestUser user) {
    SharedPage.page = page;
    login(user);

    TestUser income = user.incomeInvitations().getFirst();
    new PeoplePage(SharedPage.page)
        .open()
        .clickIncomeInvitationsTab()
        .checkThatAriaSnapshot(
            income.username(),
            income.profile().firstname(),
            income.profile().surname(),
            income.profile().country(),
            FriendStatus.INVITATION_RECEIVED
        );
  }

  @Test
  @DisplayName("Вкладки People имеют имена, открытая вкладка Income invitations называет свою панель")
  void tabsNameOpenPanel(@User TestUser user) {
    SharedPage.page = page;
    login(user);

    new PeoplePage(SharedPage.page)
        .open()
        .clickIncomeInvitationsTab()
        .checkThatTabsAriaSnapshot(PeopleTab.INCOME_INVITATIONS);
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
