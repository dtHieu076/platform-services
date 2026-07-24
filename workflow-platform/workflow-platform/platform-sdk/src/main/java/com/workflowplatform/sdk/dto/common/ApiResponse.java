package com.workflowplatform.sdk.dto.common;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Standard response envelope returned by every Platform API endpoint
 * (API spec section 1.3).
 *
 * <p>
 * Format:
 * 
 * <pre>
 * {
 *   "success": true,
 *   "data": { ... },
 *   "error": null,
 *   "meta": { "requestId": "...", "timestamp": "..." }
 * }
 * </pre>
 *
 * <p>
 * On error, {@code data} is null and {@code error} carries the error
 * envelope.
 *
 * <p>
 * The SDK's {@code HttpResponseParser} unwraps this envelope, exposing
 * only {@code data} to callers and translating {@code error} into the
 * appropriate {@link com.workflowplatform.sdk.api.exception.PlatformException}
 * subclass.
 *
 * @param <T> the type of the {@code data} payload
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private boolean success;
    private T data;
    private ErrorDetail error;
    private ResponseMeta meta;

    public ApiResponse() {
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    public ErrorDetail getError() {
        return error;
    }

    public void setError(ErrorDetail error) {
        this.error = error;
    }

    public ResponseMeta getMeta() {
        return meta;
    }

    public void setMeta(ResponseMeta meta) {
        this.meta = meta;
    }
}