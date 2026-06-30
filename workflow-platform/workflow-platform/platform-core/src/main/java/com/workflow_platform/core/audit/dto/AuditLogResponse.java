package com.workflow_platform.core.audit.dto;

import lombok.*;
import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponse {
    private UUID id;
    private UUID environmentId;
    private String actorType;
    private UUID actorUserId;
    private String actorUserName;
    private UUID actorServiceId;
    private String actorServiceName;
    private String action;
    private String resourceType;
    private String resourceId;
    private String resourceName;
    private String beforeState;
    private String afterState;
    private String reason;
    private String ipAddress;
    private String userAgent;
    private String requestId;
    private ZonedDateTime createdAt;
}