package io.student.rangiffler.page.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.domain.PeopleAction;
import org.junit.jupiter.api.function.Executable;

import java.util.ArrayList;
import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.student.rangiffler.utils.LocatorOptions.exactLocatorRole;
import static io.student.rangiffler.utils.LocatorOptions.exactLocatorText;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Строка таблицы People: проверки и действия по статусу friendship.
 */
public final class PeopleRow {

  private final Locator root;

  public PeopleRow(Locator root) {
    this.root = root;
  }

  @Step("Проверить видимость строки пользователя")
  public PeopleRow checkThatVisible() {
    assertThat(root).isVisible();
    return this;
  }

  @Step("Проверить статус friendship: {status}")
  public PeopleRow checkThatStatus(FriendStatus status) {
    List<Executable> checks = new ArrayList<>();
    checks.add(() -> assertThat(root).isVisible());
    for (PeopleAction action : status.actions()) {
      checks.add(() -> assertThat(button(action)).isVisible());
    }
    if (status.waiting()) {
      checks.add(() -> assertThat(root.getByText(status.waitingLabel(), exactLocatorText())).isVisible());
    }
    assertAll("Не совпал ожидаемый статус friendship в строке People: " + status, checks);
    return this;
  }

  @Step("Проверить ARIA snapshot строки: {username} / {firstname} / {surname} / {location} / {status}")
  public PeopleRow checkThatAriaSnapshot(
      String username,
      String firstname,
      String surname,
      String location,
      FriendStatus status
  ) {
    return checkThatAriaSnapshot(username, firstname, surname, location, status.labels());
  }

  @Step("Проверить ARIA snapshot строки: {username} / {firstname} / {surname} / {location} / actions={actionLabels}")
  public PeopleRow checkThatAriaSnapshot(
      String username,
      String firstname,
      String surname,
      String location,
      List<String> actionLabels
  ) {
    assertThat(root).matchesAriaSnapshot(
        ariaSnapshotTemplate(username, firstname, surname, location, actionLabels)
    );
    return this;
  }

  @Step("Нажать Remove")
  public PeopleRow clickRemove() {
    button(PeopleAction.REMOVE).click();
    return this;
  }

  @Step("Нажать Accept")
  public PeopleRow clickAccept() {
    button(PeopleAction.ACCEPT).click();
    return this;
  }

  @Step("Нажать Decline")
  public PeopleRow clickDecline() {
    button(PeopleAction.DECLINE).click();
    return this;
  }

  @Step("Нажать Cancel")
  public PeopleRow clickCancel() {
    button(PeopleAction.CANCEL).click();
    return this;
  }

  @Step("Нажать Add")
  public PeopleRow clickAdd() {
    button(PeopleAction.ADD).click();
    return this;
  }

  private Locator button(PeopleAction action) {
    return root.getByRole(AriaRole.BUTTON, exactLocatorRole(action.title()));
  }

  private static String ariaSnapshotTemplate(
      String username,
      String firstname,
      String surname,
      String location,
      List<String> actionLabels
  ) {
    String actionsCellName = String.join(" ", actionLabels);
    String rowName = "%s %s %s %s %s".formatted(username, firstname, surname, location, actionsCellName);
    StringBuilder actionsChildren = new StringBuilder();
    int index = 0;
    if (!actionLabels.isEmpty() && FriendStatus.WAITING_LABEL.equals(actionLabels.getFirst())) {
      actionsChildren.append("\n    - text: ").append(FriendStatus.WAITING_LABEL);
      index = 1;
    }
    for (; index < actionLabels.size(); index++) {
      actionsChildren.append("\n    - button \"").append(actionLabels.get(index)).append('"');
    }
    return """
        - row "%s":
          - /children: deep-equal
          - cell
          - rowheader "%s"
          - cell "%s"
          - cell "%s"
          - cell "%s"
          - cell "%s":%s
        """.formatted(
        rowName,
        username,
        firstname,
        surname,
        location,
        actionsCellName,
        actionsChildren
    );
  }
}
