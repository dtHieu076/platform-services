package com.workflowplatform.core.integration.service.impl;

import com.workflowplatform.core.integration.dto.request.GenerateServiceCredentialRequest;
import com.workflowplatform.core.integration.dto.response.AuthenticatedServiceResponse;
import com.workflowplatform.core.integration.dto.response.CredentialCreatedResponse;
import com.workflowplatform.core.integration.dto.response.ServiceCredentialResponse;
import com.workflowplatform.core.integration.entity.ServiceCredentialEntity;
import com.workflowplatform.core.integration.entity.ServiceEntity;
import com.workflowplatform.core.integration.entity.enums.ServiceStatus;
import com.workflowplatform.core.integration.integration.ApiKeyHashPort;
import com.workflowplatform.core.integration.integration.IntegrationAuditPort;
import com.workflowplatform.core.integration.integration.SecretStorePort;
import com.workflowplatform.core.integration.integration.adapter.CredentialUsageTracker;
import com.workflowplatform.core.integration.mapper.ServiceMapper;
import com.workflowplatform.core.integration.policy.ServiceCredentialPolicy;
import com.workflowplatform.core.integration.repository.CredentialUsageStatsRepository;
import com.workflowplatform.core.integration.repository.ServiceCredentialRepository;
import com.workflowplatform.core.integration.repository.ServiceRepository;
import com.workflowplatform.core.integration.repository.ServiceTopicPermissionRepository;
import com.workflowplatform.core.integration.service.ServiceCredentialService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.systemconfig.repository.EnvironmentRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ServiceCredentialServiceImpl implements ServiceCredentialService {

    private static final String API_KEY_TYPE = "api_key";
    private static final int DEFAULT_EXPIRES_IN_DAYS = 90;
    private static final String SHOW_ONCE_WARNING = "Mật khẩu tạm thời này chỉ hiển thị DUY NHẤT 01 LẦN. "
            + "Vui lòng sao chép và lưu trữ ngay lập tức.";

    private final ServiceRepository services;
    private final ServiceCredentialRepository credentials;
    private final ServiceTopicPermissionRepository topicPermissions;
    private final CredentialUsageTracker usageTracker;
    private final CredentialUsageStatsRepository usageStats;
    private final ApiKeyHashPort apiKeys;
    private final SecretStorePort secretStore;
    private final IntegrationAuditPort audit;
    private final ServiceCredentialPolicy policy;
    private final ClockPort clock;
    private final EnvironmentRepository environments;

    @Override
    public CredentialCreatedResponse generate(
            UUID environmentId, UUID serviceId, GenerateServiceCredentialRequest request, UUID actorId) {

        Objects.requireNonNull(request, "request");
        Instant now = clock.now();

        ServiceEntity service = services
                .findByIdAndEnvironmentId(serviceId, environmentId)
                .orElseThrow(
                        () -> BusinessException.of(
                                ErrorCode.SERVICE_NOT_FOUND,
                                "Service không tồn tại trong environment hiện tại"));

        if (service.isDeleted() || service.statusEnum() == ServiceStatus.DELETED) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR, "Service đã bị xóa và không thể cấp credential");
        }

        policy.validateExpiresInDays(request.expiresInDays());
        int days = request.expiresInDays() == null ? DEFAULT_EXPIRES_IN_DAYS : request.expiresInDays();
        Instant expiresAt = now.plus(Duration.ofDays(days));

        List<ServiceCredentialEntity> existing = credentials.findByServiceIdOrderByIssuedAtDesc(serviceId);
        long activeBefore = existing.stream().filter(c -> c.activeAt(now)).count();

        if (Boolean.TRUE.equals(request.revokeExisting())) {
            credentials.revokeActive(serviceId, now, actorId);
        }

        String rawSecret = apiKeys.generateRawSecret();
        String prefix = apiKeys.prefix(rawSecret);
        String secretReference = secretStore.store(rawSecret);

        ServiceCredentialEntity credential = ServiceCredentialEntity.issueApiKey(
                serviceId, request.label(), prefix, secretReference, expiresAt, actorId, now);
        ServiceCredentialEntity saved = credentials.save(credential);

        ServiceEntity finalService = service;
        if (activeBefore == 0 && service.statusEnum() == ServiceStatus.INACTIVE) {
            service.activate();
            finalService = services.save(service);
        }

        audit.credentialGenerated(actorId, serviceId, request.label(), prefix);

        return new CredentialCreatedResponse(
                saved.getId(),
                saved.getServiceId(),
                saved.getCredentialType(),
                rawSecret,
                saved.getApiKeyPrefix(),
                saved.getIssuedAt(),
                saved.getExpiresAt(),
                saved.getStatus(),
                finalService.getStatus(),
                SHOW_ONCE_WARNING);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceCredentialResponse> list(UUID environmentId, UUID serviceId) {
        services
                .findByIdAndEnvironmentId(serviceId, environmentId)
                .orElseThrow(
                        () -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));

        LocalDate since = LocalDate.now(ZoneOffset.UTC).minusDays(1);

        return credentials.findByServiceIdOrderByIssuedAtDesc(serviceId).stream()
                .map(
                        c -> ServiceMapper.toCredentialResponse(
                                c, usageStats.sumUseCountSince(c.getId(), since)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AuthenticatedServiceResponse> authenticate(String rawApiKey) {
        if (rawApiKey == null || rawApiKey.isBlank())
            return Optional.empty();
        String normalizedApiKey = rawApiKey.trim();
        String prefix = apiKeys.prefix(normalizedApiKey);

        return credentials
                .findByApiKeyPrefix(prefix)
                .filter(c -> API_KEY_TYPE.equalsIgnoreCase(c.getCredentialType()))
                .filter(c -> c.activeAt(clock.now()))
                .filter(c -> secretStore.verify(normalizedApiKey, c.getSecretReference()))
                .map(this::trackUsageAndReturn)
                .flatMap(c -> services.findById(c.getServiceId()))
                .filter(s -> s.getDeletedAt() == null)
                .filter(s -> s.statusEnum() == ServiceStatus.ACTIVE)
                .map(
                        s -> new AuthenticatedServiceResponse(
                                s.getId(),
                                s.getName(),
                                s.getEnvironmentId(),
                                resolveOrganizationId(s.getEnvironmentId()),
                                s.getOwnerTeamId(),
                                s.getMaxConcurrentTasks(),
                                s.getMaxTasksPerSecond()));
    }

    private UUID resolveOrganizationId(UUID environmentId) {
        if (environmentId == null)
            return null;
        return environments.findById(environmentId).map(e -> e.getOrganizationId()).orElse(null);
    }

    private ServiceCredentialEntity trackUsageAndReturn(ServiceCredentialEntity c) {
        try {
            usageTracker.recordUsage(c.getId(), clock.now(), null);
        } catch (RuntimeException ex) {
            log.warn("credential_usage_record_failed credId={} error={}", c.getId(), ex.getMessage());
        }
        return c;
    }
}