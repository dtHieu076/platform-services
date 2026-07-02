package com.yourplatform.sdk.model.request;

import java.util.List;
import java.util.Map;

public class HeartbeatRequest {
    private String workerId;
    private List<Long> activeJobKeys;
    private Map<String, Object> metadata;

    public HeartbeatRequest() {}

    public HeartbeatRequest(String workerId, List<Long> activeJobKeys, Map<String, Object> metadata) {
        this.workerId = workerId;
        this.activeJobKeys = activeJobKeys;
        this.metadata = metadata;
    }

    public String getWorkerId() { return workerId; }
    public void setWorkerId(String workerId) { this.workerId = workerId; }
    public List<Long> getActiveJobKeys() { return activeJobKeys; }
    public void setActiveJobKeys(List<Long> activeJobKeys) { this.activeJobKeys = activeJobKeys; }
    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
}
