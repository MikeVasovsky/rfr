package io.student.rangiffler.test.travels;

import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.user.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.MyTravelsPage;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Скриншотные проверки mock-ленты My Travels: одна карточка и сетка фото.
 */
@UiTest
public class MyTravelsVisualTest extends BaseUiTest {

  private static final int ONLY_MY_PHOTOS = 4;

  @Test
  @DisplayName("Скриншот карточки Paris совпадает с эталоном")
  void parisCardMatchesBaseline(@User TestUser user) {
    login(user);

    new MyTravelsPage(page)
        .checkThatPhotoCount(ONLY_MY_PHOTOS)
        .photoCard(MockPhoto.PARIS.description())
        .checkThatScreenshot("travels-card-paris");
  }

  @Test
  @DisplayName("Скриншот ленты своих фото совпадает с эталоном")
  void ownCardsMatchBaseline(@User TestUser user) {
    login(user);

    new MyTravelsPage(page)
        .checkThatPhotoCount(ONLY_MY_PHOTOS)
        .checkThatCardsScreenshot("travels-cards");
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
