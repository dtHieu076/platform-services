package com.workflowplatform.core.processdefinition;

import com.workflowplatform.core.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * UC-01..UC-08, UC-12. Zeebe has no "suspended definition" concept â€” status is
 * platform-only (see DB spec Â§3.2 note): checked before calling CreateProcessInstanceCommand.
 */
@Getter
@Setter
@Entity
@Table(name = "process_definitions")
public class ProcessDefinitionEntity extends BaseEntity {

    @Column(name = "environment_id", nullable = false)
    private UUID environmentId;

    @Column(name = "bpmn_process_id", nullable = false, length = 255)
    private String bpmnProcessId; // stable across all versions

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "owner_team_id")
    private UUID ownerTeamId;

    @Column(name = "status", nullable = false, length = 50)
    private String status; // active / suspended / archived

    @Column(name = "latest_version", nullable = false)
    private int latestVersion = 1;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "archived_at")
    private Instant archivedAt;

    @Column(name = "archived_by")
    private UUID archivedBy;

    @Column(name = "archived_reason", columnDefinition = "TEXT")
    private String archivedReason;
}
