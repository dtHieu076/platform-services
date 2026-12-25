package com.workflowplatform.core.processinstance.pipeline;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher.OutboundWebhookMessage;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.realtime.WsCoalescingQueue;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.realtime.WsUpdate;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.KeySpace;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStore;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.Reducer;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import com.workflowplatform.core.processinstance.integration.adapter.BpmnElementNameResolver;
import com.workflowplatform.core.processinstance.integration.port.ProcessDefinitionLookupPort;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import com.workflowplatform.core.shared.port.CachePort;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.rocksdb.WriteBatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProcessInstanceReducer implements Reducer {
  private static final Logger LOG = LoggerFactory.getLogger(ProcessInstanceReducer.class);
  private static final String ENV_CACHE_PREFIX = "zeebe:env:";
  private static final String VALUE_TYPE = "PROCESS_INSTANCE";
  private static final String PROCESS_ELEMENT_TYPE = "PROCESS";
  private static final String SEQUENCE_FLOW_ELEMENT_TYPE = "SEQUENCE_FLOW";
  private static final String STATUS_COMPLETED = "completed";
  private static final String STATUS_TERMINATED = "terminated";
  private static final String INSTANCE_COMPLETED_EVENT = "instance.completed";
  private static final String INSTANCE_TERMINATED_EVENT = "instance.terminated";
  private static final String WEBHOOK_SCHEMA_VERSION = "1.0";
  private static final String INTENT_ELEMENT_COMPLETED = "ELEMENT_COMPLETED";
  private static final String INTENT_ELEMENT_COMPLETING = "ELEMENT_COMPLETING";
  private static final String INTENT_ELEMENT_TERMINATED = "ELEMENT_TERMINATED";
  private static final String INTENT_ELEMENT_TERMINATING = "ELEMENT_TERMINATING";
  private static final String INTENT_ELEMENT_ACTIVATING = "ELEMENT_ACTIVATING";
  private static final String INTENT_ELEMENT_ACTIVATED = "ELEMENT_ACTIVATED";
  private final CachePort cache;
  private final ProcessDefinitionLookupPort definitions;
  private final BpmnElementNameResolver names;
  private final WsCoalescingQueue wsQueue;
  private final OutboundWebhookPublisher outboundWebhookPublisher;
  private final ProcessInstanceRepository processInstances;

  @Override
  public String valueType() {
    return VALUE_TYPE;
  }

  @Override
  public void reduce(ZeebeExportedRecord record, PShardStateStore store, WriteBatch batch) {
    Objects.requireNonNull(record, "record");
    Objects.requireNonNull(store, "store");
    Objects.requireNonNull(batch, "batch");
    JsonNode value = record.value();
    if (value == null || value.isMissingNode() || value.isNull()) {
      return;
    }
    long processInstanceKey = value.path("processInstanceKey").asLong();
    if (processInstanceKey <= 0L) {
      return;
    }
    String elementType = value.path("bpmnElementType").asText("");
    String intent = record.intent() == null ? "" : record.intent();
    Instant occurredAt = record.timestamp() == null ? Instant.now() : record.timestamp();
    long position = record.position() == null ? 0L : record.position();
    if (PROCESS_ELEMENT_TYPE.equals(elementType)) {
      reduceProcessLifecycle(
          store, batch, record, processInstanceKey, intent, occurredAt, position);
      return;
    }
    reduceElement(
        store, batch, record, processInstanceKey, elementType, intent, occurredAt, position);
  }

  private void reduceProcessLifecycle(
      PShardStateStore store,
      WriteBatch batch,
      ZeebeExportedRecord record,
      long processInstanceKey,
      String intent,
      Instant occurredAt,
      long position) {
    Optional<ProcessInstanceState> existing =
        store.get(KeySpace.PROCESS_INSTANCE, processInstanceKey, ProcessInstanceState.class);
    boolean created = existing.isEmpty();
    ProcessInstanceState currentState =
        existing.orElseGet(() -> createInitialState(record, processInstanceKey, occurredAt));
    if (currentState == null) {
      throw new IllegalStateException(
          "PROCESS_INSTANCE_STATE_UNAVAILABLE piKey=" + processInstanceKey);
    }
    ProcessInstanceState stateWithBusinessKey = applyBusinessKey(currentState, record.value());
    ProcessInstanceState nextState =
        applyProcessIntent(stateWithBusinessKey, intent, occurredAt, position);
    boolean changed = !nextState.equals(currentState);
    if (changed) {
      publishRealtimeStatus(currentState, nextState, occurredAt);
      logStateChange(processInstanceKey, currentState, nextState, intent, position);
    }
    if (created || changed) {
      store.put(KeySpace.PROCESS_INSTANCE, processInstanceKey, nextState, batch);
    }
    if (changed) {
      publishLifecycleWebhook(nextState, position, occurredAt);
    }
  }

  private ProcessInstanceState createInitialState(
      ZeebeExportedRecord record, long processInstanceKey, Instant occurredAt) {

    UUID environmentId = readEnvironmentFromCache(processInstanceKey);

    // Cache đã hết hạn: khôi phục thông tin từ PostgreSQL.
    if (environmentId == null) {
      ProcessInstanceEntity projection =
          processInstances.findByZeebeProcessInstanceKey(processInstanceKey).orElse(null);

      if (projection == null) {
        LOG.debug("pi_reducer_env_cache_miss zeebeKey={}", processInstanceKey);
        return null;
      }

      environmentId = projection.getEnvironmentId();

      cache.put(
          ENV_CACHE_PREFIX + processInstanceKey, environmentId.toString(), Duration.ofMinutes(10));

      LOG.warn(
          "pi_reducer_rehydrated_from_projection zeebeKey={} instanceId={} environmentId={}",
          processInstanceKey,
          projection.getId(),
          environmentId);

      long position = record.position() == null ? 0L : record.position();

      return ProcessInstanceState.fromProjection(projection, position, occurredAt);
    }

    String processKey = record.value().path("bpmnProcessId").asText(null);
    if (processKey == null || processKey.isBlank()) {
      return null;
    }

    var definition = definitions.findByProcessKey(environmentId, processKey).orElse(null);
    if (definition == null) {
      LOG.debug(
          "pi_reducer_definition_not_found environmentId={} processKey={} zeebeKey={}",
          environmentId,
          processKey,
          processInstanceKey);
      return null;
    }

    return ProcessInstanceState.initial(
        processInstanceKey,
        environmentId,
        definition.processDefinitionId(),
        definition.latestVersion(),
        processKey,
        occurredAt);
  }

  private ProcessInstanceState applyBusinessKey(ProcessInstanceState state, JsonNode value) {
    String businessKey = value.path("businessKey").asText(null);
    if (businessKey == null || businessKey.isBlank()) {
      return state;
    }
    return state.withBusinessKey(businessKey);
  }

  private ProcessInstanceState applyProcessIntent(
      ProcessInstanceState state, String intent, Instant occurredAt, long position) {
    return switch (intent) {
      case INTENT_ELEMENT_COMPLETED -> state.withStatus(STATUS_COMPLETED, occurredAt, position);
      case INTENT_ELEMENT_TERMINATED -> state.withStatus(STATUS_TERMINATED, occurredAt, position);
      default -> state;
    };
  }

  private void publishRealtimeStatus(
      ProcessInstanceState previous, ProcessInstanceState current, Instant occurredAt) {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("status", current.status());
    if (current.endTime() != null) {
      payload.put("endTime", current.endTime().toString());
    }
    wsQueue.offer(
        new WsUpdate(
            previous.environmentId(),
            previous.id(),
            WsUpdate.WsEventType.INSTANCE_STATUS,
            Map.copyOf(payload),
            occurredAt));
  }

  private void logStateChange(
      long processInstanceKey,
      ProcessInstanceState previous,
      ProcessInstanceState current,
      String intent,
      long position) {
    if (!LOG.isDebugEnabled()) {
      return;
    }
    LOG.debug(
        "reducer_state_changed reducer=pi key={} oldStatus={} newStatus={} intent={} position={}",
        processInstanceKey,
        previous.status(),
        current.status(),
        intent,
        position);
  }

  private void publishLifecycleWebhook(
      ProcessInstanceState state, long position, Instant occurredAt) {
    String eventType = resolveLifecycleEventType(state.status());
    if (eventType == null) {
      return;
    }
    UUID sourceEventId = createLifecycleSourceEventId(state, eventType, position);
    Map<String, Object> eventData = buildLifecycleEventData(state, position, occurredAt);
    OutboundWebhookMessage message =
        new OutboundWebhookMessage(
            sourceEventId,
            state.environmentId(),
            eventType,
            WEBHOOK_SCHEMA_VERSION,
            state.id(),
            state.processDefinitionId(),
            null,
            state.id().toString(),
            eventData,
            occurredAt);
    try {
      outboundWebhookPublisher.publish(message);
    } catch (RuntimeException exception) {
      LOG.warn(
          "outbound_webhook_publish_failed event={} instanceId={} sourceEventId={} position={}"
              + " error={}",
          eventType,
          state.id(),
          sourceEventId,
          position,
          exception.getMessage());
    }
  }

  private String resolveLifecycleEventType(String status) {
    if (STATUS_COMPLETED.equals(status)) {
      return INSTANCE_COMPLETED_EVENT;
    }
    if (STATUS_TERMINATED.equals(status)) {
      return INSTANCE_TERMINATED_EVENT;
    }
    return null;
  }

  private UUID createLifecycleSourceEventId(
      ProcessInstanceState state, String eventType, long position) {
    String source =
        "process-instance"
            + "|"
            + state.environmentId()
            + "|"
            + state.id()
            + "|"
            + eventType
            + "|"
            + position;
    return UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8));
  }

  private Map<String, Object> buildLifecycleEventData(
      ProcessInstanceState state, long position, Instant occurredAt) {
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("instanceId", state.id());
    data.put("processDefinitionId", state.processDefinitionId());
    data.put("processKey", state.processKey());
    data.put("processVersion", state.processVersion());
    data.put("status", state.status());
    data.put("position", position);
    data.put("occurredAt", occurredAt.toString());
    if (state.endTime() != null) {
      data.put("endTime", state.endTime().toString());
    }
    return Map.copyOf(data);
  }

  private void reduceElement(
      PShardStateStore store,
      WriteBatch batch,
      ZeebeExportedRecord record,
      long processInstanceKey,
      String elementType,
      String intent,
      Instant occurredAt,
      long position) {
    if (SEQUENCE_FLOW_ELEMENT_TYPE.equals(elementType)) {
      return;
    }
    long elementInstanceKey = resolveElementInstanceKey(record);
    if (elementInstanceKey <= 0L) {
      return;
    }
    ProcessInstanceState processInstance =
        store
            .get(KeySpace.PROCESS_INSTANCE, processInstanceKey, ProcessInstanceState.class)
            .orElse(null);
    if (processInstance == null) {
      return;
    }
    Optional<ElementInstanceState> current =
        store.get(KeySpace.ELEMENT_INSTANCE, elementInstanceKey, ElementInstanceState.class);
    ElementInstanceState next =
        current.isEmpty()
            ? createInitialElementState(
                record,
                processInstance,
                processInstanceKey,
                elementInstanceKey,
                elementType,
                occurredAt,
                position)
            : applyElementIntent(current.get(), intent, occurredAt, position);
    if (current.isPresent() && next.equals(current.get())) {
      return;
    }
    store.put(KeySpace.ELEMENT_INSTANCE, elementInstanceKey, next, batch);
    publishElementRealtimeUpdate(processInstance, next, intent, occurredAt);
  }

  private long resolveElementInstanceKey(ZeebeExportedRecord record) {
    if (record.key() != null) {
      return record.key();
    }
    return record.value().path("elementInstanceKey").asLong();
  }

  private ElementInstanceState createInitialElementState(
      ZeebeExportedRecord record,
      ProcessInstanceState processInstance,
      long processInstanceKey,
      long elementInstanceKey,
      String elementType,
      Instant occurredAt,
      long position) {
    String elementId = record.value().path("elementId").asText("");
    String elementName =
        names.nameOf(
            processInstance.processDefinitionId(), processInstance.processVersion(), elementId);
    return ElementInstanceState.initial(
        elementInstanceKey,
        processInstanceKey,
        processInstance.id(),
        elementId,
        elementName,
        elementType,
        occurredAt,
        position);
  }

  private ElementInstanceState applyElementIntent(
      ElementInstanceState current, String intent, Instant occurredAt, long position) {
    String status =
        switch (intent) {
          case INTENT_ELEMENT_COMPLETED, INTENT_ELEMENT_COMPLETING -> STATUS_COMPLETED;
          case INTENT_ELEMENT_TERMINATED, INTENT_ELEMENT_TERMINATING -> STATUS_TERMINATED;
          default -> current.status();
        };
    return current.withStatus(status, occurredAt, position);
  }

  private void publishElementRealtimeUpdate(
      ProcessInstanceState processInstance,
      ElementInstanceState element,
      String intent,
      Instant occurredAt) {
    WsUpdate.WsEventType eventType = resolveElementRealtimeEventType(intent);
    if (eventType == null) {
      return;
    }
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("elementId", element.elementId());
    payload.put("elementType", element.elementType());
    payload.put("elementInstanceKey", element.elementInstanceKey());
    payload.put("state", element.status());
    payload.put("occurredAt", occurredAt.toString());
    if (element.elementName() != null) {
      payload.put("elementName", element.elementName());
    }
    wsQueue.offer(
        new WsUpdate(
            processInstance.environmentId(),
            processInstance.id(),
            eventType,
            Map.copyOf(payload),
            occurredAt));
  }

  private WsUpdate.WsEventType resolveElementRealtimeEventType(String intent) {
    return switch (intent) {
      case INTENT_ELEMENT_ACTIVATING, INTENT_ELEMENT_ACTIVATED ->
          WsUpdate.WsEventType.ELEMENT_ACTIVATED;
      case INTENT_ELEMENT_COMPLETING,
          INTENT_ELEMENT_COMPLETED,
          INTENT_ELEMENT_TERMINATING,
          INTENT_ELEMENT_TERMINATED ->
          WsUpdate.WsEventType.ELEMENT_COMPLETED;
      default -> null;
    };
  }

  private UUID readEnvironmentFromCache(long processInstanceKey) {
    String value = cache.get(ENV_CACHE_PREFIX + processInstanceKey, String.class).orElse(null);
    if (value == null || value.isBlank()) {
      return null;
    }
    try {
      return UUID.fromString(value.trim());
    } catch (IllegalArgumentException exception) {
      LOG.warn(
          "pi_reducer_invalid_environment_cache zeebeKey={} cachedValue={}",
          processInstanceKey,
          value);
      return null;
    }
  }
}
