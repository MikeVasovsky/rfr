package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.user.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.page.PeopleTab;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Изоляция GraphQL-стабов: route основного BrowserContext и {@code @Session} не пересекаются.
 */
@UiTest
public class GqlStubsIsolationTest extends BaseUiTest {

  private static final String GET_FRIENDS = "GetFriends";
  private static final String STUB_FRIENDS = "gql/get-friends-with-stub-friend.json";
  private static final String STUB_FRIEND = "gql_stub_friend";

  @Test
  @DisplayName("Стаб GetFriends в сессии не влияет на основной context")
  void sessionStubStaysInSession(
      Page page,
      @User(friends = 1) TestUser alice,
      @Session(useStubs = true) @User(friends = 1) UserSession bob
  ) {
    bob.stubs().orElseThrow().shouldReturnBody(GET_FRIENDS, STUB_FRIENDS);

    PeopleLogin.open(page, alice)
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatPeople(List.of(alice.friends().getFirst().username()));

    bob.mainPage()
        .clickPeople()
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatPeople(List.of(STUB_FRIEND));
  }

  @Test
  @DisplayName("Стаб GetFriends в основном context не влияет на сессию")
  void mainStubStaysInMainContext(
      Page page,
      GqlStubs stubs,
      @User(friends = 1) TestUser alice,
      @Session(useStubs = true) @User(friends = 1) UserSession bob
  ) {
    stubs.shouldReturnBody(GET_FRIENDS, STUB_FRIENDS);

    PeopleLogin.open(page, alice)
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatPeople(List.of(STUB_FRIEND));

    bob.mainPage()
        .clickPeople()
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatPeople(List.of(bob.user().friends().getFirst().username()));
  }
}
