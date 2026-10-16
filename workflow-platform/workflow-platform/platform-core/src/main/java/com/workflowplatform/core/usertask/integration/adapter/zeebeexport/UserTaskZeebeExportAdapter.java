package com.workflowplatform.core.usertask.integration.adapter.zeebeexport;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.ZeebeExportRecordHandler;
import com.workflowplatform.core.processinstance.dto.request.AppendTimelineEventRequest;
import com.workflowplatform.core.processinstance.entity.enums.TimelineEventSource;
import com.workflowplatform.core.processinstance.entity.enums.TimelineEventType;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import com.workflowplatform.core.processinstance.service.ProcessInstanceTimelineService;
import com.workflowplatform.core.realtime.UiRealtimePublisher;
import com.workflowplatform.core.usertask.entity.UserTaskEntity;
import com.workflowplatform.core.usertask.repository.UserTaskRepository;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class UserTaskZeebeExportAdapter implements ZeebeExportRecordHandler {

  private static final Logger LOG = LoggerFactory.getLogger(UserTaskZeebeExportAdapter.class);

  private final UserTaskRepository tasks;
  private final ProcessInstanceRepository instances;
  private final ProcessInstanceTimelineService timeline;
  private final UiRealtimePublisher realtime;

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

    String intent = record.intent() == null ? "" : record.intent();
    long position = record.position() == null ? System.currentTimeMillis() : record.position();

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

    UserTaskEntity entity =
        tasks
            .findByEnvironmentIdAndZeebeUserTaskKey(environmentId, userTaskKey)
            .orElseGet(UserTaskEntity::new);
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
          AppendTimelineEventRequest.builder()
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

      if (taskEvent != null && instanceId != null && environmentId != null) {
        Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("instanceId", instanceId.toString());
        payload.put("userTaskKey", userTaskKey);
        if (entity.getBpmnElementId() != null) payload.put("elementId", entity.getBpmnElementId());
        if (entity.getElementInstanceKey() != null)
          payload.put("elementInstanceKey", entity.getElementInstanceKey());
        if (entity.getAssignee() != null) payload.put("assignee", entity.getAssignee());
        payload.put("taskState", entity.getState());
        payload.put("eventType", taskEvent.name());
        payload.put("occurredAt", Instant.now().toString());
      }
    }
  }

  @Override
  public void handleBatch(java.util.List<ZeebeExportedRecord> records) {
    if (records == null || records.isEmpty()) return;
    for (ZeebeExportedRecord r : records) {
      handle(r);
    }
  }

  // ============================================================
  // PRIVATE
  // ============================================================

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
}
