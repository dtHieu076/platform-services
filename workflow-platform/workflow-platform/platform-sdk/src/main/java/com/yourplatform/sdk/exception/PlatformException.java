package com.yourplatform.sdk.exception;

import java.util.List;

/**
 * Thrown whenever the Platform API returns {"success": false, "error": {...}}
 * or the HTTP transport itself fails after exhausting the configured retry policy.
 */
public class PlatformException extends RuntimeException {

    private final int httpStatus;
    private final String errorCode;
    private final List<Object> details;

    public PlatformException(int httpStatus, String errorCode, String message, List<Object> details) {
        super(message);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
        this.details = details;
    }

    public PlatformException(String message, Throwable cause) {
        super(message, cause);
        this.httpStatus = -1;
        this.errorCode = "TRANSPORT_ERROR";
        this.details = List.of();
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
}
