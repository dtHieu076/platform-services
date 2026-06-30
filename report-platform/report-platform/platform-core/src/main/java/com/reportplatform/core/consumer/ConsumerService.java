package com.reportplatform.core.consumer;

import com.reportplatform.core.auditlog.AuditLogEntity;
import com.reportplatform.core.auditlog.AuditLogService;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.consumer.dto.ConsumerRegistrationResponse;
import com.reportplatform.core.consumer.dto.RegisterConsumerRequest;
import com.reportplatform.core.infrastructure.security.util.ApiKeyGenerator;
import com.reportplatform.core.infrastructure.security.util.HashService;
import com.reportplatform.core.provider.dto.ApiKeyIssuedResponse;
import com.reportplatform.core.tenant.TenantEntity;
import com.reportplatform.core.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ConsumerService {

        private final ConsumerRepository consumerRepository;
        private final TenantRepository tenantRepository;
        private final AuditLogService auditLogService;
        private final HashService hashService;
        private final ApiKeyGenerator apiKeyGenerator;

        @Transactional
        public ConsumerRegistrationResponse registerConsumer(RegisterConsumerRequest request) {
                // Step 1: Verify tenant existence
                TenantEntity tenant = tenantRepository.findById(request.getTenantId())
                                .orElseThrow(() -> new BusinessException(
                                                "CONS_001",
                                                "Tenant not found: " + request.getTenantId(),
                                                HttpStatus.NOT_FOUND));

                // Step 2: Generate random secure key
                String rawKey = apiKeyGenerator.generate();

                // Step 3: Extract prefix and generate hash
                String prefix = rawKey.substring(0, 12);
                String hash = hashService.hash(rawKey);

                // Step 4: Persist Consumer configuration
                ConsumerRegistrationEntity consumer = ConsumerRegistrationEntity.builder()
                                .tenant(tenant)
                                .apiKeyHash(hash)
                                .apiKeyPrefix(prefix)
                                .requestRateLimitPerMin(request.getRequestRateLimitPerMin())
                                .maxConcurrentJobs(request.getMaxConcurrentJobs())
                                .maxJobsPerDay(request.getMaxJobsPerDay())
                                .status(ConsumerRegistrationEntity.ConsumerStatus.ACTIVE)
                                .build();
                consumer = consumerRepository.save(consumer);

                // Step 5: Write Audit Log
                auditLogService.recordSuccess(
                                tenant.getId(),
                                AuditLogEntity.ActorType.ADMIN,
                                null,
                                "CONSUMER_REGISTERED",
                                "consumer",
                                consumer.getId());

                return ConsumerRegistrationResponse.builder()
                                .id(consumer.getId())
                                .tenantId(tenant.getId())
                                .apiKey(rawKey)
                                .apiKeyPrefix(prefix)
                                .status(consumer.getStatus())
                                .createdAt(consumer.getCreatedAt())
                                .build();
        }

        @Transactional
        public ApiKeyIssuedResponse regenerateKey(UUID consumerId) {
                // Step 1: Retriever consumer profile
                ConsumerRegistrationEntity consumer = consumerRepository.findById(consumerId)
                                .orElseThrow(() -> new BusinessException(
                                                "CONS_002",
                                                "Consumer not found: " + consumerId,
                                                HttpStatus.NOT_FOUND));

                // Step 2: Check status eligibility
                if (consumer.getStatus() == ConsumerRegistrationEntity.ConsumerStatus.REVOKED) {
                        throw new BusinessException(
                                        "CONS_005",
                                        "Cannot regenerate API key for a revoked consumer",
                                        HttpStatus.CONFLICT);
                }

                // Step 3: Generate new credentials
                String rawKey = apiKeyGenerator.generate();
                String prefix = rawKey.substring(0, 12);
                String hash = hashService.hash(rawKey);

                // Step 4: Update database registry
                consumer.setApiKeyHash(hash);
                consumer.setApiKeyPrefix(prefix);
                consumerRepository.save(consumer);

                // Step 5: Write Audit Log
                auditLogService.recordSuccess(
                                consumer.getTenant().getId(),
                                AuditLogEntity.ActorType.ADMIN,
                                null,
                                "CONSUMER_KEY_REGENERATED",
                                "consumer",
                                consumerId);

                return ApiKeyIssuedResponse.builder()
                                .apiKey(rawKey)
                                .apiKeyPrefix(prefix)
                                .build();
        }

        @Transactional(readOnly = true)
        public java.util.List<ConsumerRegistrationResponse> getAllConsumers() {
                return consumerRepository.findAll().stream()
                                .map(this::toResponse)
                                .collect(java.util.stream.Collectors.toList());
        }

        private ConsumerRegistrationResponse toResponse(ConsumerRegistrationEntity consumer) {
                return ConsumerRegistrationResponse.builder()
                                .id(consumer.getId())
                                .tenantId(consumer.getTenant().getId())
                                .tenantCode(consumer.getTenant().getTenantCode())
                                .apiKeyPrefix(consumer.getApiKeyPrefix())
                                .requestRateLimitPerMin(consumer.getRequestRateLimitPerMin())
                                .maxConcurrentJobs(consumer.getMaxConcurrentJobs())
                                .maxJobsPerDay(consumer.getMaxJobsPerDay())
                                .status(consumer.getStatus())
                                .createdAt(consumer.getCreatedAt())
                                .build();
        }
}
