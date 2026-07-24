package com.workflowplatform.sdk.dto.process;

import java.time.Instant;
import java.util.List;

/**
 * Response body for {@code POST /api/v1/process-instances/{id}/terminate}.
 */
public class CancelInstanceResponse {

    private String instanceId;
    private String status;
    private Instant cancelledAt;
    private List<Long> cancelledJobKeys;

    public CancelInstanceResponse() {
    }

    public String getInstanceId() {
        return instanceId;
    }

    public void setInstanceId(String instanceId) {
        this.instanceId = instanceId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(Instant cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public List<Long> getCancelledJobKeys() {
        return cancelledJobKeys;
    }

    public void setCancelledJobKeys(List<Long> cancelledJobKeys) {
        this.cancelledJobKeys = cancelledJobKeys;
    }
}