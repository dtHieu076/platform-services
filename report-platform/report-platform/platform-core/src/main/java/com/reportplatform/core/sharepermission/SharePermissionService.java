package com.reportplatform.core.sharepermission;

import com.reportplatform.core.auditlog.AuditLogEntity;
import com.reportplatform.core.auditlog.AuditLogService;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.infrastructure.security.model.AuthenticatedAdmin;
import com.reportplatform.core.sharepermission.dto.GrantSharePermissionRequest;
import com.reportplatform.core.sharepermission.dto.SharePermissionResponse;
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
public class SharePermissionService {

        private final SharePermissionRepository sharePermissionRepository;
        private final TenantRepository tenantRepository;
        private final AuditLogService auditLogService;

        @Transactional
        public SharePermissionResponse grantSharePermission(GrantSharePermissionRequest request) {
                // Step 1: Prevent self-sharing
                if (request.getOwnerTenantId().equals(request.getTargetTenantId())) {
                        throw new BusinessException(
                                        "SHARE_004",
                                        "Cannot share report with self: owner and target tenants must be different",
                                        HttpStatus.BAD_REQUEST);
                }

                // Step 2: Verify owner tenant existence
                TenantEntity ownerTenant = tenantRepository.findById(request.getOwnerTenantId())
                                .orElseThrow(() -> new BusinessException(
                                                "SHARE_001",
                                                "Owner tenant not found: " + request.getOwnerTenantId(),
                                                HttpStatus.NOT_FOUND));

                // Step 3: Verify target tenant existence
                TenantEntity targetTenant = tenantRepository.findById(request.getTargetTenantId())
                                .orElseThrow(() -> new BusinessException(
                                                "SHARE_002",
                                                "Target tenant not found: " + request.getTargetTenantId(),
                                                HttpStatus.NOT_FOUND));

                // Step 4: Check for duplicate configuration
                if (sharePermissionRepository.existsByOwnerTenantIdAndTargetTenantIdAndReportCode(
                                request.getOwnerTenantId(), request.getTargetTenantId(), request.getReportCode())) {
                        throw new BusinessException(
                                        "SHARE_003",
                                        "Share permission already exists for report code: " + request.getReportCode(),
                                        HttpStatus.CONFLICT);
                }

                // Step 5: Resolve operating admin ID
                org.springframework.security.core.Authentication authentication = SecurityContextHolder.getContext()
                                .getAuthentication();
                Object principalObj = (authentication != null) ? authentication.getPrincipal() : null;
                UUID adminId = null;
                if (principalObj instanceof AuthenticatedAdmin) {
                        adminId = ((AuthenticatedAdmin) principalObj).getAdmin().getId();
                }

                // Step 6: Persist share permission
                ReportSharePermissionEntity permission = ReportSharePermissionEntity.builder()
                                .ownerTenant(ownerTenant)
                                .targetTenant(targetTenant)
                                .reportCode(request.getReportCode())
                                .expiresAt(request.getExpiresAt())
                                .createdBy(adminId)
                                .build();

                permission = sharePermissionRepository.save(permission);

                // Step 7: Write Audit Log
                auditLogService.recordSuccess(
                                ownerTenant.getId(),
                                AuditLogEntity.ActorType.ADMIN,
                                adminId != null ? adminId.toString() : null,
                                "SHARE_PERMISSION_GRANTED",
                                "share_permission",
                                permission.getId());

                // Step 8: Return response
                return toResponse(permission);
        }

        public boolean checkCrossTenantAccess(UUID ownerTenantId, UUID targetTenantId, String reportCode) {
                if (ownerTenantId == null || targetTenantId == null || reportCode == null) {
                        return false;
                }
                return sharePermissionRepository.checkCrossTenantAccess(ownerTenantId, targetTenantId, reportCode);
        }

        @Transactional(readOnly = true)
        public java.util.List<SharePermissionResponse> getAllSharePermissions() {
                // Step 1: Retrieve all share permissions & Step 2: Map to Response DTO
                return sharePermissionRepository.findAll().stream()
                                .map(this::toResponse)
                                // Step 3: Return result
                                .collect(Collectors.toList());
        }

        private SharePermissionResponse toResponse(ReportSharePermissionEntity entity) {
                return SharePermissionResponse.builder()
                                .id(entity.getId())
                                .ownerTenantId(entity.getOwnerTenant().getId())
                                .targetTenantId(entity.getTargetTenant().getId())
                                .reportCode(entity.getReportCode())
                                .expiresAt(entity.getExpiresAt())
                                .createdAt(entity.getCreatedAt())
                                .build();
        }
}