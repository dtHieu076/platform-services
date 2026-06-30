package com.workflow_platform.core.task;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "external_tasks")
public class ExternalTaskEntity extends BaseEntity {
    private String camundaTaskId;
    private UUID processInstanceId;
    private UUID topicId;
    private String activityId;
    private String activityName;
    private String status;
    private UUID lockedByServiceId;
    private ZonedDateTime lockExpiryTime;
    private String workerInstanceId;
    private int retryCount;
    private Integer retryRemaining;
    private String errorMessage;
    private String errorDetails;
    private ZonedDateTime completedAt;
    private Integer processingDurationMs;
    private String errorCode;
}
