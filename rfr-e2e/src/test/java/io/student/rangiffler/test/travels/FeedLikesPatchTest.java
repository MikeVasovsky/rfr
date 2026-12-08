package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.user.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.MyTravelsPage;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Точечная подмена likes.total в GetFeed: патч виден только на выбранной карточке.
 */
@UiTest
@DisplayName("Подмена лайков в ответе GetFeed")
class FeedLikesPatchTest extends BaseUiTest {

  @Test
  @DisplayName("Подменённое число лайков видно только на своей карточке")
  void patchedLikesStayOnTheirCard(Page page, GqlStubs stubs, @User TestUser user) {
    int likes;
    do {
      likes = ThreadLocalRandom.current().nextInt(11, 9973);
    } while (likes % 10 == 0);
    stubs.shouldPatchBody(
        "GetFeed",
        "$.data.feed.photos.edges[?(@.node.description == '" + MockPhoto.PARIS.description()
            + "')].node.likes.total",
        likes
    );

    MyTravelsPage travels = login(user);
    travels.photoCard(MockPhoto.PARIS.description()).checkThatLikes(likes);
    travels.photoCard(MockPhoto.NEW_YORK.description()).checkThatLikes(MockPhoto.NEW_YORK.likes());
  }

  private MyTravelsPage login(TestUser user) {
    new LandingPage(page)
        .open()
        .clickLogin()
        .fillLoginForm(user.username(), user.password())
        .clickSignIn()
        .checkThatUrl(MyTravelsPage.URL);
    return new MyTravelsPage(page);
  }
}
