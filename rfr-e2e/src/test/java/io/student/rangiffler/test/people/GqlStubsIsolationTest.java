package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.user.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.page.PeoplePage;
import io.student.rangiffler.page.PeopleTab;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.student.rangiffler.network.AwaitedGqlOperation.GET_PEOPLE;

/**
 * Изоляция GraphQL-стабов: route основного BrowserContext и {@code @Session} не пересекаются.
 */
@UiTest
public class GqlStubsIsolationTest extends BaseUiTest {

  private static final String STUB_PEOPLE = "gql/get-people-with-stub-friend.json";
  private static final String STUB_FRIEND = "gql_stub_friend";

  @Test
  @DisplayName("Стаб GetPeople в сессии не влияет на основной context")
  void sessionStubStaysInSession(
      Page page,
      @User(friends = 1) TestUser alice,
      @Session(useStubs = true) @User(friends = 1) UserSession bob
  ) {
    bob.stubs().orElseThrow().shouldReturnBody(GET_PEOPLE.operationName(), STUB_PEOPLE);

    String aliceFriend = alice.friends().getFirst().username();
    PeoplePage alicePeople = PeopleLogin.open(page, alice);
    GET_PEOPLE.await(page, () -> alicePeople.openTab(PeopleTab.ALL_PEOPLE));
    GET_PEOPLE.await(page, () -> alicePeople.searchPeople(aliceFriend));
    alicePeople.table().checkThatPeople(List.of(aliceFriend));

    PeoplePage bobPeople = bob.mainPage().clickPeople();
    GET_PEOPLE.await(bob.mainPage().page(), () -> bobPeople.openTab(PeopleTab.ALL_PEOPLE));
    bobPeople.table().checkThatPeople(List.of(STUB_FRIEND));
  }

  @Test
  @DisplayName("Стаб GetPeople в основном context не влияет на сессию")
  void mainStubStaysInMainContext(
      Page page,
      GqlStubs stubs,
      @User(friends = 1) TestUser alice,
      @Session(useStubs = true) @User(friends = 1) UserSession bob
  ) {
    stubs.shouldReturnBody(GET_PEOPLE.operationName(), STUB_PEOPLE);

    PeoplePage alicePeople = PeopleLogin.open(page, alice);
    GET_PEOPLE.await(page, () -> alicePeople.openTab(PeopleTab.ALL_PEOPLE));
    alicePeople.table().checkThatPeople(List.of(STUB_FRIEND));

    String bobFriend = bob.user().friends().getFirst().username();
    PeoplePage bobPeople = bob.mainPage().clickPeople();
    GET_PEOPLE.await(bob.mainPage().page(), () -> bobPeople.openTab(PeopleTab.ALL_PEOPLE));
    GET_PEOPLE.await(bob.mainPage().page(), () -> bobPeople.searchPeople(bobFriend));
    bobPeople.table().checkThatPeople(List.of(bobFriend));
  }
}
