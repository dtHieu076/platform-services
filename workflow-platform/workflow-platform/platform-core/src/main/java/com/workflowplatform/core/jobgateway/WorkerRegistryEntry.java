package com.workflowplatform.core.jobgateway;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * In-memory-via-Redis representation of a registered worker (UC-59).
 * Stored as JSON under a TTL-bound key by
 * {@link com.workflowplatform.core.infrastructure.redis.workerregistry.WorkerRegistryService}.
 *
 * <p>
 * <b>Metadata + registeredAt (Vòng 8 Lượt 1):</b> the entry now
 * carries a metadata map identifying the running pod, plus the
 * registration timestamp. Both are read by the {@code /api/v1/workers}
 * endpoint to answer "which pods are alive and what are they running".
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkerRegistryEntry {
    private String workerId;
    private UUID serviceId;
    private String serviceName;
    private List<String> grantedTopics;
    private Integer maxJobs;
    private Long jobTimeoutMs;
    private Instant registeredAt;
    private Map<String, Object> metadata;
}