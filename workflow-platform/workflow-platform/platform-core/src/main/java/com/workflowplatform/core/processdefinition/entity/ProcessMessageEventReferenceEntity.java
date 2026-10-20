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
    name = "process_message_event_references",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_pmer_version_element",
            columnNames = {"process_definition_version_id", "element_id"}))
@Getter
@Setter
@NoArgsConstructor
public class ProcessMessageEventReferenceEntity {

  @Id private UUID id;

  @Column(name = "process_definition_id", nullable = false)
  private UUID processDefinitionId;

  @Column(name = "process_definition_version_id", nullable = false)
  private UUID processDefinitionVersionId;

  @Column(name = "webhook_endpoint_id", nullable = false)
  private UUID webhookEndpointId;

  @Column(name = "element_id", nullable = false, length = 255)
  private String elementId;

  @Column(name = "element_name", length = 255)
  private String elementName;

  @Column(name = "message_name", nullable = false, length = 255)
  private String messageName;

  @Column(name = "correlation_key_expr", length = 500)
  private String correlationKeyExpr;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  public static ProcessMessageEventReferenceEntity create(
      UUID processDefinitionId,
      UUID processDefinitionVersionId,
      UUID webhookEndpointId,
      String elementId,
      String elementName,
      String messageName,
      String correlationKeyExpr) {

    Objects.requireNonNull(processDefinitionId, "processDefinitionId");
    Objects.requireNonNull(processDefinitionVersionId, "processDefinitionVersionId");
    Objects.requireNonNull(webhookEndpointId, "webhookEndpointId");
    Objects.requireNonNull(elementId, "elementId");
    Objects.requireNonNull(messageName, "messageName");

    ProcessMessageEventReferenceEntity entity = new ProcessMessageEventReferenceEntity();
    entity.setId(UUID.randomUUID());
    entity.setProcessDefinitionId(processDefinitionId);
    entity.setProcessDefinitionVersionId(processDefinitionVersionId);
    entity.setWebhookEndpointId(webhookEndpointId);
    entity.setElementId(elementId.trim());
    entity.setElementName(elementName == null || elementName.isBlank() ? null : elementName.trim());
    entity.setMessageName(messageName.trim());
    entity.setCorrelationKeyExpr(
        correlationKeyExpr == null || correlationKeyExpr.isBlank()
            ? null
            : correlationKeyExpr.trim());
    return entity;
  }
}
