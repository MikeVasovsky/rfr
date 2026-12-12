package io.student.rangiffler.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.ScreenshotAnimations;
import com.microsoft.playwright.options.ScreenshotCaret;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.page.component.HeaderComponent;
import io.student.rangiffler.page.component.PhotoDialog;
import io.student.rangiffler.page.component.PhotoCard;
import io.student.rangiffler.page.component.Snackbar;
import io.student.rangiffler.utils.ImagesLoaded;
import io.student.rangiffler.visual.ScreenshotAssertions;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.student.rangiffler.utils.LocatorOptions.exactLocatorRole;
import static io.student.rangiffler.utils.LocatorOptions.exactRole;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Кабинет «My Travels» ({@code /my-travels}): лента фото, счётчик стран и фильтр по стране.
 */
public final class MyTravelsPage {

  public static final String URL = TestConfig.getInstance().frontUrl() + "/my-travels";

  private final Page page;
  private final HeaderComponent header;
  private final Snackbar snackbar;
  private final Locator travelsFilter;
  private final Locator photoCards;
  private final Locator photoFeed;
  private final Locator countriesVisited;
  private final Locator visitedCountriesDialog;
  private final Locator addPhotoButton;

  public MyTravelsPage(Page page) {
    this.page = page;
    this.header = new HeaderComponent(page);
    this.snackbar = new Snackbar(page);
    this.travelsFilter = page.getByRole(AriaRole.GROUP, exactRole("Travels filter"));
    this.photoCards = page.getByRole(AriaRole.ARTICLE);
    this.photoFeed = page.getByTestId("photo-feed");
    this.countriesVisited = page.getByRole(AriaRole.BUTTON)
        .filter(new Locator.FilterOptions().setHasText("visited"));
    this.visitedCountriesDialog = page.getByRole(AriaRole.DIALOG, exactRole("Photos per country"));
    this.addPhotoButton = page.getByRole(AriaRole.BUTTON, exactRole("Add photo"));
  }

  @Step("Открыть страницу My Travels")
  public MyTravelsPage open() {
    page.navigate(URL);
    return this;
  }

  @Step("Проверить URL: {expectedUrl}")
  public MyTravelsPage checkThatUrl(String expectedUrl) {
    assertThat(page).hasURL(expectedUrl);
    return this;
  }

  @Step("Проверить, что пользователь авторизован")
  public MyTravelsPage checkThatUserIsAuthorized() {
    header.checkThatLogoutIsVisible();
    return this;
  }

  @Step("Открыть профиль через шапку")
  public ProfilePage clickProfile() {
    return header.clickProfile();
  }

  @Step("Показать только свои путешествия")
  public MyTravelsPage clickOnlyMyTravels() {
    travelsFilter.getByRole(AriaRole.BUTTON, exactLocatorRole("Only my travels")).click();
    return this;
  }

  @Step("Показать путешествия с друзьями")
  public MyTravelsPage clickWithFriends() {
    travelsFilter.getByRole(AriaRole.BUTTON, exactLocatorRole("With friends")).click();
    return this;
  }

  @Step("Проверить, что на ленте {expectedCount} фото")
  public MyTravelsPage checkThatPhotoCount(int expectedCount) {
    assertThat(photoCards).hasCount(expectedCount);
    return this;
  }

  @Step("Проверить отсутствие фото с описанием {description}")
  public MyTravelsPage checkThatPhotoAbsent(String description) {
    assertThat(photoCards.filter(new Locator.FilterOptions().setHasText(description))).hasCount(0);
    return this;
  }

  @Step("Проверить уведомление на My Travels: {notification}")
  public MyTravelsPage checkThatNotification(Notification notification) {
    snackbar.checkThatShown(notification);
    return this;
  }

  @Step("Перезагрузить страницу My Travels")
  public MyTravelsPage reload() {
    page.reload();
    return this;
  }

  @Step("Карточка фото с описанием {description}")
  public PhotoCard photoCard(String description) {
    Locator card = photoCards.filter(new Locator.FilterOptions().setHasText(description));
    return new PhotoCard(card);
  }

  @Step("Проверить скриншот ленты фото по эталону {name}")
  public MyTravelsPage checkThatCardsScreenshot(String name) {
    assertThat(photoFeed).isVisible();
    assertThat(photoCards.first()).isVisible();
    waitForImages(photoFeed);
    byte[] actual = photoFeed.screenshot(new Locator.ScreenshotOptions()
        .setAnimations(ScreenshotAnimations.DISABLED)
        .setCaret(ScreenshotCaret.HIDE));
    ScreenshotAssertions.current().assertMatches(name, actual);
    return this;
  }

  @Step("Проверить счётчик стран: {label}")
  public MyTravelsPage checkThatCountriesVisited(String label) {
    assertThat(countriesVisited).hasText(label);
    return this;
  }

  @Step("Открыть список посещённых стран")
  public MyTravelsPage clickVisitedCountries() {
    countriesVisited.click();
    return this;
  }

  @Step("Выбрать страну {countryName}")
  public MyTravelsPage selectCountry(String countryName) {
    visitedCountriesDialog
        .getByRole(AriaRole.BUTTON, exactLocatorRole(countryName))
        .click();
    return this;
  }

  @Step("Проверить ARIA snapshot списка стран: кнопка {label}")
  public MyTravelsPage checkThatCountriesAriaSnapshot(String label) {
    assertAll(
        "Список посещённых стран не открыт как именованный диалог для кнопки " + label,
        () -> assertThat(countriesVisited).hasText(label),
        () -> assertThat(countriesVisited).hasAttribute("aria-haspopup", "dialog"),
        () -> assertThat(countriesVisited).hasAttribute("aria-expanded", "true"),
        () -> assertThat(visitedCountriesDialog).matchesAriaSnapshot("""
            - dialog "Photos per country":
              - /children: deep-equal
              - heading "Photos per country" [level=6]
              - list:
                - /children: contain
                - listitem
            """)
    );
    return this;
  }

  @Step("Открыть диалог Add photo")
  public PhotoDialog clickAddPhoto() {
    addPhotoButton.click();
    return new PhotoDialog(page);
  }

  @Step("Проверить фильтр страны {countryName}")
  public MyTravelsPage checkThatCountryFilter(String countryName) {
    assertThat(countryFilterChip(countryName)).isVisible();
    return this;
  }

  @Step("Сбросить фильтр страны {countryName}")
  public MyTravelsPage clickResetCountryFilter(String countryName) {
    countryFilterChip(countryName)
        .getByRole(AriaRole.BUTTON, exactLocatorRole("Reset country filter"))
        .click();
    return this;
  }

  private Locator countryFilterChip(String countryName) {
    return page.getByRole(AriaRole.BUTTON, exactRole("Country filter: " + countryName));
  }

  private static void waitForImages(Locator root) {
    assertThat(root.locator("img").first()).isVisible();
    ImagesLoaded.await(root);
  }
}
