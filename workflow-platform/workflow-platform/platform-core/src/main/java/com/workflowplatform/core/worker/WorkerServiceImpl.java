package com.workflowplatform.core.worker;

import com.workflowplatform.core.common.environment.EnvironmentResolver;
import com.workflowplatform.core.integration.ServiceEntity;
import com.workflowplatform.core.integration.ServiceRepository;
import com.workflowplatform.core.jobgateway.WorkerRegistryEntry;
import com.workflowplatform.core.worker.dto.WorkerResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Default implementation of {@link WorkerService}.
 *
 * <p>
 * Queries the Redis worker registry directly (using SCAN, never
 * KEYS, so a large key set does not block the Redis event loop) and
 * enriches each entry with the current environment id resolved from
 * the associated {@code ServiceEntity}. Filtering is done in-memory
 * because the expected roster stays small.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkerServiceImpl implements WorkerService {

    /**
     * Redis key prefix used by
     * {@link com.workflowplatform.core.infrastructure.redis.workerregistry.WorkerRegistryServiceImpl}.
     * Kept in sync manually — if the prefix changes there, update this
     * constant too.
     */
    private static final String KEY_PREFIX = "worker-registry:";

    /** Scan batch size — safe default for small rosters. */
    private static final long SCAN_COUNT = 100L;

    private final RedisTemplate<String, Object> redisTemplate;
    private final ServiceRepository serviceRepository;
    private final EnvironmentResolver environmentResolver;

    @Override
    public List<WorkerResponse> list(String environment, UUID serviceId, String topic) {
        UUID environmentId = environment != null ? environmentResolver.resolve(environment) : null;

        // Step 1: SCAN every worker-registry:* key without blocking Redis
        List<WorkerRegistryEntry> allEntries = scanAllEntries();

        // Step 2: Enrich + filter in-memory (roster is small)
        List<WorkerResponse> results = new ArrayList<>(allEntries.size());
        for (WorkerRegistryEntry entry : allEntries) {
            if (entry == null) {
                continue;
            }
            // service filter
            if (serviceId != null && !serviceId.equals(entry.getServiceId())) {
                continue;
            }
            // environment filter — resolve service to find environment
            if (environmentId != null) {
                Optional<ServiceEntity> svc = serviceRepository.findById(entry.getServiceId());
                if (svc.isEmpty() || !environmentId.equals(svc.get().getEnvironmentId())) {
                    continue;
                }
            }
            // topic filter
            if (topic != null && (entry.getGrantedTopics() == null
                    || !entry.getGrantedTopics().contains(topic))) {
                continue;
            }
            results.add(toResponse(entry));
        }
        return results;
    }

    // -----------------------------------------------------------------
    // Internals
    // -----------------------------------------------------------------

    private List<WorkerRegistryEntry> scanAllEntries() {
        List<WorkerRegistryEntry> entries = new ArrayList<>();
        ScanOptions options = ScanOptions.scanOptions()
                .match(KEY_PREFIX + "*")
                .count(SCAN_COUNT)
                .build();
        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                String key = cursor.next();
                Object raw = redisTemplate.opsForValue().get(key);
                if (raw instanceof WorkerRegistryEntry entry) {
                    entries.add(entry);
                } else if (raw != null) {
                    // Defensive: something else got stored under our prefix.
                    log.warn("Unexpected value type under {}: {}", key, raw.getClass().getName());
                }
            }
        } catch (Exception ex) {
            log.warn("Failed to scan Redis for worker registry entries", ex);
        }
        return entries;
    }

    private WorkerResponse toResponse(WorkerRegistryEntry e) {
        return WorkerResponse.builder()
                .workerId(e.getWorkerId())
                .serviceId(e.getServiceId())
                .serviceName(e.getServiceName())
                .grantedTopics(e.getGrantedTopics())
                .maxJobs(e.getMaxJobs())
                .jobTimeoutMs(e.getJobTimeoutMs())
                .registeredAt(e.getRegisteredAt())
                .metadata(e.getMetadata())
                .build();
    }
}