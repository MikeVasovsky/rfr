package io.student.rangiffler.page.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.ScreenshotAnimations;
import com.microsoft.playwright.options.ScreenshotCaret;
import io.qameta.allure.Step;
import io.student.rangiffler.utils.ImagesLoaded;
import io.student.rangiffler.visual.ScreenshotAssertions;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.function.Executable;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.student.rangiffler.utils.LocatorOptions.exactRole;
import static io.student.rangiffler.utils.LocatorOptions.exactText;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Таблица пользователей на People: поиск строки, пустое состояние, количество, лоадер.
 */
public final class PeopleTable {

  private final Page page;
  private static Locator tableRows;
  private final Locator emptyUsersMessage;
  private final Locator loadingUsers;
  private final Locator peopleList;

  public PeopleTable(Page page) {
    this.page = page;
    if (tableRows == null) {
      tableRows = page.getByTestId("people-row");
    }
    this.emptyUsersMessage = page.getByText("There are no users yet", exactText());
    this.loadingUsers = page.getByRole(AriaRole.PROGRESSBAR, exactRole("Loading users"));
    this.peopleList = page.getByRole(AriaRole.TABLE, exactRole("People"))
        .or(page.getByRole(AriaRole.LIST, exactRole("People")));
  }

  @Step("Строка пользователя {username}")
  public PeopleRow row(String username) {
    Locator row = page.getByTestId("people-row")
        .filter(new Locator.FilterOptions()
            .setHas(page.getByText(username, exactText())));
    return new PeopleRow(row);
  }

  @Step("Проверить, что в таблице {expectedCount} пользователей")
  public PeopleTable checkThatUsersCount(int expectedCount) {
    assertThat(tableRows).hasCount(expectedCount);
    return this;
  }

  @Step("Проверить, что в таблице ровно пользователи {usernames}")
  public PeopleTable checkThatPeople(List<String> usernames) {
    assertAll(
        "Таблица People не совпала с ожидаемым составом пользователей: " + usernames,
        Stream.concat(
            Stream.<Executable>of(() -> assertThat(tableRows).hasCount(usernames.size())),
            usernames.stream().<Executable>map(username -> () -> assertThat(rowLocator(username)).isVisible())
        )
    );
    return this;
  }

  @Step("Проверить пустой список пользователей")
  public PeopleTable checkThatNoUsersYet() {
    assertThat(emptyUsersMessage).isVisible();
    return this;
  }

  @Step("Проверить, что на вкладке нет пользователей")
  public PeopleTable checkThatEmpty() {
    return checkThatNoUsersYet();
  }

  @Step("Проверить, что пользователь {username} отсутствует в таблице")
  public PeopleTable checkThatUserAbsent(String username) {
    assertThat(rowLocator(username)).hasCount(0);
    return this;
  }

  @Step("Проверить лоадер пользователей")
  public PeopleTable checkThatLoadingUsers() {
    assertThat(loadingUsers).isVisible();
    return this;
  }

  @Step("Проверить, что лоадер пользователей скрыт")
  public PeopleTable checkThatLoadingUsersHidden() {
    assertThat(loadingUsers).isHidden();
    return this;
  }

  @Step("Проверить скриншот таблицы People по эталону {name}")
  public PeopleTable checkThatScreenshot(String name) {
    assertThat(loadingUsers).isHidden();
    assertThat(peopleList).isVisible();
    ImagesLoaded.await(peopleList);
    byte[] actual = peopleList.screenshot(new Locator.ScreenshotOptions()
        .setAnimations(ScreenshotAnimations.DISABLED)
        .setCaret(ScreenshotCaret.HIDE));
    ScreenshotAssertions.current().assertMatches(name, actual);
    return this;
  }

  private Locator rowLocator(String username) {
    return page.getByTestId("people-row")
        .filter(new Locator.FilterOptions()
            .setHas(page.getByText(username, exactText())));
  }
}
