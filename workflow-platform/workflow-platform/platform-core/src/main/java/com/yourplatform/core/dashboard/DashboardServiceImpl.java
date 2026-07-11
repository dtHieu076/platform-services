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

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service implementation for compiling real-time overview metrics.
 */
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
        // Step 1: Resolve target environment UUID and check the short-lived cache first
        UUID environmentId = environmentResolver.resolve(environment);
        String cacheKey = "dashboard-overview:" + environmentId;
        DashboardOverviewResponse cached = cacheService.get(cacheKey, DashboardOverviewResponse.class);
        if (cached != null) {
            return cached;
        }

        // Step 2: Aggregate metric statistics from Platform database shadow records
        long runningInstances = processInstanceRepository.countByEnvironmentIdAndStatus(environmentId, "running");
        long openIncidents = incidentRepository.countOpenByEnvironmentId(environmentId);
        double throughputPerMinute = jobRepository.computeThroughputPerMinute(environmentId,
                Instant.now().minus(5, java.time.temporal.ChronoUnit.MINUTES));
        List<Object[]> topFailing = incidentRepository.findTopFailingProcesses(environmentId, 5);
        long onlineServices = serviceRepository.countByEnvironmentIdAndConnectionStatus(environmentId, "online");
        long offlineServices = serviceRepository.countByEnvironmentIdAndConnectionStatus(environmentId, "offline");
        Long syncLagSeconds = syncCheckpointRepository.computeMaxLagSeconds();

        // Step 3: Map aggregated data and compile the response DTO
        DashboardOverviewResponse response = new DashboardOverviewResponse();
        response.setRunningInstanceCount((int) runningInstances);
        response.setOpenIncidentCount((int) openIncidents);

        // Step 3.1: Convert double value safely to BigDecimal
        response.setJobThroughputPerMinute(BigDecimal.valueOf(throughputPerMinute));

        // Step 3.2: Map raw database object arrays directly to typed TopFailingProcess
        // DTOs
        List<DashboardOverviewResponse.TopFailingProcess> topProcesses = topFailing.stream()
                .map(row -> DashboardOverviewResponse.TopFailingProcess.builder()
                        .processDefinitionId((UUID) row[0])
                        .processName((String) row[1])
                        .openIncidentCount(row[2] != null ? ((Number) row[2]).intValue() : 0)
                        .build())
                .toList();
        response.setTopFailingProcesses(topProcesses);

        response.setServiceOnlineCount((int) onlineServices);
        response.setServiceOfflineCount((int) offlineServices);
        response.setSyncConsumerLagSeconds(syncLagSeconds == null ? null : syncLagSeconds.intValue());

        // Step 4: Populate the cache to prevent redundant database lookups
        cacheService.set(cacheKey, response, CACHE_TTL);
        return response;
    }
}