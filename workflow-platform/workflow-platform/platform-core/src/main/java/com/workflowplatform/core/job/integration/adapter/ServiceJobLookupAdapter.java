package com.workflowplatform.core.job.integration.adapter;

import com.workflowplatform.core.integration.integration.port.ServiceJobPort;
import com.workflowplatform.core.job.entity.JobProjectionEntity;
import com.workflowplatform.core.job.repository.JobProjectionRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ServiceJobLookupAdapter implements ServiceJobPort {

    private static final String STATUS_LOCKED = "locked";
    private static final String STATUS_FAILED = "failed";

    private final JobProjectionRepository jobs;

    // ============================================================
    // BASIC — service detail
    // ============================================================

    @Override
    public long countInFlightJobs(UUID serviceId) {
        if (serviceId == null)
            return 0L;
        return jobs.countByLockedByServiceIdAndStatus(serviceId, STATUS_LOCKED);
    }

    @Override
    public long countFailedJobsSince(UUID serviceId, Instant since) {
        if (serviceId == null || since == null)
            return 0L;
        return jobs.countByLockedByServiceIdAndStatusAndCompletedAtAfter(
                serviceId, STATUS_FAILED, since);
    }

    @Override
    public List<RecentFailureItem> findRecentFailures(UUID serviceId, Instant since, int limit) {
        if (serviceId == null || since == null || limit <= 0)
            return List.of();

        return jobs
                .findByLockedByServiceIdAndStatusAndCompletedAtAfterOrderByCompletedAtDesc(
                        serviceId, STATUS_FAILED, since, PageRequest.of(0, limit))
                .stream()
                .map(this::toItem)
                .toList();
    }

    // ============================================================
    // LIVE-STATS — service live-stats
    // ============================================================

    @Override
    public ServiceJobSummaryProjection summary24hForService(UUID env, UUID serviceId, Instant since) {
        if (env == null || serviceId == null || since == null)
            return null;
        return jobs.summary24hForService(env, serviceId, since);
    }

    @Override
    public List<Object[]> countPendingByTopicNames(UUID env, List<String> topicNames) {
        if (env == null || topicNames == null || topicNames.isEmpty())
            return List.of();
        return jobs.countPendingByTopicNames(env, topicNames);
    }

    @Override
    public Instant findOldestPendingCreatedAt(UUID env, List<String> topicNames) {
        if (env == null || topicNames == null || topicNames.isEmpty())
            return null;
        return jobs.findOldestPendingCreatedAt(env, topicNames);
    }

    @Override
    public List<Object[]> findOldestActiveByWorker(UUID env, UUID serviceId, List<String> workerIds) {
        if (env == null || serviceId == null || workerIds == null || workerIds.isEmpty()) {
            return List.of();
        }
        return jobs.findOldestActiveByWorker(env, serviceId, workerIds);
    }

    @Override
    public List<Object[]> aggregateWorkerMetricsSince(
            UUID env, UUID serviceId, List<String> workerIds, Instant since) {
        if (env == null
                || serviceId == null
                || workerIds == null
                || workerIds.isEmpty()
                || since == null) {
            return List.of();
        }
        return jobs.aggregateWorkerMetricsSince(env, serviceId, workerIds, since);
    }

    @Override
    public List<Object[]> countCompletedByTopicSince(
            UUID env, List<String> topicNames, Instant since) {
        if (env == null || topicNames == null || topicNames.isEmpty() || since == null) {
            return List.of();
        }
        return jobs.countCompletedByTopicSince(env, topicNames, since);
    }

    @Override
    public List<Object[]> countFailedByTopicSince(UUID env, List<String> topicNames, Instant since) {
        if (env == null || topicNames == null || topicNames.isEmpty() || since == null) {
            return List.of();
        }
        return jobs.countFailedByTopicSince(env, topicNames, since);
    }

    @Override
    public List<Object[]> avgDurationByTopicSince(UUID env, List<String> topicNames, Instant since) {
        if (env == null || topicNames == null || topicNames.isEmpty() || since == null) {
            return List.of();
        }
        return jobs.avgDurationByTopicSince(env, topicNames, since);
    }

    // ============================================================
    // PRIVATE
    // ============================================================

    private RecentFailureItem toItem(JobProjectionEntity j) {
        return new RecentFailureItem(
                null, // ID nội bộ không còn tồn tại; zeebeKey là khóa chính
                j.getZeebeKey(),
                j.getTopicName(),
                j.getProcessInstanceId(),
                j.effectiveElementId(),
                j.getElementName(),
                j.getErrorMessage(),
                j.getCompletedAt());
    }
}