package com.workflowplatform.core.processdefinition.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record DeployProcessDefinitionRequest(
    @NotBlank(message = "name is required") String name,
    @NotNull(message = "ownerTeamId is required") UUID ownerTeamId,
    String changeSummary,
    @NotBlank(message = "migrationPolicy is required") String migrationPolicy,
    @NotBlank(message = "deploySource is required") String deploySource,
    @NotNull(message = "topicAssignments is required")
        List<@Valid TopicServiceAssignment> topicAssignments,
    List<@Valid WebhookAssignment> webhookAssignments) {

  public DeployProcessDefinitionRequest {
    topicAssignments = topicAssignments == null ? List.of() : List.copyOf(topicAssignments);
    webhookAssignments = webhookAssignments == null ? List.of() : List.copyOf(webhookAssignments);
  }

  public record TopicServiceAssignment(
      @NotBlank(message = "topicName is required") String topicName,
      @NotNull(message = "primaryServiceId is required") UUID primaryServiceId) {}

  public record WebhookAssignment(
      @NotBlank(message = "elementId is required") String elementId,
      @NotBlank(message = "messageName is required") String messageName,
      @NotNull(message = "webhookEndpointId is required") UUID webhookEndpointId) {}
}
