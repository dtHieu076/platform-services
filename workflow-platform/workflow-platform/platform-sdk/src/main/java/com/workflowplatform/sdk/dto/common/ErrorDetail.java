package com.workflowplatform.sdk.dto.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Error detail carried inside the {@link ApiResponse#getError()} field.
 *
 * <p>
 * Format (from API spec section 1.3):
 * 
 * <pre>
 * {
 *   "code": "PROCESS_NOT_FOUND",
 *   "message": "Process 'x' not found",
 *   "details": []
 * }
 * </pre>
 *
 * <p>
 * {@code code} matches the backend's {@code ErrorCode} enum and drives
 * the SDK's retry decisions and exception routing (see
 * {@code HttpResponseParser}).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorDetail {

    private String code;
    private String message;
    private List<Object> details;

    public ErrorDetail() {
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<Object> getDetails() {
        return details;
    }

    public void setDetails(List<Object> details) {
        this.details = details;
    }
}