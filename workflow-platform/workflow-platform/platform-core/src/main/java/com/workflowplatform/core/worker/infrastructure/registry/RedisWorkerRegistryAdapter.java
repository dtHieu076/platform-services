package com.workflowplatform.core.worker.infrastructure.registry;

import com.workflowplatform.core.worker.application.port.out.WorkerRegistryPort;
import com.workflowplatform.core.worker.domain.model.Worker;
import com.workflowplatform.core.worker.domain.valueobject.EnvironmentId;
import com.workflowplatform.core.worker.domain.valueobject.LastHeartbeat;
import com.workflowplatform.core.worker.domain.valueobject.ServiceId;
import com.workflowplatform.core.worker.domain.valueobject.WorkerId;
import com.workflowplatform.core.worker.domain.valueobject.WorkerLeaseTtl;
import com.workflowplatform.core.worker.domain.valueobject.WorkerMetadata;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;

public final class RedisWorkerRegistryAdapter implements WorkerRegistryPort {
    private static final long SCAN_COUNT = 100L;
    private final RedisTemplate<String, Object> redisTemplate;
    private final WorkerRegistryEntryMapper mapper;
    private final WorkerLeaseTtl ttl;

    public RedisWorkerRegistryAdapter(
            RedisTemplate<String, Object> redisTemplate,
            WorkerRegistryEntryMapper mapper,
            WorkerLeaseTtl ttl) {
        this.redisTemplate = redisTemplate;
        this.mapper = mapper;
        this.ttl = ttl;
    }

    @Override
    public Worker register(Worker worker) {
        redisTemplate.opsForValue().set(WorkerRegistryKey.of(worker.workerId()), mapper.toEntry(worker), ttl.value());
        return worker;
    }

    @Override
    public Optional<Worker> findActiveById(WorkerId workerId) {
        Object raw = redisTemplate.opsForValue().get(WorkerRegistryKey.of(workerId));
        return raw instanceof WorkerRegistryEntry entry ? Optional.of(mapper.toDomain(entry)) : Optional.empty();
    }

    @Override
    public Optional<Worker> refreshHeartbeat(
            WorkerId workerId,
            ServiceId serviceId,
            EnvironmentId environmentId,
            LastHeartbeat heartbeat,
            WorkerMetadata metadata) {
        Optional<Worker> current = findActiveById(workerId);
        if (current.isEmpty()) {
            return Optional.empty();
        }
        Worker existing = current.get();
        if (!existing.serviceId().equals(serviceId) || !existing.environmentId().equals(environmentId)) {
            throw new IllegalStateException("WORKER_OWNER_MISMATCH");
        }
        Map<String, Object> merged = new LinkedHashMap<>(existing.metadata().values());
        merged.putAll(metadata.values());
        Worker refreshed = new Worker(
                existing.workerId(),
                existing.serviceId(),
                existing.environmentId(),
                existing.serviceName(),
                existing.grantedTopics(),
                existing.maxJobs(),
                existing.jobTimeoutMs(),
                existing.registeredAt(),
                WorkerMetadata.of(merged),
                heartbeat);
        redisTemplate.opsForValue().set(WorkerRegistryKey.of(workerId), mapper.toEntry(refreshed), ttl.value());
        return Optional.of(refreshed);
    }

    @Override
    public List<Worker> findActiveWorkers() {
        List<Worker> workers = new ArrayList<>();
        ScanOptions options = ScanOptions.scanOptions().match(WorkerRegistryKey.pattern()).count(SCAN_COUNT).build();
        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                Object raw = redisTemplate.opsForValue().get(cursor.next());
                if (raw instanceof WorkerRegistryEntry entry) {
                    workers.add(mapper.toDomain(entry));
                }
            }
        }
        return List.copyOf(workers);
    }
}
