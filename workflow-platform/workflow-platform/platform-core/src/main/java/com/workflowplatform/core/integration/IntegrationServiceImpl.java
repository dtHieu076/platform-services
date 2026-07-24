package com.workflowplatform.core.integration;

import com.workflowplatform.core.common.audit.AuditLogWriter;
import com.workflowplatform.core.common.environment.EnvironmentResolver;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.common.scope.ScopeGuard;
import com.workflowplatform.core.common.scope.ScopedPrincipal;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.infrastructure.security.CurrentServicePrincipal;
import com.workflowplatform.core.infrastructure.security.CurrentUser;
import com.workflowplatform.core.infrastructure.security.SecureTokenGenerator;
import com.workflowplatform.core.integration.dto.*;
import com.workflowplatform.core.job.JobRepository;
import com.workflowplatform.core.topic.TopicEntity;
import com.workflowplatform.core.topic.TopicRepository;
import com.workflowplatform.core.user.TeamEntity;
import com.workflowplatform.core.user.TeamRepository;
import com.workflowplatform.core.user.UserEntity;
import com.workflowplatform.core.user.UserRepository;
import com.workflowplatform.core.incident.IncidentRepository;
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

@Slf4j
@Service
@RequiredArgsConstructor
public class IntegrationServiceImpl implements IntegrationService {

    private static final int CLIENT_ID_LENGTH = 16;
    private static final int SECRET_LENGTH = 40;
    private static final int HEARTBEAT_ONLINE_THRESHOLD_SECONDS = 60;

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
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public ServiceResponse register(String environment, RegisterServiceRequest request) {
        UUID environmentId = environmentResolver.resolve(environment);
        if (!request.getName().matches("^[a-z0-9_-]+$")) {
            throw BusinessException.of(ErrorCode.INVALID_SERVICE_NAME, "Service name must only contain a-z, 0-9, -, _");
        }

        // Từ chối bất kỳ chế độ giao tiếp nào khác ngoài rest_polling
        if (!"rest_polling".equals(request.getCommunicationMode())) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Chế độ giao tiếp này hiện không còn được hỗ trợ.");
        }

        if (serviceRepository.findByEnvironmentIdAndNameAndDeletedAtIsNull(environmentId, request.getName()).isPresent()) {
            throw BusinessException.of(ErrorCode.SERVICE_NAME_EXISTS, "Service ID already exists");
        }

        CurrentUser currentUser = authContextService.requireCurrentUser();
        ServiceEntity entity = new ServiceEntity();
        entity.setEnvironmentId(environmentId);
        entity.setName(request.getName());
        entity.setDisplayName(request.getDisplayName());
        entity.setDescription(request.getDescription());
        entity.setOwnerTeamId(request.getOwnerTeamId());
        entity.setStatus("inactive");
        entity.setCommunicationMode(request.getCommunicationMode());
        entity.setMaxConcurrentTasks(request.getMaxConcurrentTasks());
        entity.setMaxTasksPerSecond(request.getMaxTasksPerSecond());
        entity.setConnectionStatus("offline");
        entity.setCreatedBy(currentUser.getId());
        entity = serviceRepository.save(entity);

        auditLogWriter.write(environmentId, "service.register", "service", entity.getId().toString(),
                entity.getDisplayName(), null, Map.of("communicationMode", request.getCommunicationMode()), null);

        return toServiceResponse(entity);
    }

    @Override
    @Transactional
    public CredentialResponse issueCredential(String environment, UUID serviceId, IssueCredentialRequest request) {
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(serviceId, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, service.getOwnerTeamId());

        if (Boolean.TRUE.equals(request.getRevokeExisting())) {
            serviceCredentialRepository.revokeAllActiveByServiceId(serviceId, currentUser.getId(), Instant.now());
        }

        String clientId = "svc_" + secureTokenGenerator.generateRandomToken(CLIENT_ID_LENGTH);
        String rawSecret = secureTokenGenerator.generateRandomToken(SECRET_LENGTH);
        String secretHash = passwordEncoder.encode(rawSecret);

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

        if ("inactive".equals(service.getStatus())) {
            service.setStatus("active");
            serviceRepository.save(service);
        }

        auditLogWriter.write(environmentId, "service.credential_issue", "service", serviceId.toString(),
                service.getDisplayName(), null, Map.of("clientId", clientId, "expiresInDays", days), null);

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
    public Map<String, Object> updateTopicPermissions(String environment, UUID serviceId, UpdateTopicPermissionsRequest request) {
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(serviceId, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, service.getOwnerTeamId());

        List<UUID> validTopicIds = topicRepository.findExistingIdsIn(environmentId, request.getTopicIds());
        List<UUID> invalid = request.getTopicIds().stream().filter(t -> !validTopicIds.contains(t)).toList();
        if (!invalid.isEmpty()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Unknown topic id(s): " + invalid);
        }

        List<UUID> currentTopicIds = serviceTopicPermissionRepository.findActiveTopicIdsByServiceId(serviceId);
        List<UUID> toRevoke = currentTopicIds.stream().filter(t -> !request.getTopicIds().contains(t)).toList();
        List<UUID> toGrant = request.getTopicIds().stream().filter(t -> !currentTopicIds.contains(t)).toList();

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

        auditLogWriter.write(environmentId, "service.topic_permissions_update", "service", serviceId.toString(),
                service.getDisplayName(), Map.of("revokedCount", toRevoke.size()),
                Map.of("grantedCount", toGrant.size(), "activeTopicIds", request.getTopicIds()), null);

        return Map.of("serviceId", serviceId, "activeTopicCount", request.getTopicIds().size(), "revokedCount", toRevoke.size());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ServiceResponse> list(String environment, Integer page, Integer pageSize, String status, UUID ownerTeamId) {
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        var pageResult = serviceRepository.searchServices(environmentId, status, ownerTeamId, scopeTeamIds, PageRequest.of(page - 1, pageSize));
        return PageResponse.fromPage(pageResult, this::toServiceResponseWithConnectionRefresh);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceDetailResponse getById(String environment, UUID id, Instant statsFrom, Instant statsTo) {
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
        scopeGuard.assertInScope(currentUser(), service.getOwnerTeamId());

        Instant from = statsFrom == null ? Instant.now().minus(7, java.time.temporal.ChronoUnit.DAYS) : statsFrom;
        Instant to = statsTo == null ? Instant.now() : statsTo;

        var statsProjection = jobRepository.computeServiceStats(id, from, to);
        long openIncidentCount = incidentRepository.countOpenByServicePermittedTopics(id);

        List<ServiceDetailResponse.PermittedTopic> permittedTopics = serviceTopicPermissionRepository
                .findActiveTopicSummaries(id).stream()
                .map(m -> ServiceDetailResponse.PermittedTopic.builder()
                        .topicId((UUID) m.get("topicId"))
                        .topicName((String) m.get("topicName"))
                        .build())
                .toList();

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
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
        scopeGuard.assertInScope(currentUser(), service.getOwnerTeamId());

        if (request.getDisplayName() != null)
            service.setDisplayName(request.getDisplayName());
        if (request.getDescription() != null)
            service.setDescription(request.getDescription());
        if (request.getCommunicationMode() != null) {
            if (!"rest_polling".equals(request.getCommunicationMode())) {
                throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Chế độ giao tiếp này hiện không hỗ trợ.");
            }
            service.setCommunicationMode(request.getCommunicationMode());
        }
        if (request.getMaxConcurrentTasks() != null)
            service.setMaxConcurrentTasks(request.getMaxConcurrentTasks());
        if (request.getMaxTasksPerSecond() != null)
            service.setMaxTasksPerSecond(request.getMaxTasksPerSecond());
        serviceRepository.save(service);

        auditLogWriter.write(environmentId, "service.update", "service", id.toString(), service.getDisplayName(), null,
                Map.of("communicationMode", service.getCommunicationMode(), "maxConcurrent", service.getMaxConcurrentTasks()), null);

        return toServiceResponse(service);
    }

    @Override
    @Transactional
    public HealthCheckResponse healthCheck(String environment, UUID id) {
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
        scopeGuard.assertInScope(currentUser(), service.getOwnerTeamId());

        if (!"rest_polling".equals(service.getCommunicationMode())) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Dịch vụ đang cấu hình chế độ không còn được hỗ trợ để chạy Health Check.");
        }

        HealthCheckResponse response = new HealthCheckResponse();
        response.setServiceId(id);
        response.setCheckedAt(Instant.now());

        ServiceHealthCheckEntity.ServiceHealthCheckEntityBuilder logBuilder = ServiceHealthCheckEntity.builder()
                .serviceId(id)
                .checkedAt(Instant.now());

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

        serviceHealthCheckRepository.save(logBuilder.build());
        service.setConnectionStatus(response.getConnectionStatus());
        serviceRepository.save(service);

        auditLogWriter.write(environmentId, "service.health_check", "service", id.toString(), service.getDisplayName(),
                null, Map.of("connectionStatus", response.getConnectionStatus()), null);

        return response;
    }

    @Override
    @Transactional
    public Map<String, Object> updateProcessPermissions(String environment, UUID serviceId, UpdateProcessPermissionsRequest request) {
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(serviceId, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, service.getOwnerTeamId());

        List<ServiceProcessPermissionEntity> activePermissions = serviceProcessPermissionRepository
                .findByServiceIdAndRevokedAtIsNull(serviceId);

        Instant now = Instant.now();
        for (var perm : activePermissions) {
            if (!request.getProcessDefinitionIds().contains(perm.getProcessDefinitionId())) {
                perm.setRevokedAt(now);
                serviceProcessPermissionRepository.save(perm);
            }
        }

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
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

        CurrentUser currentUser = authContextService.requireCurrentUser();
        if (!currentUser.isPlatformAdmin()) {
            throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Only Platform Admin can unregister services");
        }

        long activeJobsCount = jobRepository.countByLockedByServiceIdAndStatus(id, "locked");
        if (activeJobsCount > 0) {
            throw BusinessException.of(ErrorCode.INSTANCE_STILL_RUNNING,
                    "Cannot unregister: service currently has " + activeJobsCount + " active locked jobs");
        }

        Instant now = Instant.now();
        serviceCredentialRepository.revokeAllActiveByServiceId(id, currentUser.getId(), now);

        service.setDeletedAt(now);
        service.setStatus("inactive");
        service.setConnectionStatus("offline");
        serviceRepository.save(service);

        auditLogWriter.write(environmentId, "service.unregister", "service", id.toString(), service.getDisplayName(),
                Map.of("status", "active"), Map.of("status", "deleted"), "Manual unregistration completed");
    }

    @Override
    @Transactional
    public void revokeCredential(String environment, UUID id, UUID credId) {
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, service.getOwnerTeamId());

        ServiceCredentialEntity credential = serviceCredentialRepository.findById(credId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Credential details not found"));

        if (!credential.getServiceId().equals(id)) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Credential does not match the target service ID");
        }

        credential.setStatus("revoked");
        credential.setRevokedAt(Instant.now());
        credential.setRevokedBy(currentUser.getId());
        serviceCredentialRepository.save(credential);

        long activeCount = serviceCredentialRepository.countByServiceIdAndStatus(id, "active");
        if (activeCount == 0) {
            service.setStatus("inactive");
            serviceRepository.save(service);
        }

        auditLogWriter.write(environmentId, "service.credential_revoke", "service", id.toString(),
                service.getDisplayName(), Map.of("clientId", credential.getClientId()), Map.of("status", "revoked"), null);
    }

    @Override
    @Transactional
    public ServiceResponse suspendService(String environment, UUID id, String reason) {
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, service.getOwnerTeamId());

        service.setStatus("suspended");
        serviceRepository.save(service);

        auditLogWriter.write(environmentId, "service.suspend", "service", id.toString(), service.getDisplayName(),
                Map.of("status", "active"), Map.of("status", "suspended"), reason);

        return toServiceResponse(service);
    }

    @Override
    @Transactional
    public ServiceResponse activateService(String environment, UUID id) {
        UUID environmentId = environmentResolver.resolve(environment);
        ServiceEntity service = serviceRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, service.getOwnerTeamId());

        long activeKeys = serviceCredentialRepository.countByServiceIdAndStatus(id, "active");
        if (activeKeys == 0) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR,
                    "Cannot activate: Service must have at least one active API Key");
        }

        service.setStatus("active");
        serviceRepository.save(service);

        auditLogWriter.write(environmentId, "service.activate", "service", id.toString(), service.getDisplayName(),
                Map.of("status", "suspended"), Map.of("status", "active"), null);

        return toServiceResponse(service);
    }

    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    public void executeMidnightMaintenance() {
        log.info("Starting integration systems cleanup and maintenance task...");
        Instant now = Instant.now();

        List<ServiceCredentialEntity> expiredKeys = serviceCredentialRepository.findAllActiveExpired(now);
        for (ServiceCredentialEntity key : expiredKeys) {
            key.setStatus("expired");
            serviceCredentialRepository.save(key);

            reEvaluateServiceStatus(key.getServiceId());

            auditLogWriter.write(null, "service.credential_expired_auto", "service_credential", key.getId().toString(),
                    key.getClientId(), Map.of("status", "active"), Map.of("status", "expired"),
                    "Automatic expiration system cleanup");
        }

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

        return serviceRepository.lookupActiveServices(environmentId, scopeTeamIds, 200);
    }

    private void reEvaluateServiceStatus(UUID serviceId) {
        serviceRepository.findById(serviceId).ifPresent(service -> {
            long activeCount = serviceCredentialRepository.countByServiceIdAndStatus(serviceId, "active");
            if (activeCount == 0) {
                service.setStatus("inactive");
                serviceRepository.save(service);
            }
        });
    }

    private String refreshConnectionStatus(ServiceEntity service) {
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
}
