package com.workflow_platform.core.audit;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "audit_logs")
public class AuditLogEntity extends BaseEntity {
    private UUID environmentId;
    private String actorType;
    private UUID actorUserId;
    private UUID actorServiceId;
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
}
