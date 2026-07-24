package com.reportplatform.core.job.application.query;

import java.util.UUID;

public record ListDeadLettersQuery(UUID tenantId, Boolean resolved, int page, int pageSize) {
    public ListDeadLettersQuery {
        if (page < 0) throw new IllegalArgumentException("page >= 0");
        if (pageSize <= 0 || pageSize > 200) throw new IllegalArgumentException("pageSize 0..200");
    }
}
