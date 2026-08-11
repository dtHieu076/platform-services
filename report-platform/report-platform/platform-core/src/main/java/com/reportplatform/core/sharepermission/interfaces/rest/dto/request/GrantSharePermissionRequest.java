package com.reportplatform.core.sharepermission.interfaces.rest.dto.request;

import com.reportplatform.core.sharepermission.domain.model.PermissionType;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record GrantSharePermissionRequest(
        @NotNull UUID ownerTenantId,
        @NotNull UUID granteeTenantId,
        @NotNull UUID definitionId,
        @NotNull PermissionType permissionType,
        Instant expiresAt        // nullable — null = vô thời hạn (US-14 S2)
) {}
