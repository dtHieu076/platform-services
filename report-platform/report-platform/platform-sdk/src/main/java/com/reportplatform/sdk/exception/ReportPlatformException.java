package com.reportplatform.sdk.exception;

public class ReportPlatformException extends RuntimeException {
    private final String errorCode;
    private final Object details;

    public ReportPlatformException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.details = null;
    }

    public ReportPlatformException(String errorCode, String message, Object details) {
        super(message);
        this.errorCode = errorCode;
        this.details = details;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public Object getDetails() {
        return details;
    }
}
