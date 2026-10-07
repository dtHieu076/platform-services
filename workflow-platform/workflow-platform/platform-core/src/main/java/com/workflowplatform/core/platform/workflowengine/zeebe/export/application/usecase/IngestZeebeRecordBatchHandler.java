package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.usecase;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.command.IngestZeebeRecordBatchCommand;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.mapper.ZeebeExportedRecordMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.in.IngestZeebeRecordBatchUseCase;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportQueuePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportSignaturePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.view.ZeebeIngestReceiptView;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.policy.ZeebeExportSignaturePolicy;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject.ZeebeValueTypeFilter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler xử lý batch record từ Zeebe exporter.
 *
 * <p>Trách nhiệm:
 *
 * <ol>
 *   <li>Verify chữ ký HMAC của batch;
 *   <li>Parse JSON array thành danh sách {@link ZeebeExportedRecord};
 *   <li>Filter valueType không cần thiết (giảm ~80% traffic);
 *   <li>Đẩy các record hợp lệ vào queue.
 * </ol>
 *
 * <p>Logging:
 *
 * <ul>
 *   <li>{@code ingest_filter} (DEBUG) — mỗi batch, đo filter ratio;
 *   <li>{@code ingest_summary} (INFO) — mỗi 100 batch, đo hiệu quả tích lũy.
 * </ul>
 */
public final class IngestZeebeRecordBatchHandler implements IngestZeebeRecordBatchUseCase {

  private static final Logger log = LoggerFactory.getLogger(IngestZeebeRecordBatchHandler.class);

  /** Log summary mỗi N batch để không spam log. */
  private static final int SUMMARY_LOG_EVERY_N_BATCHES = 100;

  private final ObjectMapper objectMapper;
  private final ZeebeExportSignaturePort signaturePort;
  private final ZeebeExportSignaturePolicy signaturePolicy;
  private final ZeebeExportedRecordMapper recordMapper;
  private final ZeebeExportQueuePort queuePort;

  private final AtomicLong totalBatches = new AtomicLong();
  private final AtomicLong totalInput = new AtomicLong();
  private final AtomicLong totalAccepted = new AtomicLong();
  private final AtomicLong totalDropped = new AtomicLong();

  public IngestZeebeRecordBatchHandler(
      ObjectMapper objectMapper,
      ZeebeExportSignaturePort signaturePort,
      ZeebeExportSignaturePolicy signaturePolicy,
      ZeebeExportedRecordMapper recordMapper,
      ZeebeExportQueuePort queuePort) {
    this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    this.signaturePort = Objects.requireNonNull(signaturePort, "signaturePort");
    this.signaturePolicy = Objects.requireNonNull(signaturePolicy, "signaturePolicy");
    this.recordMapper = Objects.requireNonNull(recordMapper, "recordMapper");
    this.queuePort = Objects.requireNonNull(queuePort, "queuePort");
  }

  @Override
  public ZeebeIngestReceiptView execute(IngestZeebeRecordBatchCommand command) {
    Objects.requireNonNull(command, "command");

    long batchStartNanos = System.nanoTime();
    long batchSeq = totalBatches.incrementAndGet();

    // ── BƯỚC 1: Verify chữ ký HMAC ──
    boolean signatureValid = signaturePort.verify(command.payload(), command.signature());
    if (!signatureValid) {
      log.warn(
          "ingest_rejected reason=invalid_signature batchSeq={} payloadBytes={}",
          batchSeq,
          byteLength(command.payload()));
      signaturePolicy.requireValid(false); // throws IllegalArgumentException
    }

    // ── BƯỚC 2: Parse payload → danh sách ZeebeExportedRecord ──
    List<ZeebeExportedRecord> allRecords = parseRecords(command.payload());
    int inputSize = allRecords.size();

    // ── BƯỚC 3: FILTER valueType — thay đổi chính ──
    List<ZeebeExportedRecord> accepted = new ArrayList<>(inputSize);
    Map<String, Integer> droppedByType = new LinkedHashMap<>();

    for (ZeebeExportedRecord record : allRecords) {
      String valueType = record.valueType() == null ? null : record.valueType().value();

      if (ZeebeValueTypeFilter.isHandled(valueType)) {
        accepted.add(record);
      } else {
        String key = (valueType == null || valueType.isBlank()) ? "NULL" : valueType;
        droppedByType.merge(key, 1, Integer::sum);
      }
    }

    int droppedCount = inputSize - accepted.size();

    // Cập nhật counter tích lũy
    totalInput.addAndGet(inputSize);
    totalAccepted.addAndGet(accepted.size());
    totalDropped.addAndGet(droppedCount);

    // ── BƯỚC 4: Enqueue các record hợp lệ ──
    queuePort.enqueue(accepted);
    int queueSizeAfter = queuePort.size();

    long elapsedMs = (System.nanoTime() - batchStartNanos) / 1_000_000L;

    // ── BƯỚC 5: Logging ──

    // Log chi tiết từng batch (DEBUG)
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

    // Log summary định kỳ (INFO) — dùng để đánh giá hiệu quả filter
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

    // ── BƯỚC 6: Trả receipt ──
    // acceptedCount = số record nhận từ Zeebe (sau verify signature)
    // queuedCount   = số record thực sự vào queue (sau filter)
    return new ZeebeIngestReceiptView(inputSize, accepted.size());
  }

  /**
   * Parse payload JSON array thành danh sách domain record.
   *
   * <p>Payload từ Zeebe exporter là một JSON array, mỗi phần tử là một record node.
   */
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
      records.add(recordMapper.toDomain(node));
    }
    return records;
  }

  private static int byteLength(String value) {
    return value == null ? 0 : value.length();
  }
}
