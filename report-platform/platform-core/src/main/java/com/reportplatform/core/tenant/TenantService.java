package com.reportplatform.core.tenant;

import com.reportplatform.core.tenant.dto.CreateTenantRequest;
import com.reportplatform.core.tenant.dto.TenantResponse;
import com.reportplatform.core.tenant.dto.UpdateTenantStatusRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantRepository tenantRepository;
    // private final ReportDefinitionRepository reportDefinitionRepository;
    // private final ReportJobRepository reportJobRepository;
    // private final AuditLogService auditLogService;

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     * - tenantCode must be unique
     *
     * STEP 1: Check if tenant code already exists -> throw 409 TENANT_CODE_EXISTS
     * STEP 2: Create new tenant entity with ACTIVE status
     * STEP 3: Save tenant to database
     * STEP 4: Record audit log action "TENANT_CREATED"
     *
     * POST-CONDITIONS:
     * - Tenant is created with ACTIVE status
     * - Audit log entry is recorded
     *
     * EXCEPTIONS:
     * - TENANT_001: Tenant code already exists (409 CONFLICT)
     */
    @Transactional
    public TenantResponse createTenant(CreateTenantRequest request) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Admin user has SUPER_ADMIN role
     * - Tenant exists with given ID
     *
     * STEP 1: Find tenant by ID -> throw 404 TENANT_NOT_FOUND if not exists
     * STEP 2: If status is DEACTIVATED, check for active resources (jobs, definitions)
     * STEP 3: Update tenant status
     * STEP 4: Record audit log "TENANT_STATUS_CHANGED" with reason
     *
     * POST-CONDITIONS:
     * - Tenant status is updated
     * - Audit log entry is recorded
     *
     * EXCEPTIONS:
     * - TENANT_002: Tenant not found (404 NOT_FOUND)
     * - TENANT_003: Tenant has active resources, cannot deactivate (409 CONFLICT)
     */
    @Transactional
    public TenantResponse updateTenantStatus(UUID tenantId, UpdateTenantStatusRequest request) {
        throw new UnsupportedOperationException("pending");
    }
}
