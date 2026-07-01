package com.yourplatform.core.dashboard;

import com.yourplatform.core.common.environment.EnvironmentResolver;
import com.yourplatform.core.dashboard.dto.DashboardOverviewResponse;
import com.yourplatform.core.incident.IncidentRepository;
import com.yourplatform.core.infrastructure.redis.CacheService;
import com.yourplatform.core.integration.ServiceRepository;
import com.yourplatform.core.job.JobRepository;
import com.yourplatform.core.processinstance.ProcessInstanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Implements UC-53, cached briefly to reduce DB load under frequent polling. */
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private static final Duration CACHE_TTL = Duration.ofSeconds(8);

    private final ProcessInstanceRepository processInstanceRepository;
    private final IncidentRepository incidentRepository;
    private final JobRepository jobRepository;
    private final ServiceRepository serviceRepository;
    private final com.yourplatform.core.infrastructure.sync.SyncCheckpointRepository syncCheckpointRepository;

    private final EnvironmentResolver environmentResolver;
    private final CacheService cacheService;

    @Override
    public DashboardOverviewResponse getOverview(String environment) {
        // Step 1: resolve environment and check the short-lived cache first
        UUID environmentId = environmentResolver.resolve(environment);
        String cacheKey = "dashboard-overview:" + environmentId;
        DashboardOverviewResponse cached = cacheService.get(cacheKey, DashboardOverviewResponse.class);
        if (cached != null) {
            return cached;
        }

        // Step 2: aggregate metrics from Platform DB shadow records
        long runningInstances = processInstanceRepository.countByEnvironmentIdAndStatus(environmentId, "running");
        long openIncidents = incidentRepository.countOpenByEnvironmentId(environmentId);
        double throughputPerMinute = jobRepository.computeThroughputPerMinute(environmentId, OffsetDateTime.now().minusMinutes(5));
        List<Object[]> topFailing = incidentRepository.findTopFailingProcesses(environmentId, 5);
        long onlineServices = serviceRepository.countByEnvironmentIdAndConnectionStatus(environmentId, "online");
        long offlineServices = serviceRepository.countByEnvironmentIdAndConnectionStatus(environmentId, "offline");
        Long syncLagSeconds = syncCheckpointRepository.computeMaxLagSeconds();

        // Step 3: assemble the response
        DashboardOverviewResponse response = new DashboardOverviewResponse();
        response.setRunningInstanceCount((int) runningInstances);
        response.setOpenIncidentCount((int) openIncidents);
        response.setJobThroughputPerMinute(throughputPerMinute);
        response.setTopFailingProcesses(topFailing.stream().map(row -> java.util.Map.of(
                "processDefinitionId", row[0], "processName", row[1], "openIncidentCount", row[2])).toList());
        response.setServiceOnlineCount((int) onlineServices);
        response.setServiceOfflineCount((int) offlineServices);
        response.setSyncConsumerLagSeconds(syncLagSeconds == null ? null : syncLagSeconds.intValue());

        // Step 4: populate the short-lived cache
        cacheService.set(cacheKey, response, CACHE_TTL);
        return response;
    }
}
