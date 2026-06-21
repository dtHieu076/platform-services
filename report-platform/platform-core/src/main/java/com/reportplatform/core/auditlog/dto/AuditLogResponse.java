package com.reportplatform.core.auditlog.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.auditlog.AuditLogEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuditLogResponse {
    private UUID id;
    private UUID tenantId;
    private AuditLogEntity.ActorType actorType;
    private String actorId;
    private String action;
    private String targetEntityType;
    private UUID targetEntityId;
    private AuditLogEntity.AuditResult result;
    private Instant createdAt;
}
