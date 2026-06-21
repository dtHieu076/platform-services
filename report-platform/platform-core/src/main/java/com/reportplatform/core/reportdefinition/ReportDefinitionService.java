package com.reportplatform.core.reportdefinition;

import com.reportplatform.core.provider.ProviderRepository;
import com.reportplatform.core.reportdefinition.dto.CreateReportDefinitionRequest;
import com.reportplatform.core.reportdefinition.dto.PublishVersionResponse;
import com.reportplatform.core.reportdefinition.dto.ReportDefinitionResponse;
import com.reportplatform.core.template.TemplateRepository;
import com.reportplatform.core.tenant.TenantRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReportDefinitionService {

    private final ReportDefinitionRepository reportDefinitionRepository;
    private final ReportDefinitionVersionRepository versionRepository;
    private final TemplateRepository templateRepository;
    private final ProviderRepository providerRepository;
    private final TenantRepository tenantRepository;
    private final VersioningRuleService versioningRuleService;
    // private final AuditLogService auditLogService;

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     * - Tenant exists
     * - reportCode is unique within tenant
     * - Template exists
     * - Provider exists (if provided)
     *
     * STEP 1: Check tenant exists -> throw 404 TENANT_NOT_FOUND
     * STEP 2: Check reportCode uniqueness -> throw 409 REPORT_CODE_EXISTS
     * STEP 3: Find template -> throw 404 TEMPLATE_NOT_FOUND
     * STEP 4: Create ReportDefinition with ACTIVE status
     * STEP 5: Create first version with "1.0" and DRAFT status
     * STEP 6: Record audit log "REPORT_DEFINITION_CREATED"
     *
     * POST-CONDITIONS:
     * - ReportDefinition created with ACTIVE status
     * - First version created with DRAFT status
     * - Audit log entry is recorded
     *
     * EXCEPTIONS:
     * - DEF_001: Tenant not found (404 NOT_FOUND)
     * - DEF_002: Report code already exists (409 REPORT_CODE_EXISTS)
     * - DEF_003: Template not found (404 NOT_FOUND)
     */
    @Transactional
    public ReportDefinitionResponse createReportDefinition(CreateReportDefinitionRequest request) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Admin user has SUPER_ADMIN role
     * - ReportDefinition exists
     * - Version exists and is in DRAFT status
     * - Version number follows semantic versioning rules
     *
     * STEP 1: Find version -> throw 404 NOT_FOUND
     * STEP 2: Verify version belongs to definition -> throw 404
     * STEP 3: Check version is DRAFT -> throw 409 VERSION_NOT_DRAFT
     * STEP 4: Find previous active version
     * STEP 5: Validate version bump via VersioningRuleService
     * STEP 6: Deprecate previous active version
     * STEP 7: Activate new version
     * STEP 8: Update definition's currentActiveVersionId
     * STEP 9: Record audit log "REPORT_VERSION_PUBLISHED"
     *
     * POST-CONDITIONS:
     * - Previous active version is DEPRECATED
     * - New version is ACTIVE
     * - Definition points to new version
     *
     * EXCEPTIONS:
     * - DEF_004: Version not found (404 NOT_FOUND)
     * - DEF_005: Version is not DRAFT (409 VERSION_NOT_DRAFT)
     * - DEF_006: Version bump mismatch (400 MISMATCHED_VERSION_BUMP)
     */
    @Transactional
    public PublishVersionResponse publishVersion(UUID reportDefId, UUID versionId) {
        throw new UnsupportedOperationException("pending");
    }
}
