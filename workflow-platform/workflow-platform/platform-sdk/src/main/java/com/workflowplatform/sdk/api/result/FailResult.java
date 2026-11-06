package com.workflowplatform.sdk.api.result;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

public final class FailResult extends JobResult {

  private final String errorMessage;
  private final String errorDetails;
  private final Duration retryBackoff;

  private final String throwableClass;
  private final List<StackTraceFrame> stackTrace;
  private final List<String> logLines;
  private final Long durationMs;

  public FailResult(String errorMessage, String errorDetails, Duration retryBackoff) {
    this(errorMessage, errorDetails, retryBackoff, null, null, null, null);
  }

  public FailResult(
      String errorMessage,
      String errorDetails,
      Duration retryBackoff,
      String throwableClass,
      List<StackTraceFrame> stackTrace,
      List<String> logLines,
      Long durationMs) {
    this.errorMessage = requireNonNull(errorMessage, "errorMessage");
    this.errorDetails = errorDetails;
    this.retryBackoff = validateBackoff(retryBackoff);
    this.throwableClass = throwableClass;
    this.stackTrace = stackTrace == null ? null : List.copyOf(stackTrace);
    this.logLines = logLines == null ? null : List.copyOf(logLines);
    this.durationMs = durationMs;
  }

  public String getErrorMessage() {
    return errorMessage;
  }

  public String getErrorDetails() {
    return errorDetails;
  }

  public Duration getRetryBackoff() {
    return retryBackoff;
  }

  public String getThrowableClass() {
    return throwableClass;
  }

  public List<StackTraceFrame> getStackTrace() {
    return stackTrace;
  }

  public List<String> getLogLines() {
    return logLines;
  }

  public Long getDurationMs() {
    return durationMs;
  }

  public FailResult withRetryBackoff(Duration retryBackoff) {
    return new FailResult(
        errorMessage, errorDetails, retryBackoff, throwableClass, stackTrace, logLines, durationMs);
  }

  public FailResult withErrorDetails(String errorDetails) {
    return new FailResult(
        errorMessage, errorDetails, retryBackoff, throwableClass, stackTrace, logLines, durationMs);
  }

  public FailResult withThrowableClass(String v) {
    return new FailResult(
        errorMessage, errorDetails, retryBackoff, v, stackTrace, logLines, durationMs);
  }

  public FailResult withStackTrace(List<StackTraceFrame> v) {
    return new FailResult(
        errorMessage, errorDetails, retryBackoff, throwableClass, v, logLines, durationMs);
  }

  public FailResult withLogLines(List<String> v) {
    return new FailResult(
        errorMessage, errorDetails, retryBackoff, throwableClass, stackTrace, v, durationMs);
  }

  public FailResult withDurationMs(Long v) {
    return new FailResult(
        errorMessage, errorDetails, retryBackoff, throwableClass, stackTrace, logLines, v);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof FailResult other)) return false;
    return Objects.equals(errorMessage, other.errorMessage)
        && Objects.equals(errorDetails, other.errorDetails)
        && Objects.equals(retryBackoff, other.retryBackoff)
        && Objects.equals(throwableClass, other.throwableClass)
        && Objects.equals(stackTrace, other.stackTrace)
        && Objects.equals(logLines, other.logLines)
        && Objects.equals(durationMs, other.durationMs);
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        errorMessage, errorDetails, retryBackoff, throwableClass, stackTrace, logLines, durationMs);
  }

  @Override
  public String toString() {
    return "FailResult[errorMessage="
        + errorMessage
        + ", hasDetails="
        + (errorDetails != null)
        + ", retryBackoff="
        + retryBackoff
        + ", throwableClass="
        + throwableClass
        + ", stackFrames="
        + (stackTrace == null ? 0 : stackTrace.size())
        + ", logLines="
        + (logLines == null ? 0 : logLines.size())
        + ", durationMs="
        + durationMs
        + "]";
  }

  public record StackTraceFrame(
      String className, String methodName, String fileName, int lineNumber) {}
}
