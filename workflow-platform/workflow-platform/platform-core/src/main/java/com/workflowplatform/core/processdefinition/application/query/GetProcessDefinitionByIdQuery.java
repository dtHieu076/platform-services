package com.workflowplatform.core.processdefinition.application.query;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/*  Query DTO: Yêu cầu truy xuất hồ sơ chi tiết quy trình kèm kiểm soát Scoped RBAC. */
public record GetProcessDefinitionByIdQuery(
        UUID processDefinitionId,
        UUID environmentId,
        Set<UUID> scopeTeamIds,
        boolean isPlatformAdmin) {
    public GetProcessDefinitionByIdQuery {
        Objects.requireNonNull(processDefinitionId, "processDefinitionId is required");
        Objects.requireNonNull(environmentId, "environmentId is required");
        scopeTeamIds = scopeTeamIds == null ? Set.of() : Set.copyOf(scopeTeamIds);
    }
}