package com.workflowplatform.core.job.domain.valueobject;

public record JobSort(String sortBy, String sortDir) {
    public JobSort {
        sortBy = sortBy == null || sortBy.isBlank() ? "createdAt" : sortBy.trim();
        sortDir = sortDir == null || sortDir.isBlank() ? "desc" : sortDir.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
