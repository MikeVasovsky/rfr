package io.student.rangiffler.domain;

/**
 * Подписи пунктов меню Photo actions на карточке фото.
 */
public enum PhotoAction {
  EDIT("Edit"),
  DELETE("Delete");

  private final String title;

  PhotoAction(String title) {
    this.title = title;
  }

  public String title() {
    return title;
  }

  @Override
  public String toString() {
    return name() + "{title=" + title + "}";
  }
}
