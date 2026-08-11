package com.reportplatform.core.admin.interfaces.rest.dto.response;

import com.reportplatform.core.admin.domain.model.AdminRole;
import com.reportplatform.core.admin.domain.model.AdminStatus;
import java.time.Instant;
import java.util.UUID;

public record AdminResponse(
        UUID id, String username, String displayName,
        AdminRole role, UUID tenantId, AdminStatus status,
        Instant createdAt, Instant updatedAt
) {}
