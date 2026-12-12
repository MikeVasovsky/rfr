package io.student.rangiffler.page.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.student.rangiffler.utils.LocatorOptions.exactLocatorRole;
import static io.student.rangiffler.utils.LocatorOptions.exactRole;

/**
 * Диалог Add photo на My Travels: сохранение и состояние ошибки без картинки.
 */
public final class PhotoDialog {

  private final Locator root;
  private final Locator saveButton;

  public PhotoDialog(Page page) {
    this.root = page.getByRole(AriaRole.DIALOG, exactRole("Add photo"));
    this.saveButton = root.getByRole(AriaRole.BUTTON, exactLocatorRole("Save"));
  }

  @Step("Нажать Save в диалоге Add photo")
  public PhotoDialog clickSave() {
    saveButton.click();
    return this;
  }

  @Step("Проверить ARIA snapshot диалога Add photo без картинки: country={country}")
  public PhotoDialog checkThatMissingImageAriaSnapshot(String country) {
    String expected = """
        - dialog "Add photo":
          - /children: deep-equal
          - heading "Add photo" [level=2]
          - button "Upload new image"
          - alert: Please upload an image
          - text: Country
          - combobox "Country":
            - img "%s"
            - text: %s
          - text: Description
          - textbox "Description":
            - /placeholder: About this photo
          - button "Save"
          - button "Close"
        """.formatted(country, country);
    assertThat(root).matchesAriaSnapshot(expected);
    return this;
  }
}
