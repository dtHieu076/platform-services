package com.workflowplatform.core.processinstance.pipeline;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.realtime.WsCoalescingQueue;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.realtime.WsUpdate;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.KeySpace;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStore;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.Reducer;
import com.workflowplatform.core.processinstance.integration.adapter.BpmnElementNameResolver;
import com.workflowplatform.core.processinstance.integration.port.ProcessDefinitionLookupPort;
import com.workflowplatform.core.shared.port.CachePort;
import java.time.Instant;
import java.util.Map;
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

  private final CachePort cache;
  private final ProcessDefinitionLookupPort definitions;
  private final BpmnElementNameResolver names;
  private final WsCoalescingQueue wsQueue;

  @Override
  public String valueType() {
    return "PROCESS_INSTANCE";
  }

  @Override
  public void reduce(ZeebeExportedRecord record, PShardStateStore store, WriteBatch batch) {
    JsonNode v = record.value();
    if (v == null || v.isMissingNode()) return;

    long piKey = v.path("processInstanceKey").asLong();
    if (piKey <= 0L) return;

    String elementType = v.path("bpmnElementType").asText("");
    String intent = record.intent() == null ? "" : record.intent();
    Instant at = record.timestamp() == null ? Instant.now() : record.timestamp();
    long pos = record.position() == null ? 0L : record.position();

    if ("PROCESS".equals(elementType)) {
      reduceProcessLifecycle(store, batch, record, piKey, intent, at, pos);
      return;
    }

    reduceElement(store, batch, record, piKey, elementType, intent, at, pos);
  }

  private void reduceProcessLifecycle(
      PShardStateStore store,
      WriteBatch batch,
      ZeebeExportedRecord record,
      long piKey,
      String intent,
      Instant at,
      long pos) {

    Optional<ProcessInstanceState> existing =
        store.get(KeySpace.PROCESS_INSTANCE, piKey, ProcessInstanceState.class);

    boolean created = existing.isEmpty();

    ProcessInstanceState state;
    if (existing.isEmpty()) {
      // Lazy create — dùng env từ cache
      UUID envId = readEnvFromCache(piKey);
      if (envId == null) {
        LOG.debug("pi_reducer_env_cache_miss zeebeKey={}", piKey);
        return;
      }
      String processKey = record.value().path("bpmnProcessId").asText(null);
      if (processKey == null || processKey.isBlank()) return;

      var defOpt = definitions.findByProcessKey(envId, processKey);
      if (defOpt.isEmpty()) return;

      var def = defOpt.get();
      state =
          ProcessInstanceState.initial(
              piKey, envId, def.processDefinitionId(), def.latestVersion(), processKey, at);
    } else {
      state = existing.get();
    }

    // Business key nằm trong variable `businessKey` của PROCESS element.
    String businessKey = record.value().path("businessKey").asText(null);
    ProcessInstanceState withBk = businessKey != null ? state.withBusinessKey(businessKey) : state;

    ProcessInstanceState next =
        switch (intent) {
          case "ELEMENT_COMPLETED" -> withBk.withStatus("completed", at, pos);
          case "ELEMENT_TERMINATED" -> withBk.withStatus("terminated", at, pos);
          default -> withBk;
        };

    if (!next.equals(state)) {
      wsQueue.offer(
          new WsUpdate(
              state.environmentId(),
              state.id(),
              WsUpdate.WsEventType.INSTANCE_STATUS,
              Map.of(
                  "status",
                  next.status(),
                  "endTime",
                  next.endTime() == null ? "" : next.endTime().toString()),
              at));
      // M26 — state changed (audit trail)
      if (LOG.isDebugEnabled()) {
        LOG.debug(
            "reducer_state_changed reducer=pi key={} oldStatus={} newStatus={} intent={}"
                + " position={}",
            piKey,
            state.status(),
            next.status(),
            intent,
            pos);
      }
      writeState(store, batch, piKey, next);
    }

    if (created || !next.equals(state)) {
      store.put(KeySpace.PROCESS_INSTANCE, piKey, next, batch);
    }
  }

  private void reduceElement(
      PShardStateStore store,
      WriteBatch batch,
      ZeebeExportedRecord record,
      long piKey,
      String elementType,
      String intent,
      Instant at,
      long pos) {

    if ("SEQUENCE_FLOW".equals(elementType)) return;

    long elementKey =
        record.key() != null ? record.key() : record.value().path("elementInstanceKey").asLong();
    if (elementKey <= 0L) return;

    // Đảm bảo process instance state tồn tại
    ProcessInstanceState pi =
        store.get(KeySpace.PROCESS_INSTANCE, piKey, ProcessInstanceState.class).orElse(null);
    if (pi == null) return;

    Optional<ElementInstanceState> cur =
        store.get(KeySpace.ELEMENT_INSTANCE, elementKey, ElementInstanceState.class);

    ElementInstanceState next;
    if (cur.isEmpty()) {
      next =
          ElementInstanceState.initial(
              elementKey,
              piKey,
              pi.id(),
              record.value().path("elementId").asText(""),
              names.nameOf(
                  pi.processDefinitionId(),
                  pi.processVersion(),
                  record.value().path("elementId").asText("")),
              elementType,
              at,
              pos);
    } else {
      String status =
          switch (intent) {
            case "ELEMENT_COMPLETED", "ELEMENT_COMPLETING" -> "completed";
            case "ELEMENT_TERMINATED", "ELEMENT_TERMINATING" -> "terminated";
            default -> cur.get().status();
          };
      next = cur.get().withStatus(status, at, pos);
    }

    if (cur.isEmpty() || !next.equals(cur.get())) {
      store.put(KeySpace.ELEMENT_INSTANCE, elementKey, next, batch);
      // Push WS cho element event
      String wsEventType =
          switch (intent) {
            case "ELEMENT_ACTIVATING", "ELEMENT_ACTIVATED" -> "ELEMENT_ACTIVATED";
            case "ELEMENT_COMPLETING", "ELEMENT_COMPLETED" -> "ELEMENT_COMPLETED";
            case "ELEMENT_TERMINATING", "ELEMENT_TERMINATED" -> "ELEMENT_COMPLETED";
            default -> null;
          };

      if (wsEventType != null) {
        wsQueue.offer(
            new com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.realtime
                .WsUpdate(
                pi.environmentId(),
                pi.id(),
                "ELEMENT_ACTIVATED".equals(wsEventType)
                    ? com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline
                        .realtime.WsUpdate.WsEventType.ELEMENT_ACTIVATED
                    : com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline
                        .realtime.WsUpdate.WsEventType.ELEMENT_COMPLETED,
                Map.of(
                    "elementId", next.elementId(),
                    "elementName", next.elementName() == null ? "" : next.elementName(),
                    "elementType", next.elementType(),
                    "elementInstanceKey", next.elementInstanceKey(),
                    "state", next.status(),
                    "occurredAt", at.toString()),
                at));
      }
    }
  }

  private UUID readEnvFromCache(long piKey) {
    String s = cache.get(ENV_CACHE_PREFIX + piKey, String.class).orElse(null);
    if (s == null) return null;
    try {
      return UUID.fromString(s);
    } catch (IllegalArgumentException e) {
      return null;
    }
  }

  private void writeState(PShardStateStore store, WriteBatch batch, long key, Object state) {
    store.put(KeySpace.PROCESS_INSTANCE, key, state, batch);
  }
}
