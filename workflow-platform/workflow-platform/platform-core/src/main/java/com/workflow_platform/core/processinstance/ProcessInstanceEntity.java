package com.workflow_platform.core.processinstance;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "process_instances")
public class ProcessInstanceEntity extends BaseEntity {
    private UUID environmentId;
    private String camundaInstanceId;
    private UUID processDefinitionId;
    private int processVersion;
    private String status;
    private String startedByType;
    private UUID startedByUserId;
    private UUID startedByServiceId;
    private String startedByExternalKey;
    private String businessKey;
    private String initialVariables;
    private ZonedDateTime startTime;
    private ZonedDateTime endTime;
    private String terminateReason;
    private UUID terminatedBy;
}
