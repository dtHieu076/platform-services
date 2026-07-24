package com.workflowplatform.core.topic;

import com.workflowplatform.core.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** UC-30, UC-31, UC-35. name maps 1:1 to zeebe:taskDefinition type="..." in BPMN. */
@Getter
@Setter
@Entity
@Table(name = "topics", uniqueConstraints = @jakarta.persistence.UniqueConstraint(
        columnNames = {"environment_id", "name"}))
public class TopicEntity extends BaseEntity {

    @Column(name = "environment_id", nullable = false)
    private UUID environmentId;

    @Column(name = "name", nullable = false)
    private String name; // Job Type, e.g. payment.charge

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "owner_team_id")
    private UUID ownerTeamId;
}
