package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.user.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.MyTravelsPage;
import io.student.rangiffler.test.BaseUiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * UI-проверки диалога Add photo: доступность ошибки загрузки картинки.
 */
@UiTest
public class AddPhotoDialogTest extends BaseUiTest {

  private static final String DEFAULT_COUNTRY = "Russian Federation";

  @Test
  @DisplayName("Save без картинки объявляет ошибку загрузки через alert и связывает её с кнопкой")
  void saveWithoutImageAnnouncesUploadError(Page page, @User TestUser user) {
    login(user);

    new MyTravelsPage(page)
        .clickAddPhoto()
        .clickSave()
        .checkThatMissingImageAriaSnapshot(DEFAULT_COUNTRY);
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
