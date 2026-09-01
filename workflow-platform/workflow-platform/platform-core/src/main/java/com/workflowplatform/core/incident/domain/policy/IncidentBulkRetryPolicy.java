package com.workflowplatform.core.incident.domain.policy;

public final class IncidentBulkRetryPolicy {
    public void validate(int matchedCount, String note) { if (matchedCount < 0) throw new IllegalArgumentException("INVALID_MATCHED_COUNT"); } public boolean asyncRequired(int matchedCount) { return matchedCount > 100; }
}
