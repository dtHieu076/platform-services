package com.workflowplatform.core.processinstance;

import com.workflowplatform.core.dashboard.dto.ProcessPerformanceResponse;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Custom fragment for ProcessInstanceRepository. */
public interface ProcessInstanceRepositoryCustom {

        /**
         * Returns [processDefinitionId, count] pairs for instances in the given status,
         * scoped to the given process definitions.
         */
        List<Object[]> countByProcessDefinitionIdInAndStatus(List<UUID> processDefinitionIds, String status);

        /**
         * Returns [processDefinitionId, count] pairs of open-incident counts per
         * process definition.
         */
        List<Object[]> countOpenIncidentsByProcessDefinitionIdIn(List<UUID> processDefinitionIds);

        /**
         * Returns [status, count] pairs for a single process definition (UC-03
         * instance_stats).
         */
        List<Object[]> countByProcessDefinitionIdGroupByStatus(UUID processDefinitionId);

        /**
         * Bulk-updates instance status for every instance of a process definition
         * currently in fromStatus (UC-05 cascade suspend).
         */
        int bulkUpdateStatusByProcessDefinitionIdAndStatus(UUID processDefinitionId, String fromStatus,
                        String toStatus);

        /**
         * Returns distinct BPMN element ids currently active across all running
         * instances of a process definition (UC-10 migration check).
         */
        List<String> findDistinctActiveElementIdsForProcessDefinition(UUID processDefinitionId);

        /** UC-54: process performance report grouped by day. */
        List<ProcessPerformanceResponse> computeProcessPerformance(UUID environmentId, UUID processDefinitionId,
                        Instant from, Instant to);

        /** UC-58: counts instance rows matching the export scope filter. */
        long countForExport(UUID environmentId, UUID processDefinitionId, Instant from, Instant to);

        /** UC-58: fetches flattened instance rows for CSV export. */
        List<Map<String, Object>> fetchRowsForExport(UUID environmentId, UUID processDefinitionId, Instant from,
                        Instant to);

        /**
         * US-015 extended: returns instance IDs matching the bulk-terminate filter,
         * excluding already-completed/terminated instances.
         * scopedProcessDefinitionIds=null
         * disables team-scope filtering (platform_admin). Capped at 'limit' rows as a
         * safety cap.
         */
        List<UUID> findInstanceIdsForBulkTerminate(UUID environmentId, List<UUID> scopedProcessDefinitionIds,
                        List<String> statuses, UUID processDefinitionId, String processKey, String businessKey,
                        UUID startedByServiceId, Instant startedAfter, Instant startedBefore, Boolean hasIncident,
                        int limit);

        long countForBulkTerminatePreview(UUID environmentId, List<UUID> scopedProcessDefinitionIds,
                        List<String> statuses, UUID processDefinitionId, String processKey,
                        String businessKey, UUID startedByServiceId, Instant startedAfter,
                        Instant startedBefore, Boolean hasIncident, int limit);
}
