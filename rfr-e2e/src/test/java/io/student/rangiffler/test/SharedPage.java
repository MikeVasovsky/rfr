package io.student.rangiffler.test;

import com.microsoft.playwright.Page;

/**
 * Общее static-поле {@link Page} на всю JVM: эксперимент Б1, в рабочий код не оставлять.
 */
public final class SharedPage {

  public static Page page;

  private SharedPage() {
  }
}
