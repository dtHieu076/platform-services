package com.workflow_platform.core.processdefinition;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "process_definitions")
public class ProcessDefinitionEntity extends BaseEntity {
    private UUID environmentId;
    private String camundaProcessKey;
    private String name;
    private String description;
    private UUID ownerTeamId;
    private String status;
    private int latestVersion;
    private UUID createdBy;
    private ZonedDateTime archivedAt;
    private UUID archivedBy;
    private String archivedReason;
}
