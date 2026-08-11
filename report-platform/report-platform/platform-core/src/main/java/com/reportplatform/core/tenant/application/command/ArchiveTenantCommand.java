package com.reportplatform.core.tenant.application.command;

import java.util.UUID;

/**
 * force = false → CHẶN nếu còn phụ thuộc (S4).
 * force = true  → cascade deactivate registration rồi archive (S5).
 */
public record ArchiveTenantCommand(UUID tenantId, String reason, boolean force) {}