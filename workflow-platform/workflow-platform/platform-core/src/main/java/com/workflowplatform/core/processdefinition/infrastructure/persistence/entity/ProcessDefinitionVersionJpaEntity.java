package com.workflowplatform.core.processdefinition.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "process_definition_versions",
    uniqueConstraints = @UniqueConstraint(columnNames = {"process_definition_id", "version_number"})
)
@Getter
@Setter
public class ProcessDefinitionVersionJpaEntity {

    @Id
    private UUID id;

    @Column(name = "process_definition_id", nullable = false)
    private UUID processDefinitionId;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(name = "zeebe_deployment_key", nullable = false)
    private Long zeebeDeploymentKey;

    @Column(name = "zeebe_process_definition_key", nullable = false)
    private Long zeebeProcessDefinitionKey;

    @Column(name = "bpmn_content", nullable = false, columnDefinition = "TEXT")
    private String bpmnContent;

    @Column(name = "bpmn_hash", nullable = false, length = 64)
    private String bpmnHash;

    @Column(name = "deploy_source", nullable = false, length = 50)
    private String deploySource;

    @Column(name = "migration_policy", length = 50)
    private String migrationPolicy;

    @Column(name = "deployed_by")
    private UUID deployedBy;

    @Column(name = "deployed_at", nullable = false)
    private Instant deployedAt;

    @Column(name = "change_summary", columnDefinition = "TEXT")
    private String changeSummary;
}