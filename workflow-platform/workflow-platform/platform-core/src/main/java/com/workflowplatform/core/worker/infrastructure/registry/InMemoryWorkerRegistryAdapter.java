package com.workflowplatform.core.worker.infrastructure.registry;

import com.workflowplatform.core.worker.application.port.out.WorkerRegistryPort;
import com.workflowplatform.core.worker.domain.model.Worker;
import com.workflowplatform.core.worker.domain.valueobject.EnvironmentId;
import com.workflowplatform.core.worker.domain.valueobject.LastHeartbeat;
import com.workflowplatform.core.worker.domain.valueobject.ServiceId;
import com.workflowplatform.core.worker.domain.valueobject.WorkerId;
import com.workflowplatform.core.worker.domain.valueobject.WorkerLeaseTtl;
import com.workflowplatform.core.worker.domain.valueobject.WorkerMetadata;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReference;

public final class InMemoryWorkerRegistryAdapter implements WorkerRegistryPort {
    private final ConcurrentMap<String, LeasedWorker> entries = new ConcurrentHashMap<>();
    private final WorkerLeaseTtl ttl;
    private final Clock clock;

    public InMemoryWorkerRegistryAdapter(WorkerLeaseTtl ttl, Clock clock) {
        this.ttl = ttl;
        this.clock = clock;
    }

    @Override
    public Worker register(Worker worker) {
        entries.put(worker.workerId().value(), new LeasedWorker(worker, expiresAt()));
        return worker;
    }

    @Override
    public Optional<Worker> findActiveById(WorkerId workerId) {
        String key = workerId.value();
        LeasedWorker leased = entries.get(key);
        if (leased == null) {
            return Optional.empty();
        }
        if (expired(leased)) {
            entries.remove(key, leased);
            return Optional.empty();
        }
        return Optional.of(leased.worker());
    }

    @Override
    public Optional<Worker> refreshHeartbeat(
            WorkerId workerId,
            ServiceId serviceId,
            EnvironmentId environmentId,
            LastHeartbeat heartbeat,
            WorkerMetadata metadata) {
        AtomicReference<Worker> result = new AtomicReference<>();
        entries.compute(workerId.value(), (key, current) -> {
            if (current == null || expired(current)) {
                return null;
            }
            Worker existing = current.worker();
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
            result.set(refreshed);
            return new LeasedWorker(refreshed, expiresAt());
        });
        return Optional.ofNullable(result.get());
    }

    @Override
    public List<Worker> findActiveWorkers() {
        List<Worker> workers = new ArrayList<>();
        entries.forEach((key, value) -> {
            if (expired(value)) {
                entries.remove(key, value);
            } else {
                workers.add(value.worker());
            }
        });
        return List.copyOf(workers);
    }

    private Instant expiresAt() {
        return clock.instant().plus(ttl.value());
    }

    private boolean expired(LeasedWorker leased) {
        return !leased.expiresAt().isAfter(clock.instant());
    }

    private record LeasedWorker(Worker worker, Instant expiresAt) {
    }
}
