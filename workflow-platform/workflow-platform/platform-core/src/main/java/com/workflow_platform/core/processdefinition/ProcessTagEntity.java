package com.workflow_platform.core.processdefinition;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "process_tags")
public class ProcessTagEntity extends BaseEntity {
    private UUID processDefinitionId;
    private String tag;
    private UUID createdBy;
}
