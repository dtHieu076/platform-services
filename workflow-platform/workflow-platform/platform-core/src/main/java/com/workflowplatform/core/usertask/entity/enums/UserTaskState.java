package com.workflowplatform.core.usertask.entity.enums;

import java.util.Locale;
import java.util.Set;

public enum UserTaskState {
  CREATED("created"),
  ASSIGNED("assigned"), // dùng bởi assign/claim
  CLAIMED("claimed"), // có trong migration CHECK — dùng để tương thích
  COMPLETED("completed"),
  CANCELED("canceled"),
  FAILED("failed");

  private final String dbValue;

  private static final Set<String> ALLOWED =
      Set.of("created", "assigned", "claimed", "completed", "canceled", "failed");

  UserTaskState(String dbValue) {
    this.dbValue = dbValue;
  }

  public String dbValue() {
    return dbValue;
  }

  public boolean isCompleted() {
    return this == COMPLETED;
  }

  public static UserTaskState from(String value) {
    if (value == null || value.isBlank()) {
      return CREATED;
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    if (!ALLOWED.contains(normalized)) {
      throw new IllegalArgumentException("USER_TASK_STATE_UNKNOWN");
    }
    for (UserTaskState state : values()) {
      if (state.dbValue.equals(normalized)) {
        return state;
      }
    }
    throw new IllegalArgumentException("USER_TASK_STATE_UNKNOWN");
  }
}
