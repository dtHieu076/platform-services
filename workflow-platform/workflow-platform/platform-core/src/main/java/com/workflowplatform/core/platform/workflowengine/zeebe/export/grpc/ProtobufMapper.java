package com.workflowplatform.core.platform.workflowengine.zeebe.export.grpc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.request.IngestZeebeRecordBatchRequest;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Base64;
import org.springframework.stereotype.Component;

/**
 * Chuyển protobuf IngestBatch → request cho IngestZeebeRecordBatchService.
 *
 * <p>Payload được build thành JSON array khớp định dạng HTTP ingest path — cho phép tái sử dụng
 * pipeline parse hiện có mà không cần viết lại.
 */
@Component
public class ProtobufMapper {

  private final ObjectMapper objectMapper;

  public ProtobufMapper(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  public IngestZeebeRecordBatchRequest toIngestRequest(IngestBatch batch) {
    try {
      var arr = objectMapper.createArrayNode();
      for (ExportRecord r : batch.getRecordsList()) {
        ObjectNode obj;
        String json = r.getValueJson().toStringUtf8();
        if (json != null && !json.isBlank()) {
          var node = objectMapper.readTree(json);
          obj = node.isObject() ? (ObjectNode) node : objectMapper.createObjectNode();
        } else {
          obj = objectMapper.createObjectNode();
        }
        obj.put("key", r.getKey());
        obj.put("position", r.getPosition());
        obj.put("partitionId", r.getPartitionId());
        obj.put("recordType", r.getRecordType());
        obj.put("valueType", r.getValueType());
        obj.put("intent", r.getIntent());
        obj.put("timestamp", r.getTimestampMs());
        arr.add(obj);
      }

      String payload = objectMapper.writeValueAsString(arr);
      String signature =
          batch.getHmacSignature().isEmpty()
              ? null
              : Base64.getEncoder().encodeToString(batch.getHmacSignature().toByteArray());

      return new IngestZeebeRecordBatchRequest(payload, signature);

    } catch (IOException e) {
      throw new UncheckedIOException("Failed to map protobuf IngestBatch", e);
    }
  }
}
