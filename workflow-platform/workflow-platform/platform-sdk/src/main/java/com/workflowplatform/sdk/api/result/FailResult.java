package com.workflowplatform.sdk.api.result;

import java.time.Duration;
import java.util.Objects;

public final class FailResult extends JobResult {

  private final String errorMessage;
  private final String errorDetails;
  private final Duration retryBackoff;

  public FailResult(String errorMessage, String errorDetails, Duration retryBackoff) {
    this.errorMessage = requireNonNull(errorMessage, "errorMessage");
    this.errorDetails = errorDetails;
    this.retryBackoff = validateBackoff(retryBackoff);
  }

  // --- Getter ---

  public String getErrorMessage() {
    return errorMessage;
  }

  public String getErrorDetails() {
    return errorDetails;
  }

  public Duration getRetryBackoff() {
    return retryBackoff;
  }

  // --- With-er (trả bản mới, giữ nguyên các field còn lại) ---

  public FailResult withRetryBackoff(Duration retryBackoff) {
    return new FailResult(errorMessage, errorDetails, retryBackoff);
  }

  public FailResult withErrorDetails(String errorDetails) {
    return new FailResult(errorMessage, errorDetails, retryBackoff);
  }

  // --- Object contract ---

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof FailResult)) {
      return false;
    }
    FailResult other = (FailResult) o;
    return Objects.equals(errorMessage, other.errorMessage)
        && Objects.equals(errorDetails, other.errorDetails)
        && Objects.equals(retryBackoff, other.retryBackoff);
  }

  @Override
  public int hashCode() {
    return Objects.hash(errorMessage, errorDetails, retryBackoff);
  }

  @Override
  public String toString() {
    return "FailResult[errorMessage="
        + errorMessage
        + ", hasDetails="
        + (errorDetails != null)
        + ", retryBackoff="
        + retryBackoff
        + "]";
  }
}
