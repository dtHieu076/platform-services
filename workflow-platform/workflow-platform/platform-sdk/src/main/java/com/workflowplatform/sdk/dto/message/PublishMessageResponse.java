package com.workflowplatform.sdk.dto.message;

import java.time.Instant;

/**
 * Response body for {@code POST /api/v1/messages/publish}.
 *
 * <p>
 * <b>NOTE:</b> backend endpoint not yet implemented. When implemented,
 * the response DTO MUST match this shape.
 */
public class PublishMessageResponse {

    private Long messageKey;
    private Instant publishedAt;

    public PublishMessageResponse() {
    }

    public Long getMessageKey() {
        return messageKey;
    }

    public void setMessageKey(Long messageKey) {
        this.messageKey = messageKey;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }
}