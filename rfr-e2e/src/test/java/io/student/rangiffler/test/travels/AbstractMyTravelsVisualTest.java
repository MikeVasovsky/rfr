package io.student.rangiffler.test.travels;

import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.user.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.MyTravelsPage;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Общие скриншотные проверки My Travels; тема и суффикс эталона задаются {@code @Theme} вложенного класса
 * {@link MyTravelsVisualTest}.
 */
abstract class AbstractMyTravelsVisualTest extends BaseUiTest {

  private static final int ONLY_MY_PHOTOS = 4;

  @Test
  @DisplayName("Скриншот карточки Paris совпадает с эталоном")
  void parisCardMatchesBaseline(@User TestUser user) {
    login(user);

    new MyTravelsPage(page)
        .checkThatPhotoCount(ONLY_MY_PHOTOS)
        .photoCard(MockPhoto.PARIS.description())
        .checkThatScreenshot(baseline("travels-card-paris"));
  }

  @Test
  @DisplayName("Скриншот ленты своих фото совпадает с эталоном")
  void ownCardsMatchBaseline(@User TestUser user) {
    login(user);

    new MyTravelsPage(page)
        .checkThatPhotoCount(ONLY_MY_PHOTOS)
        .checkThatCardsScreenshot(baseline("travels-cards"));
  }

  private String baseline(String name) {
    return name + "-" + getClass().getAnnotation(Theme.class).value();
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
