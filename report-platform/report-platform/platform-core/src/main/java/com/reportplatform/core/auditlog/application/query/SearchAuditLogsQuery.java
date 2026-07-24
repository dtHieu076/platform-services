package com.reportplatform.core.auditlog.application.query;

import com.reportplatform.core.auditlog.domain.model.ActorType;
import com.reportplatform.core.auditlog.domain.model.AuditResult;

import java.time.Instant;
import java.util.UUID;

public record SearchAuditLogsQuery(
        ActorType actorType,
        UUID actorId,
        String action,
        AuditResult result,
        String targetType,
        UUID targetId,
        Instant fromTime,
        Instant toTime,
        int page,
        int pageSize
) {
    public SearchAuditLogsQuery {
        if (page < 0) throw new IllegalArgumentException("page must be >= 0");
        if (pageSize <= 0 || pageSize > 500) throw new IllegalArgumentException("pageSize 0..500");
    }
}
