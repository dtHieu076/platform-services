package com.reportplatform.sdk.exception;

public class ReportPlatformAuthException extends ReportPlatformException {
    public ReportPlatformAuthException(String message) {
        super("UNAUTHORIZED", message);
    }
}
