package com.workflowplatform.core.incident.integration.adapter;

import com.workflowplatform.core.incident.entity.IncidentEntity;
import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.integration.integration.port.IncidentLiveStatsPort;
import com.workflowplatform.core.job.repository.JobProjectionRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class IncidentLiveStatsAdapter implements IncidentLiveStatsPort {

    private static final int RECENT_ID_LIMIT = 3;

    private final IncidentRepository incidents;
    private final JobProjectionRepository jobs;

    @Override
    public Map<String, WorkerIncidentStats> unresolvedByWorkers(
            UUID environmentId, UUID serviceId, Collection<String> workerIds) {

        if (workerIds == null || workerIds.isEmpty()) {
            return Map.of();
        }

        List<IncidentEntity> rows = incidents.findUnresolvedByWorkers(environmentId, serviceId, workerIds);

        Map<Long, String> workerByZeebeJobKey = new HashMap<>();
        jobs.findAllById(
                rows.stream()
                        .map(IncidentEntity::getZeebeJobKey)
                        .filter(java.util.Objects::nonNull)
                        .distinct()
                        .toList())
                .forEach(job -> workerByZeebeJobKey.put(job.getZeebeKey(), job.getWorkerInstanceId()));

        Map<String, MutableStats> grouped = new LinkedHashMap<>();
        for (IncidentEntity incident : rows) {
            String workerId = workerByZeebeJobKey.get(incident.getZeebeJobKey());
            if (workerId == null)
                continue;

            MutableStats stats = grouped.computeIfAbsent(workerId, ignored -> new MutableStats());
            stats.count++;
            if (stats.recentIds.size() < RECENT_ID_LIMIT) {
                stats.recentIds.add(incident.getId());
            }
        }

        Map<String, WorkerIncidentStats> result = new HashMap<>();
        grouped.forEach(
                (workerId, stats) -> result.put(workerId, new WorkerIncidentStats(stats.count, stats.recentIds)));
        return Map.copyOf(result);
    }

    private static final class MutableStats {
        private long count;
        private final List<UUID> recentIds = new ArrayList<>();
    }
}