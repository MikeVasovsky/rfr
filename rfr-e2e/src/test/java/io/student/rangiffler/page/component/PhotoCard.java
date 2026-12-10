package io.student.rangiffler.page.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.ScreenshotAnimations;
import com.microsoft.playwright.options.ScreenshotCaret;
import io.qameta.allure.Step;
import io.student.rangiffler.domain.PhotoAction;
import io.student.rangiffler.visual.ScreenshotAssertions;
import org.junit.jupiter.api.function.Executable;

import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.student.rangiffler.utils.LocatorOptions.exactLocatorRole;
import static io.student.rangiffler.utils.LocatorOptions.exactLocatorText;
import static io.student.rangiffler.utils.LocatorOptions.exactRole;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Карточка фото на My Travels: описание, like и меню своих фото внутри одного {@code article}.
 */
public final class PhotoCard {

  private final Locator root;

  public PhotoCard(Locator root) {
    this.root = root;
  }

  @Step("Проверить видимость карточки фото")
  public PhotoCard checkThatVisible() {
    assertThat(root).isVisible();
    return this;
  }

  @Step("Проверить кнопку like")
  public PhotoCard checkThatLikeVisible() {
    assertThat(likeButton()).isVisible();
    return this;
  }

  @Step("Проверить число лайков: {likes}")
  public PhotoCard checkThatLikes(int likes) {
    String label = likes == 1 ? "1 like" : likes + " likes";
    assertAll(
        "Не совпало число лайков на карточке фото: expected=" + likes,
        List.<Executable>of(
            () -> assertThat(likeButton()).isVisible(),
            () -> assertThat(root.getByText(label, exactLocatorText())).isVisible()
        )
    );
    return this;
  }

  @Step("Проверить кнопку Photo actions")
  public PhotoCard checkThatPhotoActionsVisible() {
    assertThat(photoActionsButton()).isVisible();
    return this;
  }

  @Step("Проверить, что меню Photo actions отсутствует")
  public PhotoCard checkThatPhotoActionsAbsent() {
    assertThat(photoActionsButton()).hasCount(0);
    return this;
  }

  @Step("Проверить скриншот карточки фото по эталону {name}")
  public PhotoCard checkThatScreenshot(String name) {
    assertThat(root).isVisible();
    waitForImages(root);
    byte[] actual = root.screenshot(new Locator.ScreenshotOptions()
        .setAnimations(ScreenshotAnimations.DISABLED)
        .setCaret(ScreenshotCaret.HIDE));
    ScreenshotAssertions.current().assertMatches(name, actual);
    return this;
  }

  @Step("Проверить ARIA snapshot карточки: country={country}, description={description}, likes={likesText}, own={own}")
  public PhotoCard checkThatAriaSnapshot(String country, String description, String likesText, boolean own) {
    String expected = own
        ? """
            - article "%s %s":
              - /children: deep-equal
              - img "%s"
              - text: %s
              - button "Photo actions"
              - paragraph: %s
              - button "like"
              - paragraph: %s
            """.formatted(country, description, description, country, description, likesText)
        : """
            - article "%s %s":
              - /children: deep-equal
              - img "%s"
              - text: %s
              - paragraph: %s
              - button "like"
              - paragraph: %s
            """.formatted(country, description, description, country, description, likesText);
    assertThat(root).matchesAriaSnapshot(expected);
    return this;
  }

  @Step("Выбрать в Photo actions: {action}")
  public PhotoCard clickMenuAction(PhotoAction action) {
    photoActionsButton().click();
    root.page().getByRole(AriaRole.MENUITEM, exactRole(action.title())).click();
    return this;
  }

  @Step("Удалить фото")
  public PhotoCard clickDelete() {
    return clickMenuAction(PhotoAction.DELETE);
  }

  private Locator likeButton() {
    return root.getByRole(AriaRole.BUTTON, exactLocatorRole("like"));
  }

  private Locator photoActionsButton() {
    return root.getByRole(AriaRole.BUTTON, exactLocatorRole("Photo actions"));
  }

  private static void waitForImages(Locator root) {
    Locator images = root.locator("img");
    assertThat(images.first()).isVisible();
    images.evaluateAll("""
        imgs => Promise.all(imgs.map(img => {
          if (img.complete && img.naturalWidth > 0) {
            return;
          }
          return new Promise((resolve, reject) => {
            img.addEventListener('load', () => resolve(), { once: true });
            img.addEventListener('error', () => reject(new Error('image failed to load')), { once: true });
          });
        }))
        """);
  }
}
