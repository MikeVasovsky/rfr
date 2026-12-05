package io.student.rangiffler.test.travels;

import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.user.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.network.AwaitedGqlOperation;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.MyTravelsPage;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Удаление фото на ленте My Travels: после delete GetFeed подменяется stub-ответом без удалённого фото.
 */
@UiTest
public class PhotoDeleteTest extends BaseUiTest {

  private static final int ONLY_MY_PHOTOS = 4;
  private static final String DELETED_PHOTO_DESCRIPTION = "Амстердам!";
  private static final String FEED_WITHOUT_AMSTERDAM = "gql/get-feed-without-amsterdam.json";

  @Test
  @Disabled("Демо stub GetFeed: зелёный на mock-ленте, не для suite")
  @DisplayName("После удаления своего фото и reload на ленте на одно фото меньше")
  void shouldDecreasePhotoCountAfterDeleteAndReload(@User TestUser user, GqlStubs stubs) {
    AwaitedGqlOperation.GET_FEED.await(page, () -> login(user));

    MyTravelsPage travels = new MyTravelsPage(page);
    travels.checkThatPhotoCount(ONLY_MY_PHOTOS);
    travels.photoCard(DELETED_PHOTO_DESCRIPTION).clickDelete();
    travels.checkThatNotification(Notification.PHOTO_DELETED);

    stubs.shouldReturnBody("GetFeed", FEED_WITHOUT_AMSTERDAM);
    AwaitedGqlOperation.GET_FEED.await(page, travels::reload);
    travels.checkThatPhotoCount(ONLY_MY_PHOTOS - 1)
        .checkThatPhotoAbsent(DELETED_PHOTO_DESCRIPTION);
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
