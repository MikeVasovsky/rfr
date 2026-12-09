package io.student.rangiffler.domain;

import java.util.Arrays;
import java.util.List;

/**
 * UI-состояние friendship в строке People: ожидаемые кнопки и плашка Waiting.
 */
public enum FriendStatus {
  NOT_FRIEND(false, PeopleAction.ADD),
  FRIEND(false, PeopleAction.REMOVE),
  INVITATION_SENT(true, PeopleAction.CANCEL),
  INVITATION_RECEIVED(false, PeopleAction.ACCEPT, PeopleAction.DECLINE);

  public static final String WAITING_LABEL = "Waiting...";

  private final boolean waiting;
  private final List<PeopleAction> actions;

  FriendStatus(boolean waiting, PeopleAction... actions) {
    this.waiting = waiting;
    this.actions = List.copyOf(Arrays.asList(actions));
  }

  public boolean waiting() {
    return waiting;
  }

  public List<PeopleAction> actions() {
    return actions;
  }

  public String waitingLabel() {
    return waiting ? WAITING_LABEL : null;
  }

  public List<String> labels() {
    if (waiting) {
      return List.of(WAITING_LABEL, actions.getFirst().title());
    }
    return actions.stream().map(PeopleAction::title).toList();
  }

  @Override
  public String toString() {
    if (waiting) {
      return name() + "{waiting=" + WAITING_LABEL + ", actions=" + actions + "}";
    }
    return name() + "{waiting=false, actions=" + actions + "}";
  }
}
