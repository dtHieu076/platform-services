package com.reportplatform.core.sharepermission.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.sharepermission.domain.model.PermissionStatus;
import com.reportplatform.core.sharepermission.domain.model.PermissionType;

import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SharePermissionResponse(
        UUID id, UUID ownerTenantId, UUID granteeTenantId, UUID definitionId,
        PermissionType permissionType, PermissionStatus status,
        Instant grantedAt, Instant revokedAt, Instant expiresAt
) {}
