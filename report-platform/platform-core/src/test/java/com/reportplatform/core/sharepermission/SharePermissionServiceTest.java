package com.reportplatform.core.sharepermission;

import com.reportplatform.core.auditlog.AuditLogService;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.sharepermission.dto.GrantSharePermissionRequest;
import com.reportplatform.core.sharepermission.dto.SharePermissionResponse;
import com.reportplatform.core.tenant.TenantEntity;
import com.reportplatform.core.tenant.TenantRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SharePermissionServiceTest {

    @Mock
    private SharePermissionRepository sharePermissionRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private SharePermissionService sharePermissionService;

    @Test
    void testGrantSharePermission_ThrowsException_WhenSelfShare() {
        UUID tenantId = UUID.randomUUID();
        GrantSharePermissionRequest request = GrantSharePermissionRequest.builder()
                .ownerTenantId(tenantId)
                .targetTenantId(tenantId)
                .reportCode("MONTHLY_SALES")
                .build();

        BusinessException exception = assertThrows(BusinessException.class, () -> {
            sharePermissionService.grantSharePermission(request);
        });
        assertEquals("SHARE_004", exception.getErrorCode());
        assertEquals(HttpStatus.BAD_REQUEST, exception.getHttpStatus());
    }

    @Test
    void testGrantSharePermission_ThrowsException_WhenOwnerNotFound() {
        UUID ownerId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        GrantSharePermissionRequest request = GrantSharePermissionRequest.builder()
                .ownerTenantId(ownerId)
                .targetTenantId(targetId)
                .reportCode("MONTHLY_SALES")
                .build();

        when(tenantRepository.findById(ownerId)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class, () -> {
            sharePermissionService.grantSharePermission(request);
        });
        assertEquals("SHARE_001", exception.getErrorCode());
        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

    @Test
    void testGrantSharePermission_Success() {
        UUID ownerId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        GrantSharePermissionRequest request = GrantSharePermissionRequest.builder()
                .ownerTenantId(ownerId)
                .targetTenantId(targetId)
                .reportCode("MONTHLY_SALES")
                .build();

        TenantEntity owner = new TenantEntity();
        owner.setId(ownerId);
        TenantEntity target = new TenantEntity();
        target.setId(targetId);

        ReportSharePermissionEntity savedPermission = ReportSharePermissionEntity.builder()
                .ownerTenant(owner)
                .targetTenant(target)
                .reportCode("MONTHLY_SALES")
                .build();
        savedPermission.setId(UUID.randomUUID());

        // Safe Mocking of SecurityContext to prevent NullPointerException
        SecurityContext securityContext = mock(SecurityContext.class);
        Authentication authentication = mock(Authentication.class);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn("anonymousUser");
        SecurityContextHolder.setContext(securityContext);

        try {
            when(tenantRepository.findById(ownerId)).thenReturn(Optional.of(owner));
            when(tenantRepository.findById(targetId)).thenReturn(Optional.of(target));
            when(sharePermissionRepository.existsByOwnerTenantIdAndTargetTenantIdAndReportCode(ownerId, targetId, "MONTHLY_SALES"))
                    .thenReturn(false);
            when(sharePermissionRepository.save(any(ReportSharePermissionEntity.class))).thenReturn(savedPermission);

            SharePermissionResponse response = sharePermissionService.grantSharePermission(request);

            assertNotNull(response);
            assertEquals(ownerId, response.getOwnerTenantId());
            assertEquals(targetId, response.getTargetTenantId());
            verify(auditLogService, times(1)).recordSuccess(any(), any(), any(), any(), any(), any());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}