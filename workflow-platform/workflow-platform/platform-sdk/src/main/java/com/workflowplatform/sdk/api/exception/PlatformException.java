package com.workflowplatform.sdk.api.exception;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Base exception for every error originating from the Workflow Platform.
 *
 * <p>
 * Thrown whenever:
 * <ul>
 * <li>the Platform API returns {@code {"success": false, "error": {...}}}
 * (see API spec section 1.3 error envelope);</li>
 * <li>the HTTP transport itself fails after exhausting the configured
 * retry policy (e.g. network I/O error, DNS failure).</li>
 * </ul>
 *
 * <p>
 * All PlatformException subclasses carry a stable {@link #getErrorCode()}
 * (matching the backend's {@code ErrorCode} enum) so callers can react
 * programmatically without parsing the message string.
 *
 * <p>
 * <b>Not to be confused with {@link BpmnErrorException}</b>, which
 * represents an intentional business-level BPMN error and does NOT extend
 * this class.
 */
public class PlatformException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * HTTP status code returned by the Platform, or -1 for transport-level errors.
     */
    private final int httpStatus;

    /**
     * Stable error code (e.g. "PROCESS_NOT_FOUND", "ENGINE_UNAVAILABLE").
     * For transport-level failures the value is {@code "TRANSPORT_ERROR"}.
     */
    private final String errorCode;

    /**
     * Additional structured details attached to the error envelope
     * ({@code error.details} array in the API spec). Always non-null;
     * empty list when no details were provided.
     */
    private final List<Object> details;

    /**
     * Constructs a PlatformException from a Platform API error response.
     *
     * @param httpStatus HTTP status code (e.g. 404, 503)
     * @param errorCode  stable error code string; must not be null
     * @param message    human-readable message; may be null
     * @param details    structured details; null is treated as an empty list
     */
    public PlatformException(int httpStatus, String errorCode, String message, List<Object> details) {
        super(message);
        this.httpStatus = httpStatus;
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
        this.details = details == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(details);
    }

    /**
     * Constructs a PlatformException wrapping a lower-level transport failure
     * (network I/O error, timeout, malformed response, ...).
     *
     * <p>
     * Sets {@link #getHttpStatus()} to {@code -1} and
     * {@link #getErrorCode()} to {@code "TRANSPORT_ERROR"}.
     */
    public PlatformException(String message, Throwable cause) {
        super(message, cause);
        this.httpStatus = -1;
        this.errorCode = "TRANSPORT_ERROR";
        this.details = Collections.emptyList();
    }

    /**
     * Constructs a PlatformException with a message only. Intended for
     * subclasses that carry their own metadata.
     */
    protected PlatformException(String message) {
        super(message);
        this.httpStatus = -1;
        this.errorCode = "UNKNOWN";
        this.details = Collections.emptyList();
    }

    /** Returns the HTTP status code, or -1 for transport-level errors. */
    public int getHttpStatus() {
        return httpStatus;
    }

    /** Returns the stable error code (never null). */
    public String getErrorCode() {
        return errorCode;
    }

    /** Returns the structured error details (never null, may be empty). */
    public List<Object> getDetails() {
        return details;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName()
                + "[httpStatus=" + httpStatus
                + ", errorCode=" + errorCode
                + ", message=" + getMessage()
                + "]";
    }
}