package com.workflowplatform.sdk.dto.heartbeat;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Map;

/**
 * Request body for {@code POST /api/v1/sdk/heartbeat} (US-048).
 *
 * <p>
 * Periodic heartbeat sent by the SDK to keep the worker registration
 * alive (TTL 60s) and, when {@link #getActiveJobKeys()} is non-empty,
 * to extend the lock deadline of jobs still being processed.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HeartbeatRequest {

    private String workerId;
    private List<Long> activeJobKeys;
    private Map<String, Object> metadata;

    public HeartbeatRequest() {
    }

    public HeartbeatRequest(String workerId, List<Long> activeJobKeys,
            Map<String, Object> metadata) {
        this.workerId = workerId;
        this.activeJobKeys = activeJobKeys;
        this.metadata = metadata;
    }

    public String getWorkerId() {
        return workerId;
    }

    public void setWorkerId(String workerId) {
        this.workerId = workerId;
    }

    public List<Long> getActiveJobKeys() {
        return activeJobKeys;
    }

    public void setActiveJobKeys(List<Long> activeJobKeys) {
        this.activeJobKeys = activeJobKeys;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }

    // -----------------------------------------------------------------
    // Builder
    // -----------------------------------------------------------------

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String workerId;
        private List<Long> activeJobKeys;
        private Map<String, Object> metadata;

        private Builder() {
        }

        public Builder workerId(String workerId) {
            this.workerId = workerId;
            return this;
        }

        public Builder activeJobKeys(List<Long> activeJobKeys) {
            this.activeJobKeys = activeJobKeys;
            return this;
        }

        public Builder metadata(Map<String, Object> metadata) {
            this.metadata = metadata;
            return this;
        }

        public HeartbeatRequest build() {
            return new HeartbeatRequest(workerId, activeJobKeys, metadata);
        }
    }
}