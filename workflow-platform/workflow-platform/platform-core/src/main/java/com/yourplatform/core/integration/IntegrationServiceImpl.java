package com.yourplatform.core.integration;

import com.yourplatform.core.common.audit.AuditLogWriter;
import com.yourplatform.core.common.environment.EnvironmentResolver;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.common.scope.ScopeGuard;
import com.yourplatform.core.common.scope.ScopedPrincipal;
import com.yourplatform.core.infrastructure.kafka.KafkaProbeService;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.infrastructure.security.CurrentServicePrincipal;
import com.yourplatform.core.infrastructure.security.CurrentUser;
import com.yourplatform.core.infrastructure.security.SecureTokenGenerator;
import com.yourplatform.core.integration.dto.*;
import com.yourplatform.core.job.JobRepository;
import com.yourplatform.core.topic.TopicEntity;
import com.yourplatform.core.topic.TopicRepository;
import com.yourplatform.core.user.TeamEntity;
import com.yourplatform.core.user.TeamRepository;
import com.yourplatform.core.user.UserEntity;
import com.yourplatform.core.user.UserRepository;
import com.yourplatform.core.incident.IncidentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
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
    private final ServiceProcessPermissionRepository serviceProcessPermissionRepository;
    private final TopicRepository topicRepository;
    private final JobRepository jobRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final IncidentRepository incidentRepository;
    private final ServiceHealthCheckRepository serviceHealthCheckRepository;
    private final EnvironmentResolver environmentResolver;
    private final ScopeGuard scopeGuard;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;
    private final SecureTokenGenerator secureTokenGenerator;
    private final PasswordEncoder passwordEncoder;
    private final KafkaProbeService kafkaProbeService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public ServiceResponse register(String environment, RegisterServiceRequest request) {
        // Step 1: Resolve the target environment ID and validate service name format
        UUID environmentId = environmentResolver.resolve(environment);
        if (!request.getName().matches("^[a-z0-9_-]+$")) {
            throw BusinessException.of(ErrorCode.INVALID_SERVICE_NAME, "Service name must only contain a-z, 0-9, -, _");
        }

        // Step 2: Validate Kafka topics are supplied when the channel mode is Kafka
        if ("kafka".equals(request.getCommunicationMode())
                && (request.getKafkaCommandTopic() == null || request.getKafkaResultTopic() == null)) {
            throw BusinessException.of(ErrorCode.KAFKA_TOPIC_REQUIRED,
                    "Kafka mode requires both command and result topics");
        }

        // Step 3: Check for duplicate names within the environment scope
        if (serviceRepository.findByEnvironmentIdAndNameAndDeletedAtIsNull(environmentId, request.getName())
                .isPresent()) {
            throw BusinessException.of(ErrorCode.SERVICE_NAME_EXISTS, "Service ID already exists");
        }

        // Step 4: Persist, starting in 'inactive' status until a credential is issued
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

        // Step 5: Write creation events to the system audit trail
        auditLogWriter.write(environmentId, "service.register", "service", entity.getId().toString(),
                entity.getDisplayName(),
                null, Map.of("communicationMode", request.getCommunicationMode()), null);

        return toServiceResponse(entity);
    }

    @Override
    @Transactional
    public CredentialResponse issueCredential(String environment, UUID serviceId, IssueCredentialRequest request) {
        // Step 1: Load target service entity from the database
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(serviceId, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

        // Step 2: Enforce scope-based access protection
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, service.getOwnerTeamId());

        // Step 3: Revoke the existing credential first, if requested
        if (Boolean.TRUE.equals(request.getRevokeExisting())) {
            serviceCredentialRepository.revokeAllActiveByServiceId(serviceId, currentUser.getId(), Instant.now());
        }

        // Step 4: Generate a new client ID and raw secret pair
        String clientId = "svc_" + secureTokenGenerator.generateRandomToken(CLIENT_ID_LENGTH);
        String rawSecret = secureTokenGenerator.generateRandomToken(SECRET_LENGTH);
        String secretHash = passwordEncoder.encode(rawSecret);

        // Step 5: Populate and save the credential using Instant timestamps
        ServiceCredentialEntity credential = new ServiceCredentialEntity();
        credential.setServiceId(serviceId);
        credential.setCredentialType(request.getCredentialType() != null ? request.getCredentialType() : "api_key");
        credential.setClientId(clientId);
        credential.setSecretHash(secretHash);
        credential.setStatus("active");
        credential.setIssuedAt(Instant.now());
        int days = request.getExpiresInDays() != null ? request.getExpiresInDays() : 90;
        credential.setExpiresAt(Instant.now().plus(Duration.ofDays(days)));
        serviceCredentialRepository.save(credential);

        // Step 6: Activate the service status if it was inactive
        if ("inactive".equals(service.getStatus())) {
            service.setStatus("active");
            serviceRepository.save(service);
        }

        // Step 7: Log the creation event to the system audit trail
        auditLogWriter.write(environmentId, "service.credential_issue", "service", serviceId.toString(),
                service.getDisplayName(),
                null, Map.of("clientId", clientId, "expiresInDays", days), null);

        // Step 8: Return the credential details to the caller
        CredentialResponse response = new CredentialResponse();
        response.setCredentialId(credential.getId());
        response.setCredentialType(credential.getCredentialType());
        response.setClientId(clientId);
        response.setClientSecret(clientId + "." + rawSecret);
        response.setExpiresAt(credential.getExpiresAt());
        response.setIssuedAt(credential.getIssuedAt());
        response.setWarning("⚠️ Store this secret now. It will never be displayed again.");
        return response;
    }

    @Override
    @Transactional
    public Map<String, Object> updateTopicPermissions(String environment, UUID serviceId,
            UpdateTopicPermissionsRequest request) {
        // Step 1: Load service and validate scope permissions
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(serviceId, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, service.getOwnerTeamId());

        // Step 2: Validate every requested topic ID exists in this environment
        List<UUID> validTopicIds = topicRepository.findExistingIdsIn(environmentId, request.getTopicIds());
        List<UUID> invalid = request.getTopicIds().stream().filter(t -> !validTopicIds.contains(t)).toList();
        if (!invalid.isEmpty()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Unknown topic id(s): " + invalid);
        }

        // Step 3: Diff current active permissions vs the requested set
        List<UUID> currentTopicIds = serviceTopicPermissionRepository.findActiveTopicIdsByServiceId(serviceId);
        List<UUID> toRevoke = currentTopicIds.stream().filter(t -> !request.getTopicIds().contains(t)).toList();
        List<UUID> toGrant = request.getTopicIds().stream().filter(t -> !currentTopicIds.contains(t)).toList();

        // Step 4: Apply revoked topics and save new topic permissions
        Instant now = Instant.now();
        serviceTopicPermissionRepository.revokeByServiceIdAndTopicIdIn(serviceId, toRevoke, now);
        for (UUID topicId : toGrant) {
            ServiceTopicPermissionEntity permission = new ServiceTopicPermissionEntity();
            permission.setServiceId(serviceId);
            permission.setTopicId(topicId);
            permission.setGrantedBy(currentUser.getId());
            permission.setGrantedAt(now);
            serviceTopicPermissionRepository.save(permission);
        }

        // Step 5: Log the update event into the system audit trail
        auditLogWriter.write(environmentId, "service.topic_permissions_update", "service", serviceId.toString(),
                service.getDisplayName(),
                Map.of("revokedCount", toRevoke.size()),
                Map.of("grantedCount", toGrant.size(), "activeTopicIds", request.getTopicIds()), null);

        return Map.of("serviceId", serviceId, "activeTopicCount", request.getTopicIds().size(), "revokedCount",
                toRevoke.size());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ServiceResponse> list(String environment, Integer page, Integer pageSize, String status,
            UUID ownerTeamId) {
        // Step 1: Resolve the environment and team scopes
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        // Step 2: Fetch and map the paginated list items
        var pageResult = serviceRepository.searchServices(environmentId, status, ownerTeamId, scopeTeamIds,
                PageRequest.of(page - 1, pageSize));
        return PageResponse.fromPage(pageResult, this::toServiceResponseWithConnectionRefresh);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceDetailResponse getById(String environment, UUID id, Instant statsFrom, Instant statsTo) {
        // Step 1: Load and verify definition permissions
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
        scopeGuard.assertInScope(currentUser(), service.getOwnerTeamId());

        // Step 2: Default stats range boundary
        Instant from = statsFrom == null ? Instant.now().minus(7, java.time.temporal.ChronoUnit.DAYS) : statsFrom;
        Instant to = statsTo == null ? Instant.now() : statsTo;

        // Step 3: Compute aggregate statistics and pull permitted topics
        var statsProjection = jobRepository.computeServiceStats(id, from, to);
        long openIncidentCount = incidentRepository.countOpenByServicePermittedTopics(id);

        List<ServiceDetailResponse.PermittedTopic> permittedTopics = serviceTopicPermissionRepository
                .findActiveTopicSummaries(id).stream()
                .map(m -> ServiceDetailResponse.PermittedTopic.builder()
                        .topicId((UUID) m.get("topicId"))
                        .topicName((String) m.get("topicName"))
                        .build())
                .toList();

        // Step 4: Map properties and return detail response
        ServiceDetailResponse response = new ServiceDetailResponse();
        response.setId(service.getId());
        response.setName(service.getName());
        response.setStatus(service.getStatus());
        response.setConnectionStatus(refreshConnectionStatus(service));
        response.setCommunicationMode(service.getCommunicationMode());
        response.setPermittedTopics(permittedTopics);

        ServiceDetailResponse.Stats stats = ServiceDetailResponse.Stats.builder()
                .totalJobsProcessed((int) statsProjection.totalJobsProcessed())
                .successCount((int) statsProjection.successCount())
                .failureCount((int) statsProjection.failureCount())
                .successRate(java.math.BigDecimal.valueOf(statsProjection.successRate()))
                .avgProcessingDurationMs(java.math.BigDecimal.valueOf(statsProjection.avgProcessingDurationMs()))
                .p95ProcessingDurationMs(java.math.BigDecimal.valueOf(statsProjection.p95ProcessingDurationMs()))
                .currentOpenIncidentCount((int) openIncidentCount)
                .build();
        response.setStats(stats);

        return response;
    }

    @Override
    @Transactional
    public ServiceResponse update(String environment, UUID id, UpdateServiceRequest request) {
        // Step 1: Load and verify target service entity
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
        scopeGuard.assertInScope(currentUser(), service.getOwnerTeamId());

        // Step 2: Apply config changes
        if (request.getDisplayName() != null)
            service.setDisplayName(request.getDisplayName());
        if (request.getDescription() != null)
            service.setDescription(request.getDescription());
        if (request.getCommunicationMode() != null)
            service.setCommunicationMode(request.getCommunicationMode());
        if (request.getKafkaCommandTopic() != null)
            service.setKafkaCommandTopic(request.getKafkaCommandTopic());
        if (request.getKafkaResultTopic() != null)
            service.setKafkaResultTopic(request.getKafkaResultTopic());
        if (request.getMaxConcurrentTasks() != null)
            service.setMaxConcurrentTasks(request.getMaxConcurrentTasks());
        if (request.getMaxTasksPerSecond() != null)
            service.setMaxTasksPerSecond(request.getMaxTasksPerSecond());
        serviceRepository.save(service);

        // Step 3: Write update logs
        auditLogWriter.write(environmentId, "service.update", "service", id.toString(), service.getDisplayName(), null,
                Map.of("communicationMode", service.getCommunicationMode(), "maxConcurrent",
                        service.getMaxConcurrentTasks()),
                null);

        return toServiceResponse(service);
    }

    @Override
    @Transactional
    public HealthCheckResponse healthCheck(String environment, UUID id) {
        // Step 1: Resolve context and load service
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
        scopeGuard.assertInScope(currentUser(), service.getOwnerTeamId());

        HealthCheckResponse response = new HealthCheckResponse();
        response.setServiceId(id);
        response.setCheckedAt(Instant.now());

        ServiceHealthCheckEntity.ServiceHealthCheckEntityBuilder logBuilder = ServiceHealthCheckEntity.builder()
                .serviceId(id)
                .checkedAt(Instant.now());

        // Step 2: Trigger health checks based on the communication channel
        if ("kafka".equals(service.getCommunicationMode())) {
            long start = System.currentTimeMillis();
            boolean success = kafkaProbeService.probe(service.getKafkaCommandTopic(), KAFKA_PROBE_TIMEOUT);
            long latency = System.currentTimeMillis() - start;

            response.setConnectionStatus(success ? "online" : "offline");
            response.setProbeResult(HealthCheckResponse.ProbeResult.builder()
                    .method("kafka_probe")
                    .success(success)
                    .latencyMs((int) latency)
                    .detail(success ? "Pong reply matched correlationId" : "Kafka response timeout")
                    .build());

            logBuilder.method("kafka_probe")
                    .success(success)
                    .latencyMs((int) latency)
                    .errorDetail(success ? null : "Kafka response timeout");
        } else {
            long secondsAgo = service.getLastHeartbeatAt() == null ? Long.MAX_VALUE
                    : Duration.between(service.getLastHeartbeatAt(), Instant.now()).toSeconds();
            boolean online = secondsAgo < HEARTBEAT_ONLINE_THRESHOLD_SECONDS;

            response.setConnectionStatus(online ? "online" : "offline");
            response.setLastHeartbeatSecondsAgo((int) Math.min(secondsAgo, Integer.MAX_VALUE));
            response.setProbeResult(HealthCheckResponse.ProbeResult.builder()
                    .method("heartbeat_check")
                    .success(online)
                    .latencyMs(0)
                    .detail(online ? "Active heartbeat fresh" : "Heartbeat missing or timed out")
                    .build());

            logBuilder.method("rest_heartbeat")
                    .success(online)
                    .latencyMs(0)
                    .errorDetail(online ? null : "Heartbeat timeout (last active: " + secondsAgo + "s ago)");
        }

        // Step 3: Save results and update live status attributes
        serviceHealthCheckRepository.save(logBuilder.build());
        service.setConnectionStatus(response.getConnectionStatus());
        serviceRepository.save(service);

        // Step 4: Write diagnostic tracking details to audit log
        auditLogWriter.write(environmentId, "service.health_check", "service", id.toString(), service.getDisplayName(),
                null, Map.of("connectionStatus", response.getConnectionStatus()), null);

        return response;
    }

    @Override
    @Transactional
    public Map<String, Object> updateProcessPermissions(String environment, UUID serviceId,
            UpdateProcessPermissionsRequest request) {
        // Step 1: Resolve context and verify permissions
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(serviceId, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, service.getOwnerTeamId());

        // Step 2: Revoke active process permissions not present in the update payload
        List<ServiceProcessPermissionEntity> activePermissions = serviceProcessPermissionRepository
                .findByServiceIdAndRevokedAtIsNull(serviceId);

        Instant now = Instant.now();
        for (var perm : activePermissions) {
            if (!request.getProcessDefinitionIds().contains(perm.getProcessDefinitionId())) {
                perm.setRevokedAt(now);
                serviceProcessPermissionRepository.save(perm);
            }
        }

        // Step 3: Grant newly requested process permissions
        List<UUID> existingActiveIds = activePermissions.stream()
                .map(ServiceProcessPermissionEntity::getProcessDefinitionId)
                .toList();

        for (UUID procId : request.getProcessDefinitionIds()) {
            if (!existingActiveIds.contains(procId)) {
                ServiceProcessPermissionEntity perm = new ServiceProcessPermissionEntity();
                perm.setServiceId(serviceId);
                perm.setProcessDefinitionId(procId);
                perm.setGrantedAt(now);
                perm.setGrantedBy(currentUser.getId());
                serviceProcessPermissionRepository.save(perm);
            }
        }

        return Map.of("serviceId", serviceId, "updated", true);
    }

    @Override
    @Transactional
    public void unregisterService(String environment, UUID id) {
        // Step 1: Resolve context and verify admin permissions
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

        CurrentUser currentUser = authContextService.requireCurrentUser();
        if (!currentUser.isPlatformAdmin()) {
            throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Only Platform Admin can unregister services");
        }

        // Step 2: Validate safety checks (refuse unregistration if jobs are locked)
        long activeJobsCount = jobRepository.countByLockedByServiceIdAndStatus(id, "locked");
        if (activeJobsCount > 0) {
            throw BusinessException.of(ErrorCode.INSTANCE_STILL_RUNNING,
                    "Cannot unregister: service currently has " + activeJobsCount + " active locked jobs");
        }

        Instant now = Instant.now();
        // Step 3: Revoke all credentials linked to the service
        serviceCredentialRepository.revokeAllActiveByServiceId(id, currentUser.getId(), now);

        // Step 4: Perform soft-delete updates
        service.setDeletedAt(now);
        service.setStatus("inactive");
        service.setConnectionStatus("offline");
        serviceRepository.save(service);

        // Step 5: Write unregistration event to audit logs
        auditLogWriter.write(environmentId, "service.unregister", "service", id.toString(), service.getDisplayName(),
                Map.of("status", "active"), Map.of("status", "deleted"), "Manual unregistration completed");
    }

    @Override
    @Transactional
    public void revokeCredential(String environment, UUID id, UUID credId) {
        // Step 1: Resolve context and load target service
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

        // Step 2: Assert permissions scope
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, service.getOwnerTeamId());

        // Step 3: Load target credential and verify it belongs to the service
        ServiceCredentialEntity credential = serviceCredentialRepository.findById(credId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Credential details not found"));

        if (!credential.getServiceId().equals(id)) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Credential does not match the target service ID");
        }

        // Step 4: Perform revocation update
        credential.setStatus("revoked");
        credential.setRevokedAt(Instant.now());
        credential.setRevokedBy(currentUser.getId());
        serviceCredentialRepository.save(credential);

        // Step 5: Flip service back to Inactive if no active credentials remain
        long activeCount = serviceCredentialRepository.countByServiceIdAndStatus(id, "active");
        if (activeCount == 0) {
            service.setStatus("inactive");
            serviceRepository.save(service);
        }

        // Step 6: Log credential revocation event
        auditLogWriter.write(environmentId, "service.credential_revoke", "service", id.toString(),
                service.getDisplayName(),
                Map.of("clientId", credential.getClientId()), Map.of("status", "revoked"), null);
    }

    @Override
    @Transactional
    public ServiceResponse suspendService(String environment, UUID id, String reason) {
        // Step 1: Resolve context, load service and assert scope permissions
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, service.getOwnerTeamId());

        // Step 2: Transition status to suspended
        service.setStatus("suspended");
        serviceRepository.save(service);

        // Step 3: Record event in audit trail
        auditLogWriter.write(environmentId, "service.suspend", "service", id.toString(), service.getDisplayName(),
                Map.of("status", "active"), Map.of("status", "suspended"), reason);

        return toServiceResponse(service);
    }

    @Override
    @Transactional
    public ServiceResponse activateService(String environment, UUID id) {
        // Step 1: Resolve environment and check target service exists
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

        // Step 2: Verify user permissions
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, service.getOwnerTeamId());

        // Step 3: Enforce activation constraint (must have at least one active API Key)
        long activeKeys = serviceCredentialRepository.countByServiceIdAndStatus(id, "active");
        if (activeKeys == 0) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR,
                    "Cannot activate: Service must have at least one active API Key");
        }

        // Step 4: Perform activation update
        service.setStatus("active");
        serviceRepository.save(service);

        // Step 5: Log activation event to audit trail
        auditLogWriter.write(environmentId, "service.activate", "service", id.toString(), service.getDisplayName(),
                Map.of("status", "suspended"), Map.of("status", "active"), null);

        return toServiceResponse(service);
    }

    @Scheduled(cron = "0 0 0 * * *") // Daily midnight cleanups
    @Transactional
    public void executeMidnightMaintenance() {
        log.info("Starting integration systems cleanup and maintenance task...");
        Instant now = Instant.now();

        // Step 1: Find and expire all active expired credentials
        List<ServiceCredentialEntity> expiredKeys = serviceCredentialRepository.findAllActiveExpired(now);
        for (ServiceCredentialEntity key : expiredKeys) {
            key.setStatus("expired");
            serviceCredentialRepository.save(key);

            reEvaluateServiceStatus(key.getServiceId());

            auditLogWriter.write(null, "service.credential_expired_auto", "service_credential", key.getId().toString(),
                    key.getClientId(), Map.of("status", "active"), Map.of("status", "expired"),
                    "Automatic expiration system cleanup");
        }

        // Step 2: Prune records older than 90 days from the health checks history table
        Instant retentionThreshold = now.minus(Duration.ofDays(90));
        int deletedChecks = serviceHealthCheckRepository.deleteExpiredHealthChecks(retentionThreshold);
        log.info("Maintenance cleanup complete. Pruned {} old health check records.", deletedChecks);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceLookupResponse> lookupActiveServices(String environment) {
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        // Gọi trực tiếp qua ServiceRepository đã đóng gói JPQL (Không gọi trực tiếp
        // entityManager)
        return serviceRepository.lookupActiveServices(environmentId, scopeTeamIds, 200);
    }

    private void reEvaluateServiceStatus(UUID serviceId) {
        // Step 1: Auto-inactive service if no active credentials remain
        serviceRepository.findById(serviceId).ifPresent(service -> {
            long activeCount = serviceCredentialRepository.countByServiceIdAndStatus(serviceId, "active");
            if (activeCount == 0) {
                service.setStatus("inactive");
                serviceRepository.save(service);
            }
        });
    }

    private String refreshConnectionStatus(ServiceEntity service) {
        // Step 1: Evaluate REST heartbeat connection status
        if (service.getLastHeartbeatAt() == null)
            return "offline";
        long secondsAgo = Duration.between(service.getLastHeartbeatAt(), Instant.now()).toSeconds();
        return secondsAgo < HEARTBEAT_ONLINE_THRESHOLD_SECONDS ? "online" : "offline";
    }

    private ServiceResponse toServiceResponseWithConnectionRefresh(ServiceEntity entity) {
        entity.setConnectionStatus(refreshConnectionStatus(entity));
        return toServiceResponse(entity);
    }

    private ServiceResponse toServiceResponse(ServiceEntity entity) {
        // Step 1: Build basic service response payload
        ServiceResponse dto = new ServiceResponse();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setDisplayName(entity.getDisplayName());
        dto.setStatus(entity.getStatus());
        dto.setConnectionStatus(entity.getConnectionStatus());
        dto.setCommunicationMode(entity.getCommunicationMode());
        dto.setOwnerTeamId(entity.getOwnerTeamId());
        if (entity.getOwnerTeamId() != null) {
            teamRepository.findById(entity.getOwnerTeamId())
                    .ifPresent(team -> dto.setOwnerTeamName(team.getDisplayName()));
        }
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }

    private CurrentUser currentUser() {
        return authContextService.requireCurrentUser();
    }

    private ScopedPrincipal currentPrincipal() {
        // Step 1: Simple type-safe return to prevent type inference failures on map()
        Optional<CurrentUser> userOpt = authContextService.getCurrentUser();
        if (userOpt.isPresent()) {
            return userOpt.get();
        }
        return authContextService.requireCurrentServicePrincipal();
    }
}