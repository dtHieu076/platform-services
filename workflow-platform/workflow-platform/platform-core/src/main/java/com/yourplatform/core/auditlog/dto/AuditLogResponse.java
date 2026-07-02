package com.yourplatform.core.auditlog.dto;

import lombok.*;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponse {
    private UUID id;
    private String actorType;
    private UUID actorUserId;
    private String actorName;
    private String action;
    private String resourceType;
    private String resourceId;
    private String resourceName;
    private Map<String, Object> beforeState;
    private Map<String, Object> afterState;
    private String reason;
    private String ipAddress;
    private OffsetDateTime createdAt;
}
