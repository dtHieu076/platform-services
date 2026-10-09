package com.workflowplatform.sdk.api.exception;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Base class cho lỗi từ Platform (HTTP error envelope hoặc transport failure). Có errorCode,
 * httpStatus, details.
 */
public class PlatformException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  private final int httpStatus;
  private final String errorCode;
  private final List<Object> details;

  public PlatformException(int httpStatus, String errorCode, String message, List<Object> details) {
    super(message);
    this.httpStatus = httpStatus;
    this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
    this.details =
        details == null ? Collections.emptyList() : Collections.unmodifiableList(details);
  }

  public PlatformException(String message, Throwable cause) {
    super(message, cause);
    this.httpStatus = -1;
    this.errorCode = "TRANSPORT_ERROR";
    this.details = Collections.emptyList();
  }

  protected PlatformException(String message) {
    super(message);
    this.httpStatus = -1;
    this.errorCode = "UNKNOWN";
    this.details = Collections.emptyList();
  }

  public int getHttpStatus() {
    return httpStatus;
  }

  public String getErrorCode() {
    return errorCode;
  }

  public List<Object> getDetails() {
    return details;
  }

  @Override
  public String toString() {
    return getClass().getSimpleName()
        + "[httpStatus="
        + httpStatus
        + ", errorCode="
        + errorCode
        + ", message="
        + getMessage()
        + "]";
  }
}
