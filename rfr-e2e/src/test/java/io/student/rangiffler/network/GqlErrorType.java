package io.student.rangiffler.network;

/**
 * GraphQL {@code errors[].extensions.classification} в духе Spring {@code ErrorType}.
 */
public enum GqlErrorType {
  BAD_REQUEST,
  NOT_FOUND,
  UNAUTHORIZED,
  FORBIDDEN,
  INTERNAL_ERROR;

  @Override
  public String toString() {
    return name();
  }
}
