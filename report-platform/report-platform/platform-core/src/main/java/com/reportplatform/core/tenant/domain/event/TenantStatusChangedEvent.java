package com.reportplatform.core.tenant.domain.event;

import com.reportplatform.core.shared.domain.AuditableEvent;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.domain.model.TenantStatus;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Phát khi TenantStatus thay đổi.
 * §6 R13: payload chỉ chứa VO nguyên thủy — KHÔNG chứa Tenant aggregate.
 * Feature khác (VD job) listen event này để cancel job của tenant bị SUSPEND.
 *
 * <p>
 * implements AuditableEvent → listener chung ở auditlog tự ghi 1 dòng audit
 * (US-05: S1 suspend / S2 reactivate / S3 archive). Chỉ phát khi transition
 * hợp lệ đã xảy ra → luôn là SUCCESS.
 */
public record TenantStatusChangedEvent(
        UUID eventId,
        Instant occurredAt,
        TenantId tenantId,
        TenantStatus oldStatus,
        TenantStatus newStatus,
        String reason
) implements AuditableEvent {

    public TenantStatusChangedEvent {
        Objects.requireNonNull(eventId, "eventId must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        Objects.requireNonNull(tenantId, "tenantId must not be null");
        Objects.requireNonNull(oldStatus, "oldStatus must not be null");
        Objects.requireNonNull(newStatus, "newStatus must not be null");
    }

    public static TenantStatusChangedEvent of(TenantId id, TenantStatus from, TenantStatus to, String reason) {
        return new TenantStatusChangedEvent(UUID.randomUUID(), Instant.now(), id, from, to, reason);
    }

    // ---- AuditableEvent ----------------------------------------------------

    @Override
    public String auditAction() {
        return switch (newStatus) {
            case ACTIVE -> "TENANT_REACTIVATED";
            case SUSPENDED -> "TENANT_SUSPENDED";
            case ARCHIVED -> "TENANT_ARCHIVED";
        };
    }

    @Override
    public String targetType() {
        return "TENANT";
    }

    @Override
    public UUID targetId() {
        return tenantId.value();
    }

    @Override
    public String metadataJson() {
        String r = (reason == null) ? "null" : "\"" + jsonEscape(reason) + "\"";
        return "{\"oldStatus\":\"" + oldStatus.name()
                + "\",\"newStatus\":\"" + newStatus.name()
                + "\",\"reason\":" + r + "}";
    }

    private static String jsonEscape(String s) {
        StringBuilder b = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                default -> b.append(c);
            }
        }
        return b.toString();
    }
}