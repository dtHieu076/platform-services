package com.workflowplatform.core.systemconfig.application.query;

import java.time.Instant;

public record SystemLogQuery(
        String environment,
        int page,
        int pageSize,
        String level,
        String module,
        String search,
        Instant from,
        Instant to
) {
    public int safePage() {
        return Math.max(1, page);
    }

    public int safePageSize() {
        return pageSize <= 0 ? 20 : Math.min(pageSize, 100);
    }
}