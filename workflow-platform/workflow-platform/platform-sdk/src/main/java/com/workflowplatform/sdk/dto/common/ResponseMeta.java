package com.workflowplatform.sdk.dto.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/**
 * Meta block attached to every {@link ApiResponse}.
 *
 * <p>
 * Contains request tracing metadata. The SDK primarily uses
 * {@link #getRequestId()} for correlation with server-side logs.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ResponseMeta {

    private String requestId;
    private Instant timestamp;

    public ResponseMeta() {
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}