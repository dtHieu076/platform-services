package com.reportplatform.core.tenant;

import com.reportplatform.core.auditlog.AuditLogEntity;
import com.reportplatform.core.auditlog.AuditLogService;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.job.repository.ReportJobRepository;
import com.reportplatform.core.reportdefinition.repository.ReportDefinitionRepository;
import com.reportplatform.core.tenant.dto.CreateTenantRequest;
import com.reportplatform.core.tenant.dto.TenantResponse;
import com.reportplatform.core.tenant.dto.UpdateTenantStatusRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantRepository tenantRepository;
    private final ReportDefinitionRepository reportDefinitionRepository;
    private final ReportJobRepository reportJobRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public TenantResponse createTenant(CreateTenantRequest request) {
        String codeNormalized = request.getTenantCode().trim().toLowerCase();
        
        if (tenantRepository.existsByTenantCode(codeNormalized)) {
            throw new BusinessException(
                    "TENANT_001",
                    "Tenant code already exists: " + codeNormalized,
                    HttpStatus.CONFLICT);
        }

        TenantEntity tenant = TenantEntity.builder()
                .tenantCode(codeNormalized)
                .name(request.getName().trim())
                .description(request.getDescription())
                .status(TenantEntity.TenantStatus.ACTIVE)
                .build();

        try {
            tenant = tenantRepository.save(tenant);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(
                    "TENANT_001",
                    "Tenant code conflict under race condition: " + codeNormalized,
                    HttpStatus.CONFLICT);
        }

        auditLogService.recordSuccess(
                tenant.getId(),
                AuditLogEntity.ActorType.ADMIN,
                null,
                "TENANT_CREATED",
                "tenant",
                tenant.getId());

        return toResponse(tenant);
    }

    @Transactional
    public TenantResponse updateTenantStatus(UUID tenantId, UpdateTenantStatusRequest request) {
        TenantEntity tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new BusinessException(
                        "TENANT_002",
                        "Tenant not found: " + tenantId,
                        HttpStatus.NOT_FOUND));

        if (request.getStatus() == TenantEntity.TenantStatus.DEACTIVATED) {
            boolean hasActiveDefs = reportDefinitionRepository.existsActiveByTenant(tenantId);
            boolean hasActiveJobs = reportJobRepository.existsActiveByTenant(tenantId);

            if (hasActiveDefs || hasActiveJobs) {
                throw new BusinessException(
                        "TENANT_003",
                        "Cannot deactivate tenant. Active definitions or pending jobs exist",
                        HttpStatus.CONFLICT);
            }
        }

        tenant.setStatus(request.getStatus());
        tenant = tenantRepository.save(tenant);

        auditLogService.recordSuccess(
                tenant.getId(),
                AuditLogEntity.ActorType.ADMIN,
                null,
                "TENANT_STATUS_CHANGED",
                "tenant",
                tenant.getId());

        return toResponse(tenant);
    }

    @Transactional(readOnly = true)
    public List<TenantResponse> getAllTenants() {
        return tenantRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private TenantResponse toResponse(TenantEntity tenant) {
        return TenantResponse.builder()
                .id(tenant.getId())
                .tenantCode(tenant.getTenantCode())
                .name(tenant.getName())
                .description(tenant.getDescription())
                .status(tenant.getStatus())
                .createdAt(tenant.getCreatedAt())
                .updatedAt(tenant.getUpdatedAt())
                .build();
    }
}
