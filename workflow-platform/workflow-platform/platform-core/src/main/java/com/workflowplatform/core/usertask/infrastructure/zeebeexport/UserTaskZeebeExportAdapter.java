package com.workflowplatform.core.usertask.infrastructure.zeebeexport;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import com.workflowplatform.core.processinstance.application.command.AppendTimelineEventCommand;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceTimelineAppendPort;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventSource;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventType;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceSpringDataRepository;
import com.workflowplatform.core.usertask.infrastructure.persistence.entity.UserTaskJpaEntity;
import com.workflowplatform.core.usertask.infrastructure.persistence.repository.UserTaskSpringDataRepository;
import java.time.Instant;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

public class UserTaskZeebeExportAdapter implements ZeebeExportRecordHandler {

  private static final Logger LOG = LoggerFactory.getLogger(UserTaskZeebeExportAdapter.class);

  private final UserTaskSpringDataRepository tasks;
  private final ProcessInstanceSpringDataRepository instances;
  private final ObjectMapper objectMapper;
  private final ProcessInstanceTimelineAppendPort timeline;

  public UserTaskZeebeExportAdapter(
      UserTaskSpringDataRepository tasks,
      ProcessInstanceSpringDataRepository instances,
      ObjectMapper objectMapper,
      ProcessInstanceTimelineAppendPort timeline) {
    this.tasks = Objects.requireNonNull(tasks);
    this.instances = Objects.requireNonNull(instances);
    this.objectMapper = Objects.requireNonNull(objectMapper);
    this.timeline = Objects.requireNonNull(timeline);
  }

  @Override
  public String valueType() {
    return "USER_TASK";
  }

  @Override
  @Transactional
  public void handle(ZeebeExportedRecord record) {
    JsonNode v = record.value();
    if (v == null || v.isMissingNode()) return;

    long userTaskKey = v.path("userTaskKey").asLong();
    if (userTaskKey <= 0) return;

    String intent = record.intent() == null ? "" : record.intent().value();
    long position =
        record.position() == null || record.position().value() == null
            ? System.currentTimeMillis()
            : record.position().value();

    long zeebeInstanceKey = v.path("processInstanceKey").asLong();
    UUID instanceId =
        instances
            .findByZeebeProcessInstanceKey(zeebeInstanceKey)
            .map(pi -> pi.getId())
            .orElse(null);
    UUID environmentId =
        instances
            .findByZeebeProcessInstanceKey(zeebeInstanceKey)
            .map(pi -> pi.getEnvironmentId())
            .orElse(null);

    if (environmentId == null) {
      LOG.debug("Skip USER_TASK zeebeKey={} — unknown process instance", userTaskKey);
      return;
    }

    UserTaskJpaEntity entity =
        tasks
            .findByEnvironmentIdAndZeebeUserTaskKey(environmentId, userTaskKey)
            .orElseGet(UserTaskJpaEntity::new);
    if (entity.getId() != null && entity.getPosition() >= position) return;

    if (entity.getId() == null) entity.setId(UUID.randomUUID());
    entity.setEnvironmentId(environmentId);
    entity.setZeebeUserTaskKey(userTaskKey);
    entity.setPosition(position);
    entity.setProcessInstanceId(instanceId);
    entity.setElementInstanceKey(v.path("elementInstanceKey").asLong());
    entity.setBpmnElementId(v.path("elementId").asText(null));
    entity.setBpmnProcessId(v.path("bpmnProcessId").asText(null));
    entity.setState(mapState(intent));
    entity.setAssignee(v.path("assignee").asText(null));
    entity.setFormKey(v.path("formKey").asText(null));
    entity.setPriority(v.path("priority").isMissingNode() ? null : v.path("priority").asInt());
    entity.setCreatedAt(record.timestamp() == null ? Instant.now() : record.timestamp());

    if ("ASSIGNED".equals(intent) || "CLAIMED".equals(intent)) {
      entity.setClaimedAt(Instant.now());
    }
    if ("COMPLETED".equals(intent)) {
      entity.setCompletedAt(Instant.now());
    }

    tasks.save(entity);
    LOG.debug("Synced USER_TASK zeebeKey={} state={}", userTaskKey, entity.getState());

    TimelineEventType taskEvent = mapUserTaskIntent(intent);
    if (taskEvent != null && instanceId != null && environmentId != null) {
      timeline.append(
          AppendTimelineEventCommand.builder()
              .processInstanceId(instanceId)
              .environmentId(environmentId)
              .occurredAt(record.timestamp() == null ? Instant.now() : record.timestamp())
              .zeebePosition(position)
              .eventType(taskEvent)
              .source(TimelineEventSource.ZEEBE_EXPORT)
              .elementId(entity.getBpmnElementId())
              .elementInstanceKey(entity.getElementInstanceKey())
              .metadata(
                  Map.of(
                      "userTaskKey", userTaskKey,
                      "assignee", entity.getAssignee() == null ? "" : entity.getAssignee(),
                      "intent", intent))
              .build());
    }
  }

  private static TimelineEventType mapUserTaskIntent(String intent) {
    return switch (intent) {
      case "CREATED" -> TimelineEventType.USER_TASK_CREATED;
      case "ASSIGNED", "CLAIMED" -> TimelineEventType.USER_TASK_CLAIMED;
      case "COMPLETED" -> TimelineEventType.USER_TASK_COMPLETED;
      case "CANCELED" -> TimelineEventType.USER_TASK_CANCELED;
      default -> null;
    };
  }

  private String mapState(String intent) {
    return switch (intent) {
      case "CREATED", "UPDATED" -> "created";
      case "ASSIGNED", "CLAIMED" -> "claimed";
      case "COMPLETED" -> "completed";
      case "CANCELED" -> "canceled";
      default -> "created";
    };
  }

  private Map<String, Object> parseMap(JsonNode node) {
    if (node == null || node.isMissingNode() || node.isNull()) return Map.of();
    String text = node.isTextual() ? node.asText() : node.toString();
    try {
      return objectMapper.readValue(text, new TypeReference<>() {});
    } catch (Exception e) {
      return Map.of();
    }
  }
}
