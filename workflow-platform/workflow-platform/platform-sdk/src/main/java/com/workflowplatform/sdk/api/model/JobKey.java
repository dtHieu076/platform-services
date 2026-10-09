package com.workflowplatform.sdk.api.model;

import java.util.Objects;

/**
 * Wrapper cho long ID của Zeebe. Tránh nhầm lẫn giữa các loại key khác (processInstanceKey,
 * elementInstanceKey)
 */
public final class JobKey {

  private final long value;

  private JobKey(long value) {
    this.value = value;
  }

  public static JobKey of(long value) {
    if (value <= 0L) {
      throw new IllegalArgumentException("Job key must be positive, got: " + value);
    }
    return new JobKey(value);
  }

  public long asLong() {
    return value;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof JobKey)) {
      return false;
    }
    JobKey other = (JobKey) o;
    return this.value == other.value;
  }

  @Override
  public int hashCode() {
    return Objects.hash(value);
  }

  @Override
  public String toString() {
    return "JobKey[" + value + "]";
  }
}
