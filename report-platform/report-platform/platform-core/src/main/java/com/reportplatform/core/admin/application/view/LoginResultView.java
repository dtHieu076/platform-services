package com.reportplatform.core.admin.application.view;

import com.reportplatform.core.admin.domain.model.AdminRole;
import java.time.Instant;
import java.util.UUID;

public record LoginResultView(
        UUID adminId,
        String username,
        AdminRole role,
        UUID tenantId,
        String accessToken,
        Instant expiresAt
) {}
