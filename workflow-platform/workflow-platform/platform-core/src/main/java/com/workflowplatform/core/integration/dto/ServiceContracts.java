package com.workflowplatform.core.integration.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ServiceContracts {

    private ServiceContracts() {
    }

    // ============================================================
    // REQUESTS
    // ============================================================

    public record RegisterServiceRequest(
            @NotBlank(message = "Service ID không được để trống") @Pattern(regexp = "^[a-z0-9_-]{3,64}$", message = "Service ID không hợp lệ") String serviceId,
            @NotBlank @Size(min = 2, max = 120) String displayName,
            @NotBlank @Size(max = 500) String description,
            @NotNull(message = "Owner Team là bắt buộc") UUID ownerTeamId,
            @NotBlank(message = "Kênh giao tiếp là bắt buộc") @Pattern(regexp = "^(rest_polling|kafka)$") String communicationMode,
            @Valid TransportConfiguration transportConfiguration,
            @NotNull(message = "Giới hạn tải là bắt buộc") @Valid LoadLimits loadLimits) {

        public record TransportConfiguration(
                @Size(max = 255) String commandTopic, @Size(max = 255) String resultTopic) {
        }

        public record LoadLimits(
                @NotNull @Min(1) Integer maxConcurrentTasks,
                @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal maxTasksPerSecond) {
        }
    }

    public record UpdateServiceRequest(
            String displayName,
            String description,
            UUID ownerTeamId,
            Integer maxConcurrentTasks,
            BigDecimal maxTasksPerSecond) {
    }

    public record ListServicesRequest(
            Integer page,
            Integer pageSize,
            String search,
            String status,
            UUID ownerTeamId,
            String connectionStatus) {

        public int safePage() {
            return page == null || page < 1 ? 1 : page;
        }

        public int safePageSize() {
            return pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        }
    }

    public record LookupServicesRequest(String search, Integer limit) {
        public int safeLimit() {
            return limit == null || limit <= 0 ? 20 : Math.min(limit, 50);
        }
    }

    public record ListRecentFailuresRequest(Integer hours, Integer limit) {
        private static final int DEFAULT_HOURS = 24;
        private static final int MAX_HOURS = 24 * 30;
        private static final int DEFAULT_LIMIT = 20;
        private static final int MAX_LIMIT = 100;

        public int safeHours() {
            return hours == null || hours <= 0 ? DEFAULT_HOURS : Math.min(hours, MAX_HOURS);
        }

        public int safeLimit() {
            return limit == null || limit <= 0 ? DEFAULT_LIMIT : Math.min(limit, MAX_LIMIT);
        }
    }

    public record ListServiceHealthChecksRequest(Integer limit) {
        public int safeLimit() {
            return limit == null || limit <= 0 ? 20 : Math.min(limit, 100);
        }
    }

    public record GenerateServiceCredentialRequest(
            @Size(max = 255) String label,
            @Min(value = 1, message = "expiresInDays must be at least 1") Integer expiresInDays,
            Boolean revokeExisting) {
    }

    // ============================================================
    // RESPONSES — SERVICE
    // ============================================================

    public record ServiceResponse(
            UUID id,
            String serviceId,
            String displayName,
            String description,
            UUID ownerTeamId,
            String communicationMode,
            TransportConfiguration transportConfiguration,
            LoadLimits loadLimits,
            String lifecycleStatus,
            Instant createdAt,
            Instant updatedAt) {

        public record TransportConfiguration(String commandTopic, String resultTopic) {
        }

        public record LoadLimits(Integer maxConcurrentTasks, BigDecimal maxTasksPerSecond) {
        }
    }

    public record ServiceListItemResponse(
            UUID id,
            String serviceId,
            String displayName,
            UUID ownerTeamId,
            String ownerTeamName,
            String communicationMode,
            String lifecycleStatus,
            Instant lastHeartbeatAt,
            String connectionStatus,
            Long activeWorkerCount) {
    }

    public record ServiceDetailResponse(
            ServiceResponse service,
            List<ServiceCredentialResponse> credentials,
            List<PermissionContracts.ServiceProcessParticipationResponse> processParticipations,
            List<PermissionContracts.OrphanServiceTopicPermissionResponse> orphanTopicPermissions,
            List<ServiceHealthCheckResponse> recentHealthChecks,
            long inFlightJobCount,
            long failedJobCount24h) {

        public ServiceDetailResponse {
            credentials = credentials == null ? List.of() : List.copyOf(credentials);
            processParticipations = processParticipations == null ? List.of() : List.copyOf(processParticipations);
            orphanTopicPermissions = orphanTopicPermissions == null ? List.of() : List.copyOf(orphanTopicPermissions);
            recentHealthChecks = recentHealthChecks == null ? List.of() : List.copyOf(recentHealthChecks);
        }
    }

    public record ServicePageResponse(
            List<ServiceListItemResponse> items, long totalItems, int page, int pageSize) {
        public ServicePageResponse {
            items = items == null ? List.of() : List.copyOf(items);
        }
    }

    public record ServiceAvailabilityResponse(String serviceId, boolean available, String reason) {
        public static ServiceAvailabilityResponse available(String serviceId) {
            return new ServiceAvailabilityResponse(serviceId, true, null);
        }

        public static ServiceAvailabilityResponse alreadyExists(String serviceId) {
            return new ServiceAvailabilityResponse(serviceId, false, "already_exists");
        }
    }

    public record ServiceLookupResponse(
            UUID id, String name, String displayName, String status, String connectionStatus) {
    }

    // ============================================================
    // RESPONSES — CREDENTIAL
    // ============================================================

    public record ServiceCredentialResponse(
            UUID id,
            UUID serviceId,
            String label,
            String apiKeyPrefix,
            Instant issuedAt,
            Instant expiresAt,
            Instant revokedAt,
            UUID issuedBy,
            Instant lastUsedAt,
            long useCount24h) {
    }

    public record CredentialCreatedResponse(
            UUID credentialId,
            UUID serviceId,
            String credentialType,
            String secret,
            String apiKeyPrefix,
            Instant issuedAt,
            Instant expiresAt,
            String credentialStatus,
            String serviceLifecycleStatus,
            String warning) {
    }

    public record AuthenticatedServiceResponse(
            UUID serviceId,
            String serviceName,
            UUID environmentId,
            UUID organizationId,
            UUID ownerTeamId,
            Integer maxConcurrentTasks,
            BigDecimal maxTasksPerSecond) {
    }

    // ============================================================
    // RESPONSES — HEALTH CHECK / FAILURE
    // ============================================================

    public record ServiceHealthCheckResponse(
            UUID id,
            UUID serviceId,
            String status,
            String message,
            Long latencyMs,
            Map<String, Object> metadata,
            Instant checkedAt) {
    }

    public record RecentFailureItemResponse(
            UUID jobId,
            Long zeebeJobKey,
            String topicName,
            UUID processInstanceId,
            String elementId,
            String elementName,
            String errorMessage,
            Instant completedAt) {
    }

    // ============================================================
    // RESPONSES — LIVE STATS
    // ============================================================

    public record ServiceLiveStatsResponse(
            Instant timestamp,
            ServiceRef service,
            CoreLiveStats core,
            List<WorkerLiveStats> workers,
            List<TopicLiveStats> topics,
            Summary24h summary24h) {

        public ServiceLiveStatsResponse {
            workers = workers == null ? List.of() : List.copyOf(workers);
            topics = topics == null ? List.of() : List.copyOf(topics);
        }

        public record ServiceRef(
                UUID id, String name, String displayName, String status, List<TopicRef> listenedTopics) {
            public ServiceRef {
                listenedTopics = listenedTopics == null ? List.of() : List.copyOf(listenedTopics);
            }
        }

        public record TopicRef(UUID topicId, String topicName) {
        }

        public record CoreLiveStats(
                int workerOnlineCount,
                int workerRegisteredCount,
                int totalCapacity,
                int totalInFlight,
                int availableSlots,
                long pendingJobs,
                Instant oldestPendingCreatedAt) {
        }

        public record WorkerLiveStats(
                String workerId,
                int maxJobs,
                int inFlight,
                Map<String, Integer> inFlightByTopic,
                List<String> listenedTopics,
                Instant lastHeartbeat,
                String version,
                String zone,
                Instant startedAt,
                Instant oldestActiveLockedAt,
                long completed60s,
                long failed60s,
                Double avgDurationMs60s,
                Integer p95DurationMs60s,
                long unresolvedIncidentCount,
                List<UUID> recentIncidentIds) {

            public WorkerLiveStats {
                inFlightByTopic = inFlightByTopic == null ? Map.of() : Map.copyOf(inFlightByTopic);
                listenedTopics = listenedTopics == null ? List.of() : List.copyOf(listenedTopics);
                recentIncidentIds = recentIncidentIds == null ? List.of() : List.copyOf(recentIncidentIds);
            }
        }

        public record TopicLiveStats(
                UUID topicId,
                String topicName,
                int inFlight,
                long pending,
                long completed60s,
                long failed60s,
                Double avgDurationMs) {
        }

        public record Summary24h(
                long completed, long failed, double successRate, Double avgDurationMs) {
        }
    }
}