package com.workflowplatform.core.platform.workflowengine.zeebe.export.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.request.IngestZeebeRecordBatchRequest;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response.ZeebeIngestReceiptResponse;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.QueuePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.SignaturePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.mapper.ZeebeExportMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.service.IngestZeebeRecordBatchService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class IngestZeebeRecordBatchServiceImpl implements IngestZeebeRecordBatchService {

  private static final Logger log = LoggerFactory.getLogger(IngestZeebeRecordBatchServiceImpl.class);
  private static final int SUMMARY_LOG_EVERY_N_BATCHES = 100;

  private final ObjectMapper objectMapper;
  private final SignaturePort signaturePort;
  private final QueuePort queuePort;

  private final AtomicLong totalBatches = new AtomicLong();
  private final AtomicLong totalInput = new AtomicLong();
  private final AtomicLong totalAccepted = new AtomicLong();
  private final AtomicLong totalDropped = new AtomicLong();

  public IngestZeebeRecordBatchServiceImpl(
      ObjectMapper objectMapper, SignaturePort signaturePort, QueuePort queuePort) {
    this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    this.signaturePort = Objects.requireNonNull(signaturePort, "signaturePort");
    this.queuePort = Objects.requireNonNull(queuePort, "queuePort");
  }

  @Override
  public ZeebeIngestReceiptResponse ingest(IngestZeebeRecordBatchRequest request) {
    Objects.requireNonNull(request, "request");

    long batchStartNanos = System.nanoTime();
    long batchSeq = totalBatches.incrementAndGet();

    // 1. Verify signature
    if (!signaturePort.verify(request.payload(), request.signature())) {
      log.warn(
          "ingest_rejected reason=invalid_signature batchSeq={} payloadBytes={}",
          batchSeq,
          byteLength(request.payload()));
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "ZEEBE_EXPORT_SIGNATURE_INVALID");
    }

    // 2. Parse payload → danh sách record
    List<ZeebeExportedRecord> allRecords = parseRecords(request.payload());
    int inputSize = allRecords.size();

    // 3. Filter valueType (gộp từ ZeebeValueTypeFilter)
    List<ZeebeExportedRecord> accepted = new ArrayList<>(inputSize);
    Map<String, Integer> droppedByType = new LinkedHashMap<>();

    for (ZeebeExportedRecord record : allRecords) {
      if (record.handled()) {
        accepted.add(record);
      } else {
        String key =
            (record.valueType() == null || record.valueType().isBlank())
                ? "NULL"
                : record.valueType();
        droppedByType.merge(key, 1, Integer::sum);
      }
    }

    int droppedCount = inputSize - accepted.size();
    totalInput.addAndGet(inputSize);
    totalAccepted.addAndGet(accepted.size());
    totalDropped.addAndGet(droppedCount);

    // 4. Enqueue
    queuePort.enqueue(accepted);
    int queueSizeAfter = queuePort.size();

    long elapsedMs = (System.nanoTime() - batchStartNanos) / 1_000_000L;

    // 5. Log
    if (log.isDebugEnabled()) {
      log.debug(
          "ingest_filter batchSeq={} input={} accepted={} dropped={} droppedByType={} elapsedMs={}"
              + " queueSize={}",
          batchSeq,
          inputSize,
          accepted.size(),
          droppedCount,
          droppedByType,
          elapsedMs,
          queueSizeAfter);
    }

    if (batchSeq % SUMMARY_LOG_EVERY_N_BATCHES == 0) {
      long in = totalInput.get();
      long out = totalAccepted.get();
      long drop = totalDropped.get();
      double dropRatioPct = in == 0 ? 0.0 : (100.0 * drop / in);
      log.info(
          "ingest_summary batches={} totalInput={} totalAccepted={} totalDropped={} dropRatioPct={}"
              + " queueSize={}",
          batchSeq,
          in,
          out,
          drop,
          String.format("%.2f", dropRatioPct),
          queueSizeAfter);
    }

    return new ZeebeIngestReceiptResponse(inputSize, accepted.size());
  }

  private List<ZeebeExportedRecord> parseRecords(String payload) {
    if (payload == null || payload.isBlank()) {
      throw new IllegalStateException("ZEEBE_INGEST_PAYLOAD_EMPTY");
    }
    final JsonNode root;
    try {
      root = objectMapper.readTree(payload);
    } catch (JsonProcessingException exception) {
      log.error(
          "ingest_parse_failed reason=malformed_json payloadBytes={}",
          byteLength(payload),
          exception);
      throw new IllegalStateException("ZEEBE_INGEST_PAYLOAD_MALFORMED", exception);
    }
    if (root == null || !root.isArray()) {
      throw new IllegalStateException("ZEEBE_INGEST_PAYLOAD_NOT_ARRAY");
    }
    List<ZeebeExportedRecord> records = new ArrayList<>(root.size());
    for (JsonNode node : root) {
      records.add(ZeebeExportMapper.toDomain(node));
    }
    return records;
  }

  private static int byteLength(String value) {
    return value == null ? 0 : value.length();
  }
}
