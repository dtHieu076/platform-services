package com.workflowplatform.core.processdefinition.application.query;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record ListProcessDefinitionsQuery(
        UUID environmentId,
        int page,
        int pageSize,
        String search,
        UUID ownerTeamId,
        String status,
        List<String> tags,
        String sortBy,
        String sortDir,
        Set<UUID> scopeTeamIds,
        boolean platformAdmin
        ) {

    public ListProcessDefinitionsQuery {
        Objects.requireNonNull(
                environmentId,
                "environmentId is required"
        );

        if (page < 1) {
            throw new IllegalArgumentException(
                    "page must be greater than or equal to 1"
            );
        }

        if (pageSize < 1 || pageSize > 100) {
            throw new IllegalArgumentException(
                    "pageSize must be between 1 and 100"
            );
        }

        tags = tags == null
                ? List.of()
                : List.copyOf(tags);

        scopeTeamIds = scopeTeamIds == null
                ? Set.of()
                : Set.copyOf(scopeTeamIds);

        sortBy = Objects.requireNonNull(
                sortBy,
                "sortBy is required"
        );

        sortDir = Objects.requireNonNull(
                sortDir,
                "sortDir is required"
        );
    }
}
