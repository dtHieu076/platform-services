package com.workflowplatform.core.processdefinition.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "process_definitions")
@Getter
@Setter
public class ProcessDefinitionJpaEntity {

    @Id
    private UUID id;

    @Column(name = "environment_id", nullable = false)
    private UUID environmentId;

    @Column(name = "bpmn_process_id", nullable = false, length = 255)
    private String bpmnProcessId;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "owner_team_id")
    private UUID ownerTeamId;

    @Column(nullable = false, length = 50)
    private String status;

    @Column(name = "latest_version", nullable = false)
    private int latestVersion;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "archived_at")
    private Instant archivedAt;

    @Column(name = "archived_by")
    private UUID archivedBy;

    @Column(name = "archived_reason", columnDefinition = "TEXT")
    private String archivedReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}