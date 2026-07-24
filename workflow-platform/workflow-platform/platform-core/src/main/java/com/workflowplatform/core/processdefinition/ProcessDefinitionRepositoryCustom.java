package com.workflowplatform.core.processdefinition;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.workflowplatform.core.processdefinition.dto.ProcessDefinitionLookupResponse;

/**
 * Custom fragment for ProcessDefinitionRepository (see Spring Data fragment
 * pattern).
 */
public interface ProcessDefinitionRepositoryCustom {

    /**
     * Returns all process_definitions.id owned by any of the given teams (used for
     * scope filtering).
     */
    List<UUID> findIdsByOwnerTeamIdIn(Set<UUID> teamIds);

    /**
     * Returns process names for which the given user is the sole recorded
     * creator/owner (UC-48 delete guard).
     */
    List<String> findNamesWhereSoleOwnerIsUser(UUID userId);

    List<ProcessDefinitionLookupResponse> lookupActiveDefinitions(UUID environmentId, Set<UUID> scopeTeamIds,
            int limit);
}
