package com.workflowplatform.core.processdefinition.entity;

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

@Entity
@Table(
    name = "process_tags",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_process_tags_definition_tag_master",
            columnNames = {"process_definition_id", "tag_master_id"}))
@Getter
@Setter
@NoArgsConstructor
public class ProcessTagEntity {

  @Id private UUID id;

  @Column(name = "process_definition_id", nullable = false)
  private UUID processDefinitionId;

  @Column(name = "tag_master_id", nullable = false)
  private UUID tagMasterId;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  public static ProcessTagEntity create(UUID processDefinitionId, UUID tagMasterId) {
    Objects.requireNonNull(processDefinitionId, "processDefinitionId");
    Objects.requireNonNull(tagMasterId, "tagMasterId");
    ProcessTagEntity entity = new ProcessTagEntity();
    entity.setId(UUID.randomUUID());
    entity.setProcessDefinitionId(processDefinitionId);
    entity.setTagMasterId(tagMasterId);
    return entity;
  }
}
