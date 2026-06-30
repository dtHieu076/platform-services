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
@Table(name = "process_definition_versions")
public class ProcessDefinitionVersionEntity extends BaseEntity {
    private UUID processDefinitionId;
    private int versionNumber;
    private String camundaDeploymentId;
    private String camundaDefinitionId;
    private String bpmnContent;
    private String bpmnHash;
    private String deploySource;
    private String migrationPolicy;
    private UUID deployedBy;
    private ZonedDateTime deployedAt;
    private String changeSummary;
}
