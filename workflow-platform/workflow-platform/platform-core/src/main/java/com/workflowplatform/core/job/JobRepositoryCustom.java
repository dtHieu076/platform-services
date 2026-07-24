package com.workflowplatform.core.job;

import com.workflowplatform.core.dashboard.dto.ServicePerformanceResponse;
import com.workflowplatform.core.incident.IncidentEntity;
import com.workflowplatform.core.job.dto.JobResponse;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Custom fragment for JobRepository. */
public interface JobRepositoryCustom {

        /**
         * Maps a JobEntity into the API-facing JobResponse, enriching
         * topic/service/process display names.
         */
        JobResponse toResponse(JobEntity entity);

        /**
         * Returns process_instances.id whose process_definition_id is in the given set
         * (used for team scoping).
         */
        List<UUID> findInstanceIdsByProcessDefinitionIdIn(List<UUID> processDefinitionIds);

        /** UC-19: marks every pending/locked job of a terminated instance as failed. */
        int bulkFailPendingAndLockedByProcessInstanceId(UUID processInstanceId);

        /**
         * UC-37: aggregated processing statistics for a single service over a time
         * window.
         */
        ServiceStatsProjection computeServiceStats(UUID serviceId, Instant from, Instant to);

        /**
         * UC-53: job throughput per minute over the last N minutes for the whole
         * environment.
         */
        double computeThroughputPerMinute(UUID environmentId, Instant since);

        /** UC-55: performance comparison across every service in the environment. */
        List<ServicePerformanceResponse> computeServicePerformance(UUID environmentId, Instant from,
                        Instant to);

        /** UC-58: counts job rows matching the export scope filter. */
        long countForExport(UUID environmentId, UUID processDefinitionId, Instant from, Instant to);

        /** UC-58: fetches flattened job rows for CSV export. */
        List<Map<String, Object>> fetchRowsForExport(UUID environmentId, UUID processDefinitionId, Instant from,
                        Instant to);

        /**
         * Builds the "related_job" summary shown on the incident detail screen (UC-26).
         */
        Map<String, Object> toRelatedJobDto(JobEntity entity);

        /**
         * UC-62 branch: persists a freshly-raised incident shadow row when a job
         * exhausts its retries.
         */
        IncidentEntity preSeedIncidentForFailedJob(IncidentEntity incident);

        /** Aggregated job statistics used by {@link #computeServiceStats}. */
        record ServiceStatsProjection(long totalJobsProcessed, long successCount, long failureCount,
                        double successRate, double avgProcessingDurationMs, double p95ProcessingDurationMs) {
        }
}
