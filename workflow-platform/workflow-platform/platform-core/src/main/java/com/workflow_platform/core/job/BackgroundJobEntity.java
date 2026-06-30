package com.workflow_platform.core.job;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "background_jobs")
public class BackgroundJobEntity extends BaseEntity {
    private String jobType;
    private String status;
    private String payload;
    private String result;
    private String errorMessage;
    private UUID createdBy;
    private ZonedDateTime startedAt;
    private ZonedDateTime completedAt;
}
