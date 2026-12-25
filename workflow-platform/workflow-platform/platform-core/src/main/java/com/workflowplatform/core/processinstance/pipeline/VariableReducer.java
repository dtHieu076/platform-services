package com.workflowplatform.core.processinstance.pipeline;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.realtime.WsCoalescingQueue;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.realtime.WsUpdate;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.KeySpace;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStore;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.Reducer;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.Instant;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.rocksdb.WriteBatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class VariableReducer implements Reducer {

  private static final Logger LOG = LoggerFactory.getLogger(VariableReducer.class);

  private final ObjectMapper objectMapper;
  private final WsCoalescingQueue wsQueue;
  private final ProcessInstanceRepository processInstances;

  @Override
  public String valueType() {
    return "VARIABLE";
  }

  @Override
  public void reduce(ZeebeExportedRecord record, PShardStateStore store, WriteBatch batch) {
    JsonNode v = record.value();
    if (v == null || v.isMissingNode()) return;

    long piKey = v.path("processInstanceKey").asLong();
    String name = v.path("name").asText(null);
    if (piKey <= 0L || name == null || name.isBlank()) return;

    long scopeKey = v.path("scopeKey").asLong();
    long pos = record.position() == null ? 0L : record.position();
    Instant at = record.timestamp() == null ? Instant.now() : record.timestamp();

    ProcessInstanceState pi =
        store.get(KeySpace.PROCESS_INSTANCE, piKey, ProcessInstanceState.class).orElse(null);

    if (pi == null) {
      ProcessInstanceEntity projection =
          processInstances.findByZeebeProcessInstanceKey(piKey).orElse(null);

      if (projection != null) {
        // Khôi phục trạng thái gốc từ PostgreSQL khi RocksDB chưa có.
        pi = ProcessInstanceState.fromProjection(projection, pos, at);

        // Ghi vào cùng WriteBatch với VariableState để bảo đảm tính nhất quán.
        store.put(KeySpace.PROCESS_INSTANCE, piKey, pi, batch);

        LOG.warn(
            "variable_reducer_rehydrated_process_instance piKey={} instanceId={} name={}",
            piKey,
            projection.getId(),
            name);
      }
    }

    if (pi == null) {
      throw new IllegalStateException(
          "VARIABLE_REQUIRES_PI_STATE piKey="
              + piKey
              + " name="
              + name
              + " — không tìm thấy Process Instance trong RocksDB và PostgreSQL");
    }

    Map<String, Object> parsed = parseValue(v.path("value"));
    VariableState next = VariableState.initial(name, scopeKey, piKey, pi.id(), parsed, at, pos);

    // Composite key: [piKey][name] — cho phép scan variable theo instance
    byte[] key = compositeKey(piKey, name);
    store.putRaw(KeySpace.VARIABLE, key, next, batch);

    wsQueue.offer(
        new WsUpdate(
            pi.environmentId(),
            pi.id(),
            WsUpdate.WsEventType.VARIABLE_UPDATED,
            Map.of(
                "variableName",
                name,
                "value",
                parsed,
                "scopeElementInstanceKey",
                scopeKey <= 0L ? 0L : scopeKey,
                "occurredAt",
                at.toString()),
            at));
  }

  private Map<String, Object> parseValue(JsonNode raw) {
    if (raw == null || raw.isMissingNode() || raw.isNull()) return Map.of();
    String text = raw.isTextual() ? raw.asText() : raw.toString();
    try {
      JsonNode parsed = objectMapper.readTree(text);
      if (parsed.isObject()) return objectMapper.convertValue(parsed, new TypeReference<>() {});
      Object c = objectMapper.convertValue(parsed, Object.class);
      return Map.of("value", c);
    } catch (Exception e) {
      return Map.of("raw", text);
    }
  }

  private static byte[] compositeKey(long piKey, String name) {
    byte[] nameBytes = name.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    ByteBuffer buf = ByteBuffer.allocate(8 + nameBytes.length).order(ByteOrder.BIG_ENDIAN);
    buf.putLong(piKey).put(nameBytes);
    return buf.array();
  }
}
