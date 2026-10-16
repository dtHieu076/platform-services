package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportDeadLetterEntity;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DeadLetterPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.repository.ZeebeExportDeadLetterRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dead letter adapter ghi vào DB. Override {@link LogDeadLetterAdapter} cũ.
 *
 * <p>Sử dụng {@code REQUIRES_NEW} để đảm bảo dead letter được ghi kể cả khi transaction chính
 * rollback.
 */
@Component
@Primary
public class DatabaseDeadLetterAdapter implements DeadLetterPort {

  private static final Logger LOG = LoggerFactory.getLogger(DatabaseDeadLetterAdapter.class);
  private static final int MAX_BATCH_INSERT = 500;

  private final ZeebeExportDeadLetterRepository repository;
  private final ObjectMapper objectMapper;

  public DatabaseDeadLetterAdapter(
      ZeebeExportDeadLetterRepository repository, ObjectMapper objectMapper) {
    this.repository = repository;
    this.objectMapper = objectMapper;
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void record(ZeebeExportedRecord record, String reason, Throwable cause) {
    if (record == null) return;
    ZeebeExportDeadLetterEntity entity = toEntity(record, reason, cause);
    repository.save(entity);
    LOG.warn(
        "dead_letter_recorded walSequence={} valueType={} reason={}",
        record.walSequence(),
        record.valueType(),
        reason);
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void recordBatch(List<ZeebeExportedRecord> records, String reason, Throwable cause) {
    if (records == null || records.isEmpty()) return;

    try {
      List<ZeebeExportDeadLetterEntity> entities = new ArrayList<>(records.size());
      for (ZeebeExportedRecord r : records) {
        entities.add(toEntity(r, reason, cause));
        if (entities.size() >= MAX_BATCH_INSERT) {
          repository.saveAll(entities);
          entities.clear();
        }
      }
      if (!entities.isEmpty()) {
        repository.saveAll(entities);
      }
      LOG.warn(
          "dead_letter_batch_recorded count={} reason={} errorClass={}",
          records.size(),
          reason,
          cause == null ? null : cause.getClass().getSimpleName());
    } catch (RuntimeException dlqException) {
      // Không để lỗi dead-letter che mất exception gốc
      LOG.error(
          "dead_letter_write_failed count={} reason={} dlqError={} originalError={}",
          records.size(),
          reason,
          dlqException.getMessage(),
          cause == null ? null : cause.getClass().getSimpleName(),
          dlqException);
      throw new RuntimeException(
          "Failed to persist dead letter (original cause: "
              + (cause == null ? "unknown" : cause.getClass().getSimpleName())
              + ")",
          dlqException);
    }
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private ZeebeExportDeadLetterEntity toEntity(
      ZeebeExportedRecord record, String reason, Throwable cause) {

    Map<String, Object> payloadMap = serializePayload(record.value());

    return ZeebeExportDeadLetterEntity.create(
        record.walSequence(),
        record.valueType() == null ? "UNKNOWN" : record.valueType(),
        record.intent(),
        record.key(),
        record.processInstanceKey(),
        payloadMap,
        reason == null ? "unknown" : reason,
        cause == null ? null : cause.getClass().getName(),
        cause == null ? null : cause.getMessage());
  }

  private Map<String, Object> serializePayload(JsonNode node) {
    if (node == null || node.isMissingNode() || node.isNull()) {
      return Map.of();
    }
    try {
      return objectMapper.convertValue(
          node, new com.fasterxml.jackson.core.type.TypeReference<>() {});
    } catch (RuntimeException e) {
      return Map.of("raw", node.toString(), "error", e.getMessage());
    }
  }
}
