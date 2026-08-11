// platform-core/src/main/java/com/reportplatform/core/shared/domain/AuditableEvent.java
package com.reportplatform.core.shared.domain;

import java.util.UUID;

public interface AuditableEvent extends DomainEvent {
    // Mã hành động. VD: "TENANT_CREATED"
    String auditAction();

    // Loại đối tượng bị tác động. VD: "TENANT"
    String targetType();

    // ID đối tượng bị tác động
    UUID targetId();

    default String metadataJson() {
        return null;
    }

    /**
     * Actor override lấy từ payload. null = dùng actor môi trường (SecurityContext).
     * Dùng cho sự kiện authentication (login) — lúc đó context chưa có actor.
     */
    default AuditActorHint actorHint() {
        return null;
    }

    /**
     * true  → audit result SUCCESS (mặc định: event phản ánh việc đã xảy ra).
     * false → audit result FAILURE (vd: đăng nhập sai mật khẩu vẫn cần ghi audit).
     */
    default boolean auditSucceeded() {
        return true;
    }
}