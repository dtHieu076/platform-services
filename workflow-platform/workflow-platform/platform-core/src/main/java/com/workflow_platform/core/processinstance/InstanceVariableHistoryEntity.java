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
@Table(name = "instance_variables_history")
public class InstanceVariableHistoryEntity extends BaseEntity {
    private UUID processInstanceId;
    private String variableName;
    private String oldValue;
    private String newValue;
    private String changeReason;
    private UUID changedBy;
    private ZonedDateTime changedAt;
}
