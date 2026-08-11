package com.reportplatform.core.admin.domain.event;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.shared.domain.AuditableEvent;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Phát khi Admin đổi mật khẩu thành công (US-01 S7).
 * KHÔNG override actorHint → dùng actor môi trường (SecurityContext) vì đổi mật khẩu
 * là hành động của Admin ĐÃ đăng nhập.
 */
public record AdminPasswordChangedEvent(
        UUID eventId,
        Instant occurredAt,
        AdminId adminId
) implements AuditableEvent {

    public AdminPasswordChangedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(adminId, "adminId");
    }

    public static AdminPasswordChangedEvent of(AdminId id) {
        return new AdminPasswordChangedEvent(UUID.randomUUID(), Instant.now(), id);
    }

    @Override public String auditAction() { return "ADMIN_PASSWORD_CHANGED"; }
    @Override public String targetType() { return "ADMIN"; }
    @Override public UUID targetId() { return adminId.value(); }
}