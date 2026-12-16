package io.student.rangiffler.utils;

import io.qameta.allure.model.Parameter;

import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * Мелкие помощники для моделей Allure: параметры и стектрейс в строку.
 */
public final class AllureSupport {

  private AllureSupport() {
  }

  public static Parameter parameter(String name, String value) {
    return new Parameter().setName(name).setValue(value);
  }

  public static String trace(Throwable error) {
    StringWriter out = new StringWriter();
    error.printStackTrace(new PrintWriter(out));
    return out.toString();
  }
}
