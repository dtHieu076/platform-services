package com.workflowplatform.core.processdefinition.application.query;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Query DTO chứa các tiêu chí lọc, phân trang và phạm vi quyền truy cập (Team Scope).
 */
public record ListProcessDefinitionsQuery(
        UUID environmentId,
        int page,
        int pageSize,
        String search,
        UUID ownerTeamId,
        String status,
        Set<UUID> scopeTeamIds
) {
    public ListProcessDefinitionsQuery {
        Objects.requireNonNull(environmentId, "environmentId is required");
        page = Math.max(1, page);
        pageSize = pageSize <= 0 ? 20 : Math.min(pageSize, 100);
        search = (search == null || search.isBlank()) ? null : search.trim();
        status = (status == null || status.isBlank()) ? null : status.trim().toLowerCase();
        scopeTeamIds = scopeTeamIds == null ? Set.of() : Set.copyOf(scopeTeamIds);
    }
}