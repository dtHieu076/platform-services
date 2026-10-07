package com.workflowplatform.core.incident.infrastructure.zeebeexport;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.incident.infrastructure.persistence.entity.IncidentJpaEntity;
import com.workflowplatform.core.incident.infrastructure.persistence.repository.IncidentSpringDataRepository;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import com.workflowplatform.core.processinstance.application.command.AppendTimelineEventCommand;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceTimelineAppendPort;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventSource;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventType;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceSpringDataRepository;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

public class IncidentZeebeExportAdapter implements ZeebeExportRecordHandler {

  private static final Logger LOG = LoggerFactory.getLogger(IncidentZeebeExportAdapter.class);

  private final IncidentSpringDataRepository incidents;
  private final ProcessInstanceSpringDataRepository instances;
  private final ProcessInstanceTimelineAppendPort timeline;

  public IncidentZeebeExportAdapter(
      IncidentSpringDataRepository incidents,
      ProcessInstanceSpringDataRepository instances,
      ProcessInstanceTimelineAppendPort timeline) {
    this.incidents = Objects.requireNonNull(incidents);
    this.instances = Objects.requireNonNull(instances);
    this.timeline = Objects.requireNonNull(timeline);
  }

  @Override
  public String valueType() {
    return "INCIDENT";
  }

  @Override
  @Transactional
  public void handle(ZeebeExportedRecord record) {
    JsonNode v = record.value();
    if (v == null || v.isMissingNode()) return;

    long key = v.path("incidentKey").asLong();
    if (key <= 0) return;

    String intent = record.intent() == null ? "" : record.intent().value();
    long position =
        record.position() == null || record.position().value() == null
            ? System.currentTimeMillis()
            : record.position().value();

    IncidentJpaEntity entity =
        incidents.findByZeebeIncidentKey(key).orElseGet(IncidentJpaEntity::new);
    if (entity.getId() != null && entity.getPosition() >= position) return;

    if (entity.getId() == null) entity.setId(UUID.randomUUID());
    entity.setZeebeIncidentKey(key);
    entity.setPosition(position);
    entity.setIncidentType(v.path("errorType").asText(null));
    entity.setIncidentMessage(v.path("errorMessage").asText(null));
    entity.setElementId(v.path("elementId").asText(null));
    entity.setElementInstanceKey(v.path("elementInstanceKey").asLong());
    entity.setStatus("CREATED".equals(intent) ? "open" : "resolved");
    entity.setCreatedAt(record.timestamp() == null ? Instant.now() : record.timestamp());

    if ("RESOLVED".equals(intent)) {
      entity.setResolvedAt(Instant.now());
    }

    long zeebeInstanceKey = v.path("processInstanceKey").asLong();
    if (zeebeInstanceKey > 0) {
      instances
          .findByZeebeProcessInstanceKey(zeebeInstanceKey)
          .ifPresent(pi -> entity.setProcessInstanceId(pi.getId()));
    }

    incidents.save(entity);
    LOG.debug("Synced INCIDENT zeebeKey={} status={}", key, entity.getStatus());

    if (entity.getProcessInstanceId() != null) {
      UUID envId =
          instances
              .findById(entity.getProcessInstanceId())
              .map(pi -> pi.getEnvironmentId())
              .orElse(null);
      if (envId != null) {
        TimelineEventType type =
            "CREATED".equals(intent)
                ? TimelineEventType.INCIDENT_OPENED
                : TimelineEventType.INCIDENT_RESOLVED;
        timeline.append(
            AppendTimelineEventCommand.builder()
                .processInstanceId(entity.getProcessInstanceId())
                .environmentId(envId)
                .occurredAt(record.timestamp() == null ? Instant.now() : record.timestamp())
                .zeebePosition(position)
                .eventType(type)
                .source(TimelineEventSource.ZEEBE_EXPORT)
                .elementId(entity.getElementId())
                .elementInstanceKey(entity.getElementInstanceKey())
                .jobKey(entity.getZeebeJobKey())
                .errorMessage(entity.getIncidentMessage())
                .metadata(
                    Map.of(
                        "incidentKey", key,
                        "incidentType",
                            entity.getIncidentType() == null ? "" : entity.getIncidentType(),
                        "intent", intent))
                .build());
      }
    }
  }
}
