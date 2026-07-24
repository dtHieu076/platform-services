package com.workflowplatform.core.worker.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Single-worker row returned by {@code GET /api/v1/workers} (Vòng 8 Lượt 1).
 *
 * <p>
 * Composed by {@link com.workflowplatform.core.worker.WorkerServiceImpl}
 * from a {@code WorkerRegistryEntry} in Redis. Fields sourced from the
 * SDK's register-time metadata are prefixed by {@link #getMetadata()} so
 * the client can distinguish "what the SDK told us" from "what the
 * Platform derived on its own".
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkerResponse {

    /** SDK-generated identifier, e.g. {@code payment-service-7fd8c-a1b2c3d4}. */
    private String workerId;

    /** Backend service UUID (matches {@code services.id}). */
    private UUID serviceId;

    /** Human-readable service name (matches {@code services.name}). */
    private String serviceName;

    /** Topics granted to this worker at register time. */
    private List<String> grantedTopics;

    /** Configured concurrency ceiling. */
    private Integer maxJobs;

    /** Configured job lock timeout in milliseconds. */
    private Long jobTimeoutMs;

    /** Timestamp when the worker sent its {@code register} call. */
    private Instant registeredAt;

    /**
     * Optional key-value map identifying the running pod/instance:
     * {@code serviceName}, {@code podName}, {@code version}, {@code zone},
     * {@code startedAt}, {@code sdkVersion}. May be null for older SDKs.
     */
    private Map<String, Object> metadata;
}