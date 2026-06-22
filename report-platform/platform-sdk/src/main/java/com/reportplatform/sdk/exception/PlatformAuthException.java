package com.reportplatform.sdk.exception;

public class PlatformAuthException extends PlatformException {
    public PlatformAuthException(String message) {
        super("UNAUTHORIZED", message);
    }
}
