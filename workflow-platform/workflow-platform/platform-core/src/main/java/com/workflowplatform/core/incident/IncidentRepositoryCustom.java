package com.workflowplatform.core.incident;

import com.workflowplatform.core.incident.dto.IncidentDetailResponse;
import com.workflowplatform.core.incident.dto.IncidentListItemResponse;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Custom fragment for IncidentRepository. */
public interface IncidentRepositoryCustom {

    /**
     * Loads a single incident scoped to an environment via its process_instance
     * join (see class-level note).
     */
    Optional<IncidentEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);

    /**
     * Maps an IncidentEntity into the list-item response, enriching
     * process/topic/element display names.
     */
    IncidentListItemResponse toListItemResponse(IncidentEntity entity);

    /**
     * Maps an IncidentEntity into the full detail response (excludes
     * comments/related job, set by the caller).
     */
    IncidentDetailResponse toDetailResponse(IncidentEntity entity);

    /**
     * Returns process_instances.id whose process_definition_id is in the given set
     * (team scoping / process filter).
     */
    List<UUID> findInstanceIdsByProcessDefinitionIdIn(List<UUID> processDefinitionIds);

    /**
     * Returns distinct process_instance_id for every incident currently in the
     * given status.
     */
    List<UUID> findDistinctProcessInstanceIdsByStatus(String status);

    /** Returns [processInstanceId, openCount] pairs for the given instance ids. */
    List<Object[]> countOpenByProcessInstanceIdIn(List<UUID> processInstanceIds);

    /**
     * UC-19: resolves every open incident of a terminated instance to 'resolved'
     * with a fixed note.
     */
    int bulkResolveOpenByProcessInstanceId(UUID processInstanceId, String resolutionNote);

    /**
     * Resolves the owning process_definition_id of an incident via its
     * process_instance (used for scope checks).
     */
    UUID resolveProcessDefinitionId(UUID processInstanceId);

    /** UC-53: counts currently-open incidents for the whole environment. */
    long countOpenByEnvironmentId(UUID environmentId);

    /** UC-53: top-N process definitions ranked by open incident count. */
    List<Object[]> findTopFailingProcesses(UUID environmentId, int limit);

    /**
     * UC-37: counts open incidents whose topic is among the topics permitted to the
     * given service.
     */
    long countOpenByServicePermittedTopics(UUID serviceId);

    /** UC-58: counts incident rows matching the export scope filter. */
    long countForExport(UUID environmentId, UUID processDefinitionId, java.time.Instant from, java.time.Instant to);

    /** UC-58: fetches flattened incident rows for CSV export. */
    List<java.util.Map<String, Object>> fetchRowsForExport(UUID environmentId, UUID processDefinitionId,
            java.time.Instant from, java.time.Instant to);
}
