package com.reportplatform.core.consumer;

import com.reportplatform.core.consumer.dto.ConsumerRegistrationResponse;
import com.reportplatform.core.consumer.dto.RegisterConsumerRequest;
import com.reportplatform.core.provider.dto.ApiKeyIssuedResponse;
import com.reportplatform.core.tenant.TenantRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ConsumerService {

    private final ConsumerRepository consumerRepository;
    private final TenantRepository tenantRepository;
    // private final AuditLogService auditLogService;
    // private final HashService hashService;
    // private final ApiKeyGenerator apiKeyGenerator;

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     * - Tenant exists with given tenantId
     *
     * STEP 1: Find tenant by ID -> throw 404 TENANT_NOT_FOUND
     * STEP 2: Generate raw API key and hash it
     * STEP 3: Save consumer registration with ACTIVE status
     * STEP 4: Record audit log "CONSUMER_REGISTERED"
     *
     * POST-CONDITIONS:
     * - Consumer is registered with ACTIVE status
     * - Raw API key is returned (shown once only)
     *
     * EXCEPTIONS:
     * - CONS_001: Tenant not found (404 NOT_FOUND)
     */
    @Transactional
    public ConsumerRegistrationResponse registerConsumer(RegisterConsumerRequest request) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Admin user has SUPER_ADMIN role
     * - Consumer exists with given ID
     *
     * STEP 1: Find consumer by ID -> throw 404 NOT_FOUND
     * STEP 2: Generate new raw API key
     * STEP 3: Update hash and prefix
     * STEP 4: Record audit log "CONSUMER_KEY_REGENERATED"
     *
     * POST-CONDITIONS:
     * - Old API key is invalidated immediately
     * - New raw API key is returned
     *
     * EXCEPTIONS:
     * - CONS_002: Consumer not found (404 NOT_FOUND)
     */
    @Transactional
    public ApiKeyIssuedResponse regenerateKey(UUID consumerId) {
        throw new UnsupportedOperationException("pending");
    }
}
