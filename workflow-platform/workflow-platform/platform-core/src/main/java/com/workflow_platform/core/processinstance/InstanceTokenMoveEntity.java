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
@Table(name = "instance_token_moves")
public class InstanceTokenMoveEntity extends BaseEntity {
    private UUID processInstanceId;
    private String fromActivityId;
    private String fromActivityName;
    private String toActivityId;
    private String toActivityName;
    private String moveReason;
    private UUID movedBy;
    private ZonedDateTime movedAt;
    private String camundaOperationId;
}
