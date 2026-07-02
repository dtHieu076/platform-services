package com.yourplatform.sdk.exception;

import java.util.List;

/** Thrown on 401 INVALID_API_KEY / CREDENTIAL_EXPIRED or 403 SERVICE_NOT_AUTHORIZED responses. */
public class PlatformAuthException extends PlatformException {

    public PlatformAuthException(int httpStatus, String errorCode, String message) {
        super(httpStatus, errorCode, message, List.of());
    }
}
