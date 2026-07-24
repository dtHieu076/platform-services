package com.workflowplatform.core.infrastructure.redis.workerregistry;

import com.workflowplatform.core.jobgateway.WorkerRegistryEntry;

import java.util.Optional;

/** TTL-bound registry of active SDK workers, keyed by worker_id (UC-59, UC-64). */
public interface WorkerRegistryService {

    /** Registers or refreshes a worker with a 60s TTL. */
    void register(WorkerRegistryEntry entry);

    /** Looks up a worker registration; empty if not found or TTL expired. */
    Optional<WorkerRegistryEntry> get(String workerId);

    /** Refreshes the TTL of an existing registration without changing its data. */
    boolean refreshTtl(String workerId);
}
