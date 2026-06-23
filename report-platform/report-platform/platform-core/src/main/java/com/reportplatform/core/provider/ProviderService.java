package com.reportplatform.core.provider;

import com.reportplatform.core.auditlog.AuditLogEntity;
import com.reportplatform.core.auditlog.AuditLogService;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.incomingdata.IncomingDataEntity;
import com.reportplatform.core.incomingdata.IncomingDataService;
import com.reportplatform.core.incomingdata.IncomingDataRepository;
import com.reportplatform.core.infrastructure.redis.QuotaService;
import com.reportplatform.core.infrastructure.security.util.ApiKeyGenerator;
import com.reportplatform.core.infrastructure.security.util.HashService;
import com.reportplatform.core.reportdefinition.repository.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.repository.ReportDefinitionVersionRepository;
import com.reportplatform.core.reportdefinition.entity.ReportDefinitionEntity;
import com.reportplatform.core.reportdefinition.entity.ReportDefinitionVersionEntity;
import com.reportplatform.core.reportdefinition.service.ValidationService;
import com.reportplatform.core.job.repository.ReportJobRepository;
import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.job.service.DataResolutionService;
import com.reportplatform.core.job.dispatcher.AsyncJobDispatcher;
import com.reportplatform.core.provider.dto.ApiKeyIssuedResponse;
import com.reportplatform.core.provider.dto.ProviderRegistrationResponse;
import com.reportplatform.core.provider.dto.PushDataRequest;
import com.reportplatform.core.provider.dto.PushDataResponse;
import com.reportplatform.core.provider.dto.RegisterProviderRequest;
import com.reportplatform.core.tenant.TenantEntity;
import com.reportplatform.core.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProviderService {

        private final ProviderRepository providerRepository;
        private final TenantRepository tenantRepository;
        private final IncomingDataRepository incomingDataRepository;
        private final IncomingDataService incomingDataService;
        private final ReportDefinitionRepository reportDefinitionRepository;
        private final ReportDefinitionVersionRepository reportDefinitionVersionRepository;
        private final ReportJobRepository reportJobRepository;
        private final DataResolutionService dataResolutionService;
        private final AsyncJobDispatcher asyncJobDispatcher;
        private final AuditLogService auditLogService;
        private final HashService hashService;
        private final ApiKeyGenerator apiKeyGenerator;

        @Transactional
        public ProviderRegistrationResponse registerProvider(RegisterProviderRequest request) {
                TenantEntity tenant = tenantRepository.findById(request.getTenantId())
                                .orElseThrow(() -> new BusinessException(
                                                "PROV_001",
                                                "Tenant not found: " + request.getTenantId(),
                                                HttpStatus.NOT_FOUND));

                String rawKey = apiKeyGenerator.generate();
                String prefix = rawKey.substring(0, 12);
                String hash = hashService.hash(rawKey);

                ProviderRegistrationEntity provider = ProviderRegistrationEntity.builder()
                                .tenant(tenant)
                                .callbackUrl(request.getCallbackUrl().trim())
                                .apiKeyHash(hash)
                                .apiKeyPrefix(prefix)
                                .maxAttempts(request.getMaxAttempts())
                                .initialBackoffMs(request.getInitialBackoffMs())
                                .backoffMultiplier(request.getBackoffMultiplier())
                                .timeoutMs(request.getTimeoutMs())
                                .pullRateLimitPerMin(request.getPullRateLimitPerMin())
                                .maxPayloadBytes(request.getMaxPayloadBytes())
                                .status(ProviderRegistrationEntity.ProviderStatus.ACTIVE)
                                .build();

                provider = providerRepository.save(provider);

                auditLogService.recordSuccess(
                                tenant.getId(),
                                AuditLogEntity.ActorType.ADMIN,
                                null,
                                "PROVIDER_REGISTERED",
                                "provider",
                                provider.getId());

                return ProviderRegistrationResponse.builder()
                                .id(provider.getId())
                                .tenantId(tenant.getId())
                                .callbackUrl(provider.getCallbackUrl())
                                .apiKey(rawKey)
                                .apiKeyPrefix(prefix)
                                .status(provider.getStatus())
                                .createdAt(provider.getCreatedAt())
                                .build();
        }

        @Transactional
        public ApiKeyIssuedResponse regenerateKey(UUID providerId) {
                ProviderRegistrationEntity provider = providerRepository.findById(providerId)
                                .orElseThrow(() -> new BusinessException(
                                                "PROV_003",
                                                "Provider not found: " + providerId,
                                                HttpStatus.NOT_FOUND));

                if (provider.getStatus() == ProviderRegistrationEntity.ProviderStatus.REVOKED) {
                        throw new BusinessException(
                                        "PROV_010",
                                        "Cannot regenerate API key for a revoked provider",
                                        HttpStatus.CONFLICT);
                }

                String rawKey = apiKeyGenerator.generate();
                String prefix = rawKey.substring(0, 12);
                String hash = hashService.hash(rawKey);

                provider.setApiKeyHash(hash);
                provider.setApiKeyPrefix(prefix);
                providerRepository.save(provider);

                auditLogService.recordSuccess(
                                provider.getTenant().getId(),
                                AuditLogEntity.ActorType.ADMIN,
                                null,
                                "PROVIDER_KEY_REGENERATED",
                                "provider",
                                providerId);

                return ApiKeyIssuedResponse.builder()
                                .apiKey(rawKey)
                                .apiKeyPrefix(prefix)
                                .build();
        }

        @Transactional
        public PushDataResponse pushData(PushDataRequest request) {
                // Pending implementation - handled in core integration data flow phase
                throw new UnsupportedOperationException("pushData is pending");
        }

        @Transactional(readOnly = true)
        public java.util.List<ProviderRegistrationResponse> getAllProviders() {
                return providerRepository.findAll().stream()
                                .map(this::toResponse)
                                .collect(Collectors.toList());
        }

        private ProviderRegistrationResponse toResponse(ProviderRegistrationEntity provider) {
                return ProviderRegistrationResponse.builder()
                                .id(provider.getId())
                                .tenantId(provider.getTenant().getId())
                                .tenantCode(provider.getTenant().getTenantCode()) // Lấy mã code từ quan hệ Tenant
                                .callbackUrl(provider.getCallbackUrl())
                                .apiKeyPrefix(provider.getApiKeyPrefix())
                                .status(provider.getStatus())
                                .createdAt(provider.getCreatedAt())
                                .build();
        }
}