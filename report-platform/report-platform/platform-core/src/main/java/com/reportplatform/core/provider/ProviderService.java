package com.reportplatform.core.provider;

import com.reportplatform.core.auditlog.AuditLogEntity;
import com.reportplatform.core.auditlog.AuditLogService;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.incomingdata.IncomingDataEntity;
import com.reportplatform.core.incomingdata.IncomingDataService;
import com.reportplatform.core.incomingdata.IncomingDataRepository;
import com.reportplatform.core.infrastructure.redis.QuotaService;
import com.reportplatform.core.infrastructure.security.model.AuthenticatedTenant;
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

import java.util.Optional;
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
        private final ValidationService validationService;
        private final QuotaService quotaService;

        @Transactional
        public ProviderRegistrationResponse registerProvider(RegisterProviderRequest request) {
                // Step 1: Verify tenant existence
                TenantEntity tenant = tenantRepository.findById(request.getTenantId())
                                .orElseThrow(() -> new BusinessException(
                                                "PROV_001",
                                                "Tenant not found: " + request.getTenantId(),
                                                HttpStatus.NOT_FOUND));

                // Step 2: Generate random secure key
                String rawKey = apiKeyGenerator.generate();

                // Step 3: Extract prefix and generate hash
                String prefix = rawKey.substring(0, 12);
                String hash = hashService.hash(rawKey);

                // Step 4: Save ProviderRegistrationEntity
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

                // Step 5: Write Audit Log
                auditLogService.recordSuccess(
                                tenant.getId(),
                                AuditLogEntity.ActorType.ADMIN,
                                null,
                                "PROVIDER_REGISTERED",
                                "provider",
                                provider.getId());

                // Step 6: Return credentials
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
                // Step 1: Retrieve Provider profile
                ProviderRegistrationEntity provider = providerRepository.findById(providerId)
                                .orElseThrow(() -> new BusinessException(
                                                "PROV_003",
                                                "Provider not found: " + providerId,
                                                HttpStatus.NOT_FOUND));

                // Step 2: Check status eligibility
                if (provider.getStatus() == ProviderRegistrationEntity.ProviderStatus.REVOKED) {
                        throw new BusinessException(
                                        "PROV_010",
                                        "Cannot regenerate API key for a revoked provider",
                                        HttpStatus.CONFLICT);
                }

                // Step 3: Generate new credentials
                String rawKey = apiKeyGenerator.generate();
                String prefix = rawKey.substring(0, 12);
                String hash = hashService.hash(rawKey);

                // Step 4: Update database registry
                provider.setApiKeyHash(hash);
                provider.setApiKeyPrefix(prefix);
                providerRepository.save(provider);

                // Step 5: Write Audit Log
                auditLogService.recordSuccess(
                                provider.getTenant().getId(),
                                AuditLogEntity.ActorType.ADMIN,
                                null,
                                "PROVIDER_KEY_REGENERATED",
                                "provider",
                                providerId);

                // Step 6: Return credentials
                return ApiKeyIssuedResponse.builder()
                                .apiKey(rawKey)
                                .apiKeyPrefix(prefix)
                                .build();
        }

        @Transactional
        public PushDataResponse pushData(PushDataRequest request) {
                // Step 1: Resolve provider tenant identity from security context
                org.springframework.security.core.Authentication authentication = SecurityContextHolder.getContext()
                                .getAuthentication();
                if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedTenant)) {
                        throw new BusinessException("PROV_011", "Access Denied: Unauthenticated provider context",
                                        HttpStatus.UNAUTHORIZED);
                }

                AuthenticatedTenant principal = (AuthenticatedTenant) authentication.getPrincipal();
                TenantEntity tenant = principal.getTenant();

                // Step 2: Retrieve active provider registration
                ProviderRegistrationEntity provider = providerRepository.findActiveByTenantId(tenant.getId())
                                .orElseThrow(() -> new BusinessException("PROV_012",
                                                "Active provider registration not found for tenant",
                                                HttpStatus.NOT_FOUND));

                // Step 3: Enforce request quota and rate limits
                quotaService.checkAndIncrement(tenant.getId());

                // Step 4: Resolve report definition metadata
                ReportDefinitionEntity reportDef = reportDefinitionRepository
                                .findByTenantAndCode(tenant.getId(), request.getReportCode())
                                .orElseThrow(() -> new BusinessException("DEF_004",
                                                "Report definition metadata not found: " + request.getReportCode(),
                                                HttpStatus.NOT_FOUND));

                // Step 5: Enforce payload bytes limitations
                byte[] payloadBytes = request.getData().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
                if (payloadBytes.length > provider.getMaxPayloadBytes()) {
                        throw new BusinessException("PROV_013",
                                        "Payload size exceeds maximum limit configured for provider",
                                        HttpStatus.PAYLOAD_TOO_LARGE);
                }

                // Step 6: Fetch active version and validate schema alignment
                ReportDefinitionVersionEntity activeVersion = reportDefinitionVersionRepository
                                .findActiveByDefinitionId(reportDef.getId())
                                .orElseThrow(() -> new BusinessException("DEF_004",
                                                "Active version config not found for report: "
                                                                + request.getReportCode(),
                                                HttpStatus.NOT_FOUND));

                validationService.validate(request.getData().toString(), activeVersion.getSchemaJson());

                // Step 7: Prevent correlation ID collision
                if (incomingDataRepository.findByCorrelationId(request.getCorrelationId()).isPresent()) {
                        throw new BusinessException("PROV_014",
                                        "Correlation ID conflict: " + request.getCorrelationId(), HttpStatus.CONFLICT);
                }

                // Step 8: Cache incoming data payload
                IncomingDataEntity incomingData = IncomingDataEntity.builder()
                                .correlationId(request.getCorrelationId().trim())
                                .tenant(tenant)
                                .reportCode(request.getReportCode().trim())
                                .payload(request.getData().toString())
                                .claimedByJob(null)
                                .build();

                incomingData = incomingDataService.save(incomingData);

                // Step 9: Awake suspended job awaiting data resolution (if any)
                Optional<ReportJobEntity> pendingJobOpt = reportJobRepository
                                .findWaitingByCorrelationId(request.getCorrelationId().trim());
                if (pendingJobOpt.isPresent()) {
                        ReportJobEntity pendingJob = pendingJobOpt.get();
                        dataResolutionService.markResolved(pendingJob, incomingData);
                        asyncJobDispatcher.resume(pendingJob);
                }

                // Step 10: Record audit log and return response
                auditLogService.recordSuccess(
                                tenant.getId(),
                                AuditLogEntity.ActorType.PROVIDER,
                                principal.getApiKeyPrefix(),
                                "PROVIDER_DATA_PUSHED",
                                "incoming_data",
                                incomingData.getId());

                return PushDataResponse.builder()
                                .correlationId(incomingData.getCorrelationId())
                                .status("RECEIVED")
                                .expiresAt(incomingData.getExpiresAt())
                                .build();
        }

        @Transactional(readOnly = true)
        public java.util.List<ProviderRegistrationResponse> getAllProviders() {
                // Step 1: Fetch all providers & Step 2: Map to Response DTO
                return providerRepository.findAll().stream()
                                .map(this::toResponse)
                                // Step 3: Return result
                                .collect(Collectors.toList());
        }

        private ProviderRegistrationResponse toResponse(ProviderRegistrationEntity provider) {
                return ProviderRegistrationResponse.builder()
                                .id(provider.getId())
                                .tenantId(provider.getTenant().getId())
                                .tenantCode(provider.getTenant().getTenantCode())
                                .callbackUrl(provider.getCallbackUrl())
                                .apiKeyPrefix(provider.getApiKeyPrefix())
                                .status(provider.getStatus())
                                .createdAt(provider.getCreatedAt())
                                .build();
        }
}