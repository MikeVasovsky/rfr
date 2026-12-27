package io.student.rangiffler.jupiter.annotation;

import io.student.rangiffler.jupiter.extension.CountryExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Параметр теста — имя временной страны справочника.
 * {@link CountryExtension} создаёт строку до теста и удаляет после.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(CountryExtension.class)
public @interface TemporaryCountry {
}
