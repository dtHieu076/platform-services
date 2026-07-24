package com.workflowplatform.core.alert;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Set;
import java.util.UUID;

/** Custom fragment for AlertRuleRepository. */
public interface AlertRuleRepositoryCustom {

    /** UC-56: lists alert rules for an environment, scoped to the caller's teams unless scopeTeamIds is null (admin). */
    Page<AlertRuleEntity> searchByEnvironmentAndScope(UUID environmentId, Set<UUID> scopeTeamIds, Pageable pageable);
}
