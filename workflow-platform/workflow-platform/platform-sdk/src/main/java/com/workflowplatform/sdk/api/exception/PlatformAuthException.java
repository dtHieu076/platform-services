package com.workflowplatform.sdk.api.exception;

import java.util.List;

/**
 * Authentication or authorization failure returned by the Platform.
 *
 * <p>
 * Thrown for HTTP 401 (invalid/expired credentials) and HTTP 403
 * (authenticated but not authorized), typically triggered by these backend
 * error codes:
 * <ul>
 * <li>{@code INVALID_API_KEY}</li>
 * <li>{@code CREDENTIAL_EXPIRED}</li>
 * <li>{@code SERVICE_NOT_AUTHORIZED}</li>
 * <li>{@code ACCESS_DENIED}</li>
 * </ul>
 *
 * <p>
 * <b>Retry policy:</b> auth failures are NEVER retried by the SDK.
 * The circuit breaker (US-067) treats this class as terminal and stops
 * the affected worker immediately, forcing the operator to re-issue a
 * valid credential.
 */
public class PlatformAuthException extends PlatformException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs an auth exception from a Platform 401/403 response.
     *
     * @param httpStatus 401 or 403
     * @param errorCode  backend error code (e.g. "INVALID_API_KEY")
     * @param message    human-readable message
     */
    public PlatformAuthException(int httpStatus, String errorCode, String message) {
        super(httpStatus, errorCode, message, List.of());
    }
}