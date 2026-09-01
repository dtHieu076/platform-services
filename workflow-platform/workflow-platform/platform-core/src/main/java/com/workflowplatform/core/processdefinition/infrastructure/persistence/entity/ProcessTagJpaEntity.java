package com.workflowplatform.core.processdefinition.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "process_tags",
    uniqueConstraints = @UniqueConstraint(columnNames = {"process_definition_id", "tag_master_id"})
)
@Getter
@Setter
public class ProcessTagJpaEntity {

    @Id
    private UUID id;

    @Column(name = "process_definition_id", nullable = false)
    private UUID processDefinitionId;

    @Column(name = "tag_master_id", nullable = false)
    private UUID tagMasterId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}