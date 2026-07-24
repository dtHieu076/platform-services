package com.reportplatform.core.auditlog.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.auditlog.domain.model.ActorType;
import com.reportplatform.core.auditlog.domain.model.AuditResult;

import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AuditLogResponse(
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
