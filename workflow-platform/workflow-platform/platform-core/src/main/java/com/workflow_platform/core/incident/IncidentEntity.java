package com.workflow_platform.core.incident;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "incidents")
public class IncidentEntity extends BaseEntity {
    private String camundaIncidentId;
    private UUID processInstanceId;
    private UUID externalTaskId;
    private UUID topicId;
    private String incidentType;
    private String incidentMessage;
    private String status;
    private int retryAttempts;
    private ZonedDateTime lastRetryAt;
    private ZonedDateTime resolvedAt;
    private UUID resolvedBy;
    private String resolutionNote;
}
