package com.reportplatform.core.admin.domain.event;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.AdminRole;
import com.reportplatform.core.admin.domain.model.Username;
import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Phát khi tạo Admin mới (US-02 S1). Actor = super-admin đang đăng nhập (ambient). */
public record AdminCreatedEvent(
        UUID eventId,
        Instant occurredAt,
        AdminId adminId,
        Username username,
        AdminRole role,
        TenantId tenantId
) implements AuditableEvent {
    public AdminCreatedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(adminId, "adminId");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(role, "role");
    }
    public static AdminCreatedEvent of(AdminId id, Username u, AdminRole r, TenantId tenantId) {
        return new AdminCreatedEvent(UUID.randomUUID(), Instant.now(), id, u, r, tenantId);
    }
    @Override public String auditAction() { return "ADMIN_CREATED"; }
    @Override public String targetType() { return "ADMIN"; }
    @Override public UUID targetId() { return adminId.value(); }
    @Override public String metadataJson() {
        String tenant = tenantId == null ? "null" : "\"" + tenantId.value() + "\"";
        return "{\"username\":\"" + username.value() + "\",\"role\":\""
                + role.name() + "\",\"tenantId\":" + tenant + "}";
    }
}
