package com.yourplatform.sdk.model.response;

import java.time.Instant;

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
