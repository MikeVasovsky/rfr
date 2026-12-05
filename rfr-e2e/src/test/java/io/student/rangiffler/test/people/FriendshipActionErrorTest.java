package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.fixture.user.ProfileFixture;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.user.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.network.GqlErrorType;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.page.PeoplePage;
import io.student.rangiffler.page.PeopleTab;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

/**
 * Ошибка FriendshipAction на Add: серверный текст vs fallback фронта.
 */
@UiTest
@DisplayName("Ошибка FriendshipAction на Add")
class FriendshipActionErrorTest extends BaseUiTest {

  @Test
  @DisplayName("BAD_REQUEST показывает текст сервера в snackbar")
  void badRequestShowsServerText(Page page, GqlStubs stubs, @User TestUser erin, @User TestUser frank) {
    ProfileFixture.ensureFor(frank);
    String serverText = "Invitation to " + frank.username() + " refused " + UUID.randomUUID();
    stubs.error("FriendshipAction", GqlErrorType.BAD_REQUEST, serverText);

    PeoplePage people = PeopleLogin.open(page, erin)
        .openTab(PeopleTab.ALL_PEOPLE)
        .searchPeople(frank.username())
        .checkThatStatus(frank.username(), FriendStatus.NOT_FRIEND);
    people.clickAddUser(frank.username());
    people.checkThatNotification(serverText);
    people.checkThatStatus(frank.username(), FriendStatus.NOT_FRIEND);
  }

  @Test
  @DisplayName("INTERNAL_ERROR показывает общий текст фронта в snackbar")
  void internalErrorShowsFrontText(Page page, GqlStubs stubs, @User TestUser grace, @User TestUser heidi) {
    ProfileFixture.ensureFor(heidi);
    stubs.error(
        "FriendshipAction",
        GqlErrorType.INTERNAL_ERROR,
        "should-not-appear-" + UUID.randomUUID()
    );

    PeoplePage people = PeopleLogin.open(page, grace)
        .openTab(PeopleTab.ALL_PEOPLE)
        .searchPeople(heidi.username())
        .checkThatStatus(heidi.username(), FriendStatus.NOT_FRIEND);
    people.clickAddUser(heidi.username());
    people.checkThatNotification(Notification.INVITATION_NOT_SENT);
    people.checkThatStatus(heidi.username(), FriendStatus.NOT_FRIEND);
  }
}
