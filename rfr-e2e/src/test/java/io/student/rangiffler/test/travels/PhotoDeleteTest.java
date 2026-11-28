package io.student.rangiffler.test.travels;

import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.user.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.MyTravelsPage;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Удаление фото на ленте My Travels.
 * Пока feed mock — после reload число фото не уменьшается (ожидаемо красный тест).
 */
@UiTest
public class PhotoDeleteTest extends BaseUiTest {

  private static final int ONLY_MY_PHOTOS = 4;
  private static final String OWN_PHOTO_DESCRIPTION = "Париж!";

  @Test
  @DisplayName("После удаления своего фото и reload на ленте на одно фото меньше")
  void shouldDecreasePhotoCountAfterDeleteAndReload(@User TestUser user) {
    login(user);

    MyTravelsPage travels = new MyTravelsPage(page);
    travels.checkThatPhotoCount(ONLY_MY_PHOTOS);
    travels.photoCard(OWN_PHOTO_DESCRIPTION).clickDelete();
    travels.checkThatNotification(Notification.PHOTO_DELETED)
        .reload()
        .checkThatPhotoCount(ONLY_MY_PHOTOS - 1);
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
