package com.reportplatform.core.shared.domain;

import java.util.UUID;

/**
 * Gợi ý "ai thực hiện" đính kèm trong event, dùng khi KHÔNG thể lấy actor từ
 * SecurityContext (vd: đăng nhập — chính là hành động xác thực, context còn rỗng).
 * §6 R13: chỉ primitive/String/UUID — KHÔNG import auditlog.domain (ActorType).
 * actorType là String; listener ở auditlog map sang enum.
 */
public record AuditActorHint(String actorType, UUID actorId, String actorLabel) {}