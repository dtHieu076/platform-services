package com.workflowplatform.core.integration.integration.port;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ServiceJobPort {
    long countInFlightJobs(UUID serviceId);

    long countFailedJobsSince(UUID serviceId, Instant since);

    List<RecentFailureItem> findRecentFailures(UUID serviceId, Instant since, int limit);

    ServiceJobSummaryProjection summary24hForService(UUID env, UUID serviceId, Instant since);

    List<Object[]> countPendingByTopicNames(UUID env, List<String> topicNames);

    Instant findOldestPendingCreatedAt(UUID env, List<String> topicNames);

    List<Object[]> findOldestActiveByWorker(UUID env, UUID serviceId, List<String> workerIds);

    List<Object[]> aggregateWorkerMetricsSince(UUID env, UUID serviceId, List<String> workerIds, Instant since);

    List<Object[]> countCompletedByTopicSince(UUID env, List<String> topicNames, Instant since);

    List<Object[]> countFailedByTopicSince(UUID env, List<String> topicNames, Instant since);

    List<Object[]> avgDurationByTopicSince(UUID env, List<String> topicNames, Instant since);

    interface ServiceJobSummaryProjection {
        Long getCompleted();

        Long getFailed();

        Double getAverageDurationMs();
    }

    record RecentFailureItem(
            UUID jobId, Long zeebeJobKey, String topicName, UUID processInstanceId,
            String elementId, String elementName, String errorMessage, Instant completedAt) {
    }
}