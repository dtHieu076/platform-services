package com.reportplatform.core.sharepermission.application.view;

import com.reportplatform.core.sharepermission.domain.model.PermissionStatus;
import com.reportplatform.core.sharepermission.domain.model.PermissionType;

import java.time.Instant;
import java.util.UUID;

public record SharePermissionView(
        UUID id,
        UUID ownerTenantId,
        UUID granteeTenantId,
        UUID definitionId,
        PermissionType permissionType,
        PermissionStatus status,     // effective: read-side có thể trả EXPIRED (lazy)
        Instant grantedAt,
        Instant revokedAt,
        Instant expiresAt            // nullable
) {}
