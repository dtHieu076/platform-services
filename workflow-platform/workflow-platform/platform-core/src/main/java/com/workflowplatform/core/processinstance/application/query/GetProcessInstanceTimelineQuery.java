package com.workflowplatform.core.processinstance.application.query;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record GetProcessInstanceTimelineQuery(
        UUID environmentId,
        UUID processInstanceId,
        Instant from,
        Instant to,
        Set<String> eventTypes,
        int page,
        int pageSize,
        Set<UUID> scopeTeamIds,
        boolean isPlatformAdmin) {

    public GetProcessInstanceTimelineQuery {
        Objects.requireNonNull(environmentId, "environmentId");
        Objects.requireNonNull(processInstanceId, "processInstanceId");
        eventTypes = eventTypes == null ? Set.of() : Set.copyOf(eventTypes);
        scopeTeamIds = scopeTeamIds == null ? Set.of() : Set.copyOf(scopeTeamIds);
    }

    public int safePage() { return Math.max(1, page); }

    public int safePageSize() {
        if (pageSize <= 0) return 50;
        return Math.min(pageSize, 200);
    }
}