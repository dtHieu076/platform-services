package com.workflowplatform.sdk.dto.signal;

import java.time.Instant;

/**
 * Response body for {@code POST /api/v1/signals/broadcast}.
 *
 * <p>
 * <b>NOTE:</b> backend endpoint not yet implemented. When implemented,
 * the response DTO MUST match this shape.
 *
 * <p>
 * {@link #getSubscriberCount()} = number of instances that received
 * the signal at broadcast time (may be zero — signals have no TTL).
 */
public class BroadcastSignalResponse {

    private Long signalKey;
    private Integer subscriberCount;
    private Instant broadcastedAt;

    public BroadcastSignalResponse() {
    }

    public Long getSignalKey() {
        return signalKey;
    }

    public void setSignalKey(Long signalKey) {
        this.signalKey = signalKey;
    }

    public Integer getSubscriberCount() {
        return subscriberCount;
    }

    public void setSubscriberCount(Integer subscriberCount) {
        this.subscriberCount = subscriberCount;
    }

    public Instant getBroadcastedAt() {
        return broadcastedAt;
    }

    public void setBroadcastedAt(Instant broadcastedAt) {
        this.broadcastedAt = broadcastedAt;
    }
}