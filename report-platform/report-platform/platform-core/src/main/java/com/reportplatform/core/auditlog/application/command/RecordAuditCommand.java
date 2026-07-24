package com.reportplatform.core.auditlog.application.command;

import com.reportplatform.core.auditlog.domain.model.ActorType;
import com.reportplatform.core.auditlog.domain.model.AuditResult;

import java.util.UUID;

/**
 * Command để feature khác gọi khi cần ghi audit.
 * Nhớ: cross-feature CẤM import auditlog.domain.model — các enum ở đây là
 * public để dùng từ ngoài (tương tự TenantStatus). Có thể expose port riêng
 * cho từng feature nếu muốn khắt khe hơn — làm ở phase sau.
 */
public record RecordAuditCommand(
        ActorType actorType,
        UUID actorId,
        String actorLabel,
        String action,
        AuditResult result,
        String targetType,
        UUID targetId,
        String errorCode,
        String metadataJson
) {}
