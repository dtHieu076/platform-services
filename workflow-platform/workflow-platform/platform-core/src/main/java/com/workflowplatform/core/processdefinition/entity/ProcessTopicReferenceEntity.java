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
    name = "process_topic_references",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_ptr_version_element",
            columnNames = {"process_definition_version_id", "element_id"}))
@Getter
@Setter
@NoArgsConstructor
public class ProcessTopicReferenceEntity {

  @Id private UUID id;

  @Column(name = "process_definition_id", nullable = false)
  private UUID processDefinitionId;

  @Column(name = "process_definition_version_id", nullable = false)
  private UUID processDefinitionVersionId;

  @Column(name = "topic_id", nullable = false)
  private UUID topicId;

  @Column(name = "element_id", nullable = false, length = 255)
  private String elementId;

  @Column(name = "element_name", length = 255)
  private String elementName;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static ProcessTopicReferenceEntity create(
      UUID processDefinitionId,
      UUID processDefinitionVersionId,
      UUID topicId,
      String elementId,
      String elementName) {

    Objects.requireNonNull(processDefinitionId, "processDefinitionId");
    Objects.requireNonNull(processDefinitionVersionId, "processDefinitionVersionId");
    Objects.requireNonNull(topicId, "topicId");
    Objects.requireNonNull(elementId, "elementId");

    ProcessTopicReferenceEntity entity = new ProcessTopicReferenceEntity();
    entity.setId(UUID.randomUUID());
    entity.setProcessDefinitionId(processDefinitionId);
    entity.setProcessDefinitionVersionId(processDefinitionVersionId);
    entity.setTopicId(topicId);
    entity.setElementId(elementId.trim());
    entity.setElementName(elementName == null || elementName.isBlank() ? null : elementName.trim());
    return entity;
  }
}
