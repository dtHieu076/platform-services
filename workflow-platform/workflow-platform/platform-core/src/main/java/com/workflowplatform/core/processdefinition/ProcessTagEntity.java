package com.workflowplatform.core.processdefinition;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "process_tags", uniqueConstraints = @UniqueConstraint(columnNames = {
        "process_definition_id", "tag_master_id" }))
public class ProcessTagEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "process_definition_id", nullable = false)
    private UUID processDefinitionId;

    @Column(name = "tag_master_id", nullable = false)
    private UUID tagMasterId;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}