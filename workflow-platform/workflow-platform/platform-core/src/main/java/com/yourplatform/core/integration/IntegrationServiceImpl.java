package com.yourplatform.core.integration;

import com.yourplatform.core.common.audit.AuditLogWriter;
import com.yourplatform.core.common.environment.EnvironmentResolver;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.common.scope.ScopeGuard;
import com.yourplatform.core.infrastructure.http.HttpProbeService;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.infrastructure.security.CurrentUser;
import com.yourplatform.core.infrastructure.security.SecureTokenGenerator;
import com.yourplatform.core.integration.dto.*;
import com.yourplatform.core.topic.TopicRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** Implements UC-33 -> UC-40, fully independent of the Zeebe engine. */
@Service
@RequiredArgsConstructor
public class IntegrationServiceImpl implements IntegrationService {

    private static final int CLIENT_ID_LENGTH = 16;
    private static final int SECRET_LENGTH = 40;
    private static final int HEARTBEAT_ONLINE_THRESHOLD_SECONDS = 60;
    private static final Duration KAFKA_PROBE_TIMEOUT = Duration.ofSeconds(5);

    private final ServiceRepository serviceRepository;
    private final ServiceCredentialRepository serviceCredentialRepository;
    private final ServiceTopicPermissionRepository serviceTopicPermissionRepository;
    private final TopicRepository topicRepository;
    private final com.yourplatform.core.job.JobRepository jobRepository;
    private final com.yourplatform.core.incident.IncidentRepository incidentRepository;

    private final EnvironmentResolver environmentResolver;
    private final ScopeGuard scopeGuard;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;
    private final SecureTokenGenerator secureTokenGenerator;
    private final PasswordEncoder passwordEncoder;
    private final HttpProbeService httpProbeService;
    private final com.yourplatform.core.infrastructure.kafka.KafkaProbeService kafkaProbeService;

    @Override
    @Transactional
    public ServiceResponse register(String environment, RegisterServiceRequest request) {
        // Step 1: validate the service name format
        UUID environmentId = environmentResolver.resolve(environment);
        if (!request.getName().matches("^[a-z0-9_-]+$")) {
            throw BusinessException.of(ErrorCode.INVALID_SERVICE_NAME, "Service name may only contain a-z, 0-9, -, _");
        }
        // Step 2: validate Kafka topics are supplied when the channel is Kafka
        if ("kafka".equals(request.getCommunicationMode())
            && (request.getKafkaCommandTopic() == null || request.getKafkaResultTopic() == null)) {
            throw BusinessException.of(ErrorCode.KAFKA_TOPIC_REQUIRED, "Kafka command/result topics are required");
        }
        // Step 3: check for duplicate names within the environment
        if (serviceRepository.findByEnvironmentIdAndNameAndDeletedAtIsNull(environmentId, request.getName()).isPresent()) {
            throw BusinessException.of(ErrorCode.SERVICE_NAME_EXISTS, "Service name already exists");
        }

        // Step 4: persist, starting in 'inactive' status until a credential is issued
        CurrentUser currentUser = authContextService.requireCurrentUser();
        ServiceEntity entity = new ServiceEntity();
        entity.setEnvironmentId(environmentId);
        entity.setName(request.getName());
        entity.setDisplayName(request.getDisplayName());
        entity.setDescription(request.getDescription());
        entity.setOwnerTeamId(request.getOwnerTeamId());
        entity.setStatus("inactive");
        entity.setCommunicationMode(request.getCommunicationMode());
        entity.setKafkaCommandTopic(request.getKafkaCommandTopic());
        entity.setKafkaResultTopic(request.getKafkaResultTopic());
        entity.setMaxConcurrentTasks(request.getMaxConcurrentTasks());
        entity.setMaxTasksPerSecond(request.getMaxTasksPerSecond());
        entity.setConnectionStatus("offline");
        entity.setCreatedBy(currentUser.getId());
        entity = serviceRepository.save(entity);

        // Step 5: audit log
        auditLogWriter.write(environmentId, "service.register", "service", entity.getId().toString(), entity.getName(),
            null, Map.of("communicationMode", request.getCommunicationMode()), null);

        return toServiceResponse(entity);
    }

    @Override
    @Transactional
    public CredentialResponse issueCredential(String environment, UUID serviceId, IssueCredentialRequest request) {
        // Step 1: load service
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findById(serviceId)
        .orElseThrow(() - > BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

        // Step 2: revoke the existing credential first, if requested
        if (Boolean.TRUE.equals(request.getRevokeExisting())) {
            serviceCredentialRepository.revokeAllActiveByServiceId(serviceId, authContextService.requireCurrentUser().getId(), OffsetDateTime.now());
        }

        // Step 3: generate a new client id / secret pair via the shared token generator
        String clientId = "svc_" + secureTokenGenerator.generateRandomToken(CLIENT_ID_LENGTH);
        String rawSecret = secureTokenGenerator.generateRandomToken(SECRET_LENGTH);
        String secretHash = passwordEncoder.encode(rawSecret);

        ServiceCredentialEntity credential = new ServiceCredentialEntity();
        credential.setServiceId(serviceId);
        credential.setCredentialType(request.getCredentialType());
        credential.setClientId(clientId);
        credential.setSecretHash(secretHash);
        credential.setStatus("active");
        credential.setIssuedAt(OffsetDateTime.now());
        if (request.getExpiresInDays() != null) {
            credential.setExpiresAt(OffsetDateTime.now().plusDays(request.getExpiresInDays()));
        }
        serviceCredentialRepository.save(credential);

        // Step 4: activate the service if it was inactive
        if ("inactive".equals(service.getStatus())) {
            service.setStatus("active");
            serviceRepository.save(service);
        }

        // Step 5: audit log — never log the raw secret
        auditLogWriter.write(environmentId, "service.credential_issue", "service", serviceId.toString(), service.getName(),
            null, Map.of("credentialType", request.getCredentialType(), "clientId", clientId), null);

        // Step 6: return the raw secret exactly once (formatted as "clientId.secret" for API key usage)
        CredentialResponse response = new CredentialResponse();
        response.setCredentialId(credential.getId());
        response.setCredentialType(credential.getCredentialType());
        response.setClientId(clientId);
        response.setClientSecret(clientId + "." + rawSecret);
        response.setExpiresAt(credential.getExpiresAt());
        response.setIssuedAt(credential.getIssuedAt());
        response.setWarning("Save the client_secret now. This is the only time the system displays this value.");
        return response;
    }

    @Override
    @Transactional
    public Map<String, Object> updateTopicPermissions(String environment, UUID serviceId, UpdateTopicPermissionsRequest request) {
        // Step 1: load service and validate scope
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findById(serviceId)
        .orElseThrow(() - > BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, service.getOwnerTeamId());

        // Step 2: validate every requested topic id exists in this environment
        List<UUID> validTopicIds = topicRepository.findExistingIdsIn(environmentId, request.getTopicIds());
        List<UUID> invalid = request.getTopicIds().stream().filter(t -> !validTopicIds.contains(t)).collect(Collectors.toList());
        if (!invalid.isEmpty()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Unknown topic id(s): " + invalid);
        }

        // Step 3: diff current active permissions vs the requested set
        List<UUID> currentTopicIds = serviceTopicPermissionRepository.findActiveTopicIdsByServiceId(serviceId);
        List<UUID> toRevoke = currentTopicIds.stream().filter(t -> !request.getTopicIds().contains(t)).collect(Collectors.toList());
        List<UUID> toGrant = request.getTopicIds().stream().filter(t -> !currentTopicIds.contains(t)).collect(Collectors.toList());

        // Step 4: apply the diff
        OffsetDateTime now = OffsetDateTime.now();
        serviceTopicPermissionRepository.revokeByServiceIdAndTopicIdIn(serviceId, toRevoke, now);
        for (UUID topicId : toGrant) {
            ServiceTopicPermissionEntity permission = new ServiceTopicPermissionEntity();
            permission.setServiceId(serviceId);
            permission.setTopicId(topicId);
            permission.setGrantedAt(now);
            serviceTopicPermissionRepository.save(permission);
        }

        // Step 5: audit log
        auditLogWriter.write(environmentId, "service.topic_grant", "service", serviceId.toString(), service.getName(),
            Map.of("topicIds", currentTopicIds), Map.of("topicIds", request.getTopicIds()), null);

        // Step 6: return the resulting active grant list
        var grantedTopics = topicRepository.findAllById(request.getTopicIds()).stream()
        .map(t -> Map.of("topicId", t.getId(), "topicName", t.getName(), "grantedAt", now))
        .collect(Collectors.toList());
        return Map.of("serviceId", serviceId, "grantedTopics", grantedTopics, "revokedTopicCount", toRevoke.size());
    }

    @Override
    public PageResponse<ServiceResponse> list(String environment, Integer page, Integer pageSize, String status, UUID ownerTeamId) {
        // Step 1: resolve environment and scope
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        // Step 2: delegate filtered/paginated retrieval to the repository, refresh connection_status per row
        var pageResult = serviceRepository.searchServices(environmentId, status, ownerTeamId, scopeTeamIds, PageRequest.of(page - 1, pageSize));
        return PageResponse.fromPage(pageResult, this::toServiceResponseWithConnectionRefresh);
    }

    @Override
    public ServiceDetailResponse getById(String environment, UUID id, OffsetDateTime statsFrom, OffsetDateTime statsTo) {
        // Step 1: load and scope-check
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
        .orElseThrow(() - > BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, service.getOwnerTeamId());

        // Step 2: default statistics window is the last 7 days
        OffsetDateTime from = statsFrom == null ? OffsetDateTime.now().minusDays(7) : statsFrom;
        OffsetDateTime to = statsTo == null ? OffsetDateTime.now() : statsTo;

        // Step 3: compute processing statistics from the jobs shadow table
        var stats = jobRepository.computeServiceStats(id, from, to);
        long openIncidentCount = incidentRepository.countOpenByServicePermittedTopics(id);

        ServiceDetailResponse response = new ServiceDetailResponse();
        response.setId(service.getId());
        response.setName(service.getName());
        response.setStatus(service.getStatus());
        response.setConnectionStatus(refreshConnectionStatus(service));
        response.setCommunicationMode(service.getCommunicationMode());
        response.setPermittedTopics(serviceTopicPermissionRepository.findActiveTopicSummaries(id));
        response.setStats(Map.of(
                "totalJobsProcessed", stats.totalJobsProcessed(), "successCount", stats.successCount(),
                "failureCount", stats.failureCount(), "successRate", stats.successRate(),
                "avgProcessingDurationMs", stats.avgProcessingDurationMs(), "p95ProcessingDurationMs", stats.p95ProcessingDurationMs(),
                "currentOpenIncidentCount", openIncidentCount));
        return response;
    }

    @Override
    @Transactional
    public ServiceResponse update(String environment, UUID id, UpdateServiceRequest request) {
        // Step 1: load service (Platform Admin only per permission table, enforced by controller-level security)
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
        .orElseThrow(() - > BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

        // Step 2: apply UC-38 (communication channel) and UC-40 (rate limits) updates
        if (request.getCommunicationMode() != null) service.setCommunicationMode(request.getCommunicationMode());
        if (request.getKafkaCommandTopic() != null) service.setKafkaCommandTopic(request.getKafkaCommandTopic());
        if (request.getKafkaResultTopic() != null) service.setKafkaResultTopic(request.getKafkaResultTopic());
        if (request.getMaxConcurrentTasks() != null) service.setMaxConcurrentTasks(request.getMaxConcurrentTasks());
        if (request.getMaxTasksPerSecond() != null) service.setMaxTasksPerSecond(request.getMaxTasksPerSecond());
        serviceRepository.save(service);

        // Step 3: audit log
        auditLogWriter.write(environmentId, "service.update", "service", id.toString(), service.getName(), null,
            Map.of("communicationMode", service.getCommunicationMode()), null);

        return toServiceResponse(service);
    }

    @Override
    public HealthCheckResponse healthCheck(String environment, UUID id) {
        // Step 1: load service
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
        .orElseThrow(() - > BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

        HealthCheckResponse response = new HealthCheckResponse();
        response.setServiceId(id);
        response.setCheckedAt(OffsetDateTime.now());

        if ("kafka".equals(service.getCommunicationMode())) {
            // Step 2a: Kafka branch — publish a probe message and wait for a reply
            long start = System.currentTimeMillis();
            boolean success = kafkaProbeService.probe(service.getKafkaCommandTopic(), KAFKA_PROBE_TIMEOUT);
            long latency = System.currentTimeMillis() - start;
            response.setConnectionStatus(success ? "online" : "offline");
            response.setProbeResult(Map.of("method", "kafka_probe", "success", success, "latencyMs", latency));
        }
        else {
            // Step 2b: REST-polling branch — evaluate freshness of the last heartbeat
            long secondsAgo = service.getLastHeartbeatAt() == null ? Long.MAX_VALUE :
            Duration.between(service.getLastHeartbeatAt(), OffsetDateTime.now()).toSeconds();
            boolean online = secondsAgo < HEARTBEAT_ONLINE_THRESHOLD_SECONDS;
            response.setConnectionStatus(online ? "online" : "offline");
            response.setLastHeartbeatSecondsAgo((int) Math.min(secondsAgo, Integer.MAX_VALUE));
            response.setProbeResult(Map.of("method", "heartbeat_check", "success", online));
        }

        // Step 3: persist the freshly evaluated connection status
        service.setConnectionStatus(response.getConnectionStatus());
        serviceRepository.save(service);
        return response;
    }

    // ---------------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------------

    private String refreshConnectionStatus(ServiceEntity service) {
        if (service.getLastHeartbeatAt() == null) return "offline";
        long secondsAgo = Duration.between(service.getLastHeartbeatAt(), OffsetDateTime.now()).toSeconds();
        return secondsAgo < HEARTBEAT_ONLINE_THRESHOLD_SECONDS ? "online" : "offline";
    }

    private ServiceResponse toServiceResponseWithConnectionRefresh(ServiceEntity entity) {
        entity.setConnectionStatus(refreshConnectionStatus(entity));
        return toServiceResponse(entity);
    }

    private ServiceResponse toServiceResponse(ServiceEntity entity) {
        ServiceResponse dto = new ServiceResponse();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setDisplayName(entity.getDisplayName());
        dto.setStatus(entity.getStatus());
        dto.setConnectionStatus(entity.getConnectionStatus());
        dto.setCommunicationMode(entity.getCommunicationMode());
        dto.setOwnerTeamId(entity.getOwnerTeamId());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }
}
