package com.reportplatform.core.admin.application.view;

import com.reportplatform.core.admin.domain.model.AdminRole;
import com.reportplatform.core.admin.domain.model.AdminStatus;
import java.time.Instant;
import java.util.UUID;

public record AdminView(
        UUID id,
        String username,
        String displayName,
        AdminRole role,
        UUID tenantId,
        AdminStatus status,
        Instant createdAt,
        Instant updatedAt
) {}
