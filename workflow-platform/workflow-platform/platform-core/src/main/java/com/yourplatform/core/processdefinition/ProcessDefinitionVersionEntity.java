package com.yourplatform.core.processdefinition;

import com.yourplatform.core.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** UC-04, UC-09. Platform assigns version_number independently of Zeebe's own version counter. */
@Getter
@Setter
@Entity
@Table(name = "process_definition_versions")
public class ProcessDefinitionVersionEntity extends BaseEntity {

    @Column(name = "process_definition_id", nullable = false)
    private UUID processDefinitionId;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(name = "zeebe_deployment_key", nullable = false)
    private Long zeebeDeploymentKey;

    @Column(name = "zeebe_process_definition_key", nullable = false, unique = true)
    private Long zeebeProcessDefinitionKey;

    @Column(name = "bpmn_content", nullable = false, columnDefinition = "TEXT")
    private String bpmnContent;

    @Column(name = "bpmn_hash", nullable = false, length = 64)
    private String bpmnHash;

    @Column(name = "deploy_source", nullable = false, length = 50)
    private String deploySource; // manual / cicd

    @Column(name = "migration_policy", length = 50)
    private String migrationPolicy; // keep_old / migrate

    @Column(name = "deployed_by")
    private UUID deployedBy;

    @Column(name = "deployed_at", nullable = false)
    private Instant deployedAt;

    @Column(name = "change_summary", columnDefinition = "TEXT")
    private String changeSummary;
}
