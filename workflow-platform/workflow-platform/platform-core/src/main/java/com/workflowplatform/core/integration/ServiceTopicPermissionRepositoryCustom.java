package com.workflowplatform.core.integration;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Custom fragment for ServiceTopicPermissionRepository. */
public interface ServiceTopicPermissionRepositoryCustom {

    /**
     * UC-14: checks whether a service has at least one active topic permission tied
     * to a process definition's job types.
     */
    boolean existsActivePermissionForProcess(UUID serviceId, UUID processDefinitionId);

    /** UC-35: revokes (soft-deletes) the given topic ids for a service. */
    int revokeByServiceIdAndTopicIdIn(UUID serviceId, List<UUID> topicIds, Instant revokedAt);

    /**
     * UC-37: returns {topicId, topicName} summaries for every topic actively
     * permitted to a service.
     */
    List<Map<String, Object>> findActiveTopicSummaries(UUID serviceId);
}
