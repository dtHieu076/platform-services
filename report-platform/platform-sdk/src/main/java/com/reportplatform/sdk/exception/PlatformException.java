package com.reportplatform.sdk.exception;

public class PlatformException extends RuntimeException {
    private final String errorCode;
    private final Object details;

    public PlatformException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.details = null;
    }

    public PlatformException(String errorCode, String message, Object details) {
        super(message);
        this.errorCode = errorCode;
        this.details = details;
    }

    public String getErrorCode() { return errorCode; }
    public Object getDetails() { return details; }
}
