package com.workflowplatform.sdk.dto.heartbeat;

import java.time.Instant;

/**
 * Response body for {@code POST /api/v1/sdk/heartbeat} (US-048).
 *
 * <p>
 * {@link #getRequiresReregister()} = {@code true} signals that the
 * platform-side registration expired (e.g. after a long network partition)
 * and the SDK must re-invoke {@code workers/register} before fetching more
 * jobs.
 */
public class HeartbeatResponse {

    private Boolean acknowledged;
    private Integer extendedDeadlinesCount;
    private Instant serverTimestamp;
    private Boolean requiresReregister;

    public HeartbeatResponse() {
    }

    public Boolean getAcknowledged() {
        return acknowledged;
    }

    public void setAcknowledged(Boolean acknowledged) {
        this.acknowledged = acknowledged;
    }

    public Integer getExtendedDeadlinesCount() {
        return extendedDeadlinesCount;
    }

    public void setExtendedDeadlinesCount(Integer extendedDeadlinesCount) {
        this.extendedDeadlinesCount = extendedDeadlinesCount;
    }

    public Instant getServerTimestamp() {
        return serverTimestamp;
    }

    public void setServerTimestamp(Instant serverTimestamp) {
        this.serverTimestamp = serverTimestamp;
    }

    public Boolean getRequiresReregister() {
        return requiresReregister;
    }

    public void setRequiresReregister(Boolean requiresReregister) {
        this.requiresReregister = requiresReregister;
    }
}