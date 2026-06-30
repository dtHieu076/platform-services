package com.reportplatform.core.tenant;

import com.reportplatform.core.auditlog.AuditLogEntity;
import com.reportplatform.core.auditlog.AuditLogService;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.reportdefinition.repository.ReportDefinitionRepository;
import com.reportplatform.core.job.repository.ReportJobRepository;
import com.reportplatform.core.infrastructure.storage.StorageService;
import com.reportplatform.core.tenant.dto.CreateTenantRequest;
import com.reportplatform.core.tenant.dto.TenantResponse;
import com.reportplatform.core.tenant.dto.UpdateTenantStatusRequest;
import com.reportplatform.core.tenant.event.TenantStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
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
    private final StorageService storageService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public TenantResponse createTenant(CreateTenantRequest request) {
        // Step 1: Normalize tenant code
        String codeNormalized = request.getTenantCode().trim().toLowerCase();

        // Step 2: Check for duplicates
        if (tenantRepository.existsByTenantCode(codeNormalized)) {
            throw new BusinessException(
                    "TENANT_001",
                    "Tenant code already exists: " + codeNormalized,
                    HttpStatus.CONFLICT);
        }

        // Step 3: Verify and initialize physical storage
        if (request.getS3Bucket() != null && !request.getS3Bucket().isBlank()) {
            try {
                storageService.ensureBucketExists(request.getS3Bucket().trim());
            } catch (Exception e) {
                throw new BusinessException(
                        "TENANT_004",
                        "Failed to validate or provision S3 bucket: " + request.getS3Bucket() + ". Error: "
                                + e.getMessage(),
                        HttpStatus.BAD_REQUEST);
            }
        }

        // Step 4: Initialize TenantEntity
        TenantEntity tenant = TenantEntity.builder()
                .tenantCode(codeNormalized)
                .name(request.getName().trim())
                .description(request.getDescription())
                .requestRateLimitPerMin(
                        request.getRequestRateLimitPerMin() != null ? request.getRequestRateLimitPerMin() : 120)
                .maxConcurrentJobs(request.getMaxConcurrentJobs() != null ? request.getMaxConcurrentJobs() : 20)
                .maxJobsPerDay(request.getMaxJobsPerDay() != null ? request.getMaxJobsPerDay() : 5000)
                .s3Bucket(
                        request.getS3Bucket() != null && !request.getS3Bucket().isBlank() ? request.getS3Bucket().trim()
                                : null)
                .status(TenantEntity.TenantStatus.ACTIVE)
                .build();

        // Step 5: Persist to database
        try {
            tenant = tenantRepository.save(tenant);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(
                    "TENANT_001",
                    "Tenant code conflict under race condition: " + codeNormalized,
                    HttpStatus.CONFLICT);
        }

        // Step 6: Write Audit Log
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
        // Step 1: Retrieve Tenant
        TenantEntity tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new BusinessException(
                        "TENANT_002",
                        "Tenant not found: " + tenantId,
                        HttpStatus.NOT_FOUND));

        TenantEntity.TenantStatus oldStatus = tenant.getStatus();
        TenantEntity.TenantStatus newStatus = request.getStatus();

        // Step 2: Validate safety constraints
        if (newStatus == TenantEntity.TenantStatus.DEACTIVATED) {
            boolean hasActiveDefs = reportDefinitionRepository.existsActiveByTenant(tenantId);
            boolean hasActiveJobs = reportJobRepository.existsActiveByTenant(tenantId);

            if (hasActiveDefs || hasActiveJobs) {
                throw new BusinessException(
                        "TENANT_003",
                        "Cannot deactivate tenant. Active definitions or pending jobs exist",
                        HttpStatus.CONFLICT);
            }
        }

        // Step 3: Update and save status
        tenant.setStatus(newStatus);
        tenant = tenantRepository.save(tenant);

        // Step 4: Publish state changed event
        eventPublisher.publishEvent(new TenantStatusChangedEvent(
                this,
                tenant.getId(),
                oldStatus,
                newStatus,
                request.getReason()));

        // Step 5: Write Audit Log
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

    @Transactional(readOnly = true)
    public List<String> listAvailableBuckets() {
        return storageService.listBuckets();
    }

    private TenantResponse toResponse(TenantEntity tenant) {
        return TenantResponse.builder()
                .id(tenant.getId())
                .tenantCode(tenant.getTenantCode())
                .name(tenant.getName())
                .description(tenant.getDescription())
                .status(tenant.getStatus())
                .requestRateLimitPerMin(tenant.getRequestRateLimitPerMin())
                .maxConcurrentJobs(tenant.getMaxConcurrentJobs())
                .maxJobsPerDay(tenant.getMaxJobsPerDay())
                .s3Bucket(tenant.getS3Bucket())
                .createdAt(tenant.getCreatedAt())
                .updatedAt(tenant.getUpdatedAt())
                .build();
    }
}