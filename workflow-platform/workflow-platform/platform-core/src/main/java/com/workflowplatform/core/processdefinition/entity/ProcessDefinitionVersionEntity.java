package com.workflowplatform.core.processdefinition.entity;

import com.workflowplatform.core.processdefinition.entity.enums.DeploySource;
import com.workflowplatform.core.processdefinition.entity.enums.MigrationPolicy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(
    name = "process_definition_versions",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_pdv_definition_version",
            columnNames = {"process_definition_id", "version_number"}))
@Getter
@Setter
@NoArgsConstructor
public class ProcessDefinitionVersionEntity {

  @Id private UUID id;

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

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static ProcessDefinitionVersionEntity createNew(
      UUID processDefinitionId,
      int versionNumber,
      Long zeebeDeploymentKey,
      Long zeebeProcessDefinitionKey,
      String bpmnContent,
      String bpmnHash,
      DeploySource deploySource,
      MigrationPolicy migrationPolicy,
      UUID deployedBy,
      Instant deployedAt,
      String changeSummary) {

    Objects.requireNonNull(processDefinitionId, "processDefinitionId");
    Objects.requireNonNull(bpmnContent, "bpmnContent");
    Objects.requireNonNull(bpmnHash, "bpmnHash");
    Objects.requireNonNull(deploySource, "deploySource");
    Objects.requireNonNull(deployedAt, "deployedAt");

    ProcessDefinitionVersionEntity entity = new ProcessDefinitionVersionEntity();
    entity.setId(UUID.randomUUID());
    entity.setProcessDefinitionId(processDefinitionId);
    entity.setVersionNumber(versionNumber);
    entity.setZeebeDeploymentKey(zeebeDeploymentKey);
    entity.setZeebeProcessDefinitionKey(zeebeProcessDefinitionKey);
    entity.setBpmnContent(bpmnContent);
    entity.setBpmnHash(bpmnHash);
    entity.setDeploySource(deploySource.dbValue());
    entity.setMigrationPolicy(migrationPolicy == null ? null : migrationPolicy.dbValue());
    entity.setDeployedBy(deployedBy);
    entity.setDeployedAt(deployedAt);
    entity.setChangeSummary(changeSummary);
    return entity;
  }
}
