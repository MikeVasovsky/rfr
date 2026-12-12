package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.user.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.page.PeopleTab;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Общая скриншотная проверка People; тема и суффикс эталона задаются {@code @Theme} вложенного класса
 * {@link PeopleVisualTest}.
 */
abstract class AbstractPeopleVisualTest extends BaseUiTest {

  @Test
  @DisplayName("Скриншот таблицы друзей совпадает с эталоном")
  void friendsMatchBaseline(Page page, GqlStubs stubs, @User TestUser user) {
    stubs.shouldReturnBody("GetFriends", "gql/get-friends-with-stub-friend.json");

    PeopleLogin.open(page, user)
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatScreenshot("people-friends-" + getClass().getAnnotation(Theme.class).value());
  }
}
