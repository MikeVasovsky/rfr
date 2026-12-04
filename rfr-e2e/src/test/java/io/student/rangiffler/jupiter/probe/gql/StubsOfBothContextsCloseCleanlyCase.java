package io.student.rangiffler.jupiter.probe.gql;

import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

/**
 * Мишень: стабы основного context и сессии снимаются в {@code close()} без ошибок.
 */
@ProbeTarget
@UiTest
public class StubsOfBothContextsCloseCleanlyCase extends BaseUiTest {

  private static final String GET_FRIENDS = "GetFriends";
  private static final String STUB_FRIENDS = "gql/get-friends-with-stub-friend.json";

  @Test
  void stubsOfBothContextsCloseCleanly(
      GqlStubs stubs,
      @Session(useStubs = true) GuestSession guest,
      TestReporter reporter
  ) {
    stubs.shouldReturnBody(GET_FRIENDS, STUB_FRIENDS);
    guest.stubs().orElseThrow().shouldReturnBody(GET_FRIENDS, STUB_FRIENDS);
    reporter.publishEntry("event", "stubs-close-cleanly");
  }
}
