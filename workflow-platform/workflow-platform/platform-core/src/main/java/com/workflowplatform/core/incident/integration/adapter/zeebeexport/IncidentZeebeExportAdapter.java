package com.workflowplatform.core.incident.integration.adapter.zeebeexport;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.incident.entity.IncidentEntity;
import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.ZeebeExportRecordHandler;
import com.workflowplatform.core.processinstance.dto.request.AppendTimelineEventRequest;
import com.workflowplatform.core.processinstance.entity.enums.TimelineEventSource;
import com.workflowplatform.core.processinstance.entity.enums.TimelineEventType;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import com.workflowplatform.core.processinstance.service.ProcessInstanceTimelineService;
import com.workflowplatform.core.realtime.UiRealtimePublisher;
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
public class IncidentZeebeExportAdapter implements ZeebeExportRecordHandler {

  private static final Logger LOG = LoggerFactory.getLogger(IncidentZeebeExportAdapter.class);

  private final IncidentRepository incidents;
  private final ProcessInstanceRepository instances;
  private final ProcessInstanceTimelineService timeline;
  private final UiRealtimePublisher realtime;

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

    String intent = record.intent() == null ? "" : record.intent();
    long position = record.position() == null ? System.currentTimeMillis() : record.position();

    IncidentEntity entity = incidents.findByZeebeIncidentKey(key).orElseGet(IncidentEntity::new);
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
      instances
          .findById(entity.getProcessInstanceId())
          .ifPresent(
              pi -> {
                UUID envId = pi.getEnvironmentId();
                if (envId == null) {
                  return;
                }

                // ───── ĐỒNG BỘ STATUS THEO INCIDENT INTENT ─────
                boolean statusChanged = false;
                if ("CREATED".equals(intent)) {
                  String before = pi.getStatus();
                  pi.markIncident();
                  if (!before.equals(pi.getStatus())) {
                    instances.save(pi);
                    statusChanged = true;
                  }
                } else if ("RESOLVED".equals(intent)) {
                  long remaining = incidents.countByProcessInstanceIdAndStatus(pi.getId(), "open");
                  if (remaining == 0) {
                    String before = pi.getStatus();
                    pi.markRecoveredFromIncident();
                    if (!before.equals(pi.getStatus())) {
                      instances.save(pi);
                      statusChanged = true;
                    }
                  }
                }

                // Publish WS: status + openIncidentCount
                long openCount = incidents.countByProcessInstanceIdAndStatus(pi.getId(), "open");
                realtime.publishInstanceStatus(
                    envId, pi.getId(), pi.getStatus(), (int) openCount, pi.getEndTime());

                TimelineEventType type =
                    "CREATED".equals(intent)
                        ? TimelineEventType.INCIDENT_OPENED
                        : TimelineEventType.INCIDENT_RESOLVED;

                timeline.append(
                    AppendTimelineEventRequest.builder()
                        .processInstanceId(pi.getId())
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
                                    entity.getIncidentType() == null
                                        ? ""
                                        : entity.getIncidentType(),
                                "intent", intent))
                        .build());

                if ("CREATED".equals(intent)) {
                  realtime.publishIncidentOpened(
                      envId,
                      pi.getId(),
                      entity.getId(),
                      entity.getIncidentType(),
                      entity.getElementId(),
                      entity.getElementInstanceKey(),
                      entity.getIncidentMessage(),
                      record.timestamp() == null ? Instant.now() : record.timestamp());
                }
              });
    }
  }

  @Override
  public void handleBatch(java.util.List<ZeebeExportedRecord> records) {
    if (records == null || records.isEmpty()) return;
    for (ZeebeExportedRecord r : records) {
      handle(r);
    }
  }
}
