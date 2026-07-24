package com.reportplatform.core.auditlog.application.view;

import com.reportplatform.core.auditlog.domain.model.ActorType;
import com.reportplatform.core.auditlog.domain.model.AuditResult;

import java.time.Instant;
import java.util.UUID;

public record AuditLogView(
        UUID id,
        Instant occurredAt,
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
