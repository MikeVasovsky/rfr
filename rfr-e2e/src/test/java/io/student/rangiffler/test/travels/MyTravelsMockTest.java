package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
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
 * UI-проверки mock-ленты My Travels: переключатель, фильтр страны и меню своих фото.
 * Лента не сохраняется, поэтому тест смотрит только на экран.
 */
@UiTest
public class MyTravelsMockTest extends BaseUiTest {

  private static final int ONLY_MY_PHOTOS = 4;
  private static final int WITH_FRIENDS_PHOTOS = 7;
  private static final String ONLY_MY_COUNTRIES = "4 countries visited";
  private static final String WITH_FRIENDS_COUNTRIES = "7 countries visited";
  private static final String FILTER_COUNTRY = MockPhoto.PARIS.country();

  private static final String[] OWN_DESCRIPTIONS = {
      MockPhoto.AMSTERDAM.description(),
      MockPhoto.PARIS.description(),
      MockPhoto.PETERSBURG.description(),
      MockPhoto.NEW_YORK.description()
  };

  private static final String[] FRIEND_DESCRIPTIONS = {
      MockPhoto.PRAGUE.description(),
      MockPhoto.MUNICH.description(),
      MockPhoto.BANGKOK.description()
  };

  @Test
  @DisplayName("На mock-ленте переключатель меняет число карточек и счётчик стран")
  void shouldChangeFeedWhenTogglingFriends(@User TestUser user) {
    login(user);

    new MyTravelsPage(page)
        .checkThatPhotoCount(ONLY_MY_PHOTOS)
        .checkThatCountriesVisited(ONLY_MY_COUNTRIES);

    new MyTravelsPage(page)
        .clickWithFriends()
        .checkThatPhotoCount(WITH_FRIENDS_PHOTOS)
        .checkThatCountriesVisited(WITH_FRIENDS_COUNTRIES);

    new MyTravelsPage(page)
        .clickOnlyMyTravels()
        .checkThatPhotoCount(ONLY_MY_PHOTOS)
        .checkThatCountriesVisited(ONLY_MY_COUNTRIES);
  }

  @Test
  @DisplayName("На mock-ленте фильтр по стране показывает чип и одну карточку")
  void shouldFilterFeedByCountry(@User TestUser user) {
    login(user);

    new MyTravelsPage(page)
        .checkThatPhotoCount(ONLY_MY_PHOTOS)
        .photoCard(MockPhoto.PARIS.description())
        .checkThatLikes(MockPhoto.PARIS.likes());

    new MyTravelsPage(page)
        .clickVisitedCountries()
        .selectCountry(FILTER_COUNTRY)
        .checkThatCountryFilter(FILTER_COUNTRY)
        .checkThatPhotoCount(1)
        .photoCard(MockPhoto.PARIS.description())
        .checkThatVisible();

    new MyTravelsPage(page)
        .clickResetCountryFilter(FILTER_COUNTRY)
        .checkThatPhotoCount(ONLY_MY_PHOTOS);
  }

  @Test
  @DisplayName("На mock-ленте меню Photo actions есть только у своих фото")
  void shouldShowPhotoActionsOnlyOnOwnPhotos(@User TestUser user) {
    login(user);

    MyTravelsPage travels = new MyTravelsPage(page)
        .clickWithFriends()
        .checkThatPhotoCount(WITH_FRIENDS_PHOTOS);

    for (String description : OWN_DESCRIPTIONS) {
      travels.photoCard(description).checkThatPhotoActionsVisible();
    }

    for (String description : FRIEND_DESCRIPTIONS) {
      travels.photoCard(description).checkThatPhotoActionsAbsent();
    }
  }

  @Test
  @DisplayName("ARIA snapshot карточек mock-ленты совпадает со строгим шаблоном")
  void cardMatchesAriaSnapshot(@User TestUser user) {
    login(user);

    MyTravelsPage travels = new MyTravelsPage(page)
        .clickWithFriends()
        .checkThatPhotoCount(WITH_FRIENDS_PHOTOS);

    for (MockPhoto photo : MockPhoto.values()) {
      travels.photoCard(photo.description())
          .checkThatAriaSnapshot(
              photo.country(),
              photo.description(),
              photo.likesText(),
              photo.own()
          );
    }
  }

  @Test
  @DisplayName("Список посещённых стран открывается как именованный диалог")
  void visitedCountriesOpenAsNamedDialog(Page page, @User TestUser user) {
    login(user);

    new MyTravelsPage(page)
        .checkThatPhotoCount(ONLY_MY_PHOTOS)
        .clickVisitedCountries()
        .checkThatCountriesAriaSnapshot(ONLY_MY_COUNTRIES);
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
