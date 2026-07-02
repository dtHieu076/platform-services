package com.yourplatform.core.jobgateway;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * In-memory-via-Redis representation of a registered worker (UC-59).
 * Stored as JSON under a TTL-bound key by {@link com.yourplatform.core.infrastructure.redis.WorkerRegistryService}.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkerRegistryEntry {
    private String workerId;
    private UUID serviceId;
    private List<String> grantedTopics;
    private Integer maxJobs;
    private Long jobTimeoutMs;
    private Instant registeredAt;
}
