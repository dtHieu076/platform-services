package com.reportplatform.core.tenant.application.command;

import com.reportplatform.core.tenant.domain.model.TenantStatus;

import java.util.UUID;

public record UpdateTenantStatusCommand(
        UUID tenantId,
        TenantStatus newStatus,
        String reason
) {}
