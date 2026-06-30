package com.workflow_platform.core.incident;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "incident_comments")
public class IncidentCommentEntity extends BaseEntity {
    private UUID incidentId;
    private String comment;
    private UUID commentedBy;
}
