package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DeadLetterPort;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@Primary
public class DatabaseDeadLetterAdapter implements DeadLetterPort {

  private static final Logger LOG = LoggerFactory.getLogger(DatabaseDeadLetterAdapter.class);
  private static final int MAX_CHUNK_SIZE = 500;

  private static final String INSERT_SQL =
      """
      INSERT INTO zeebe_export_dead_letters
        (id, wal_sequence, value_type, intent, record_key, process_instance_key,
         payload, reason, error_class, error_message, failed_at, retry_count)
      VALUES (?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?, ?, ?, ?, ?)
      ON CONFLICT (id) DO NOTHING
      """;

  private final JdbcTemplate jdbc;
  private final ObjectMapper objectMapper;

  public DatabaseDeadLetterAdapter(JdbcTemplate jdbc, ObjectMapper objectMapper) {
    this.jdbc = jdbc;
    this.objectMapper = objectMapper;
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void record(ZeebeExportedRecord record, String reason, Throwable cause) {
    if (record == null) return;
    recordBatch(List.of(record), reason, cause);
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void recordBatch(List<ZeebeExportedRecord> records, String reason, Throwable cause) {
    if (records == null || records.isEmpty()) return;

    final String errorClass = cause == null ? null : cause.getClass().getName();
    final String errorMessage = truncate(cause == null ? null : cause.getMessage(), 8000);
    final Instant failedAt = Instant.now();
    final String effectiveReason = reason == null ? "unknown" : reason;

    try {
      int from = 0;
      while (from < records.size()) {
        int to = Math.min(from + MAX_CHUNK_SIZE, records.size());
        final List<ZeebeExportedRecord> chunk = records.subList(from, to);

        jdbc.batchUpdate(
            INSERT_SQL,
            new BatchPreparedStatementSetter() {
              @Override
              public void setValues(PreparedStatement ps, int i) throws SQLException {
                ZeebeExportedRecord r = chunk.get(i);
                ps.setObject(1, UUID.randomUUID());
                ps.setLong(2, r.walSequence());
                ps.setString(3, r.valueType() == null ? "UNKNOWN" : r.valueType());
                ps.setString(4, r.intent());
                if (r.key() == null) ps.setNull(5, Types.BIGINT);
                else ps.setLong(5, r.key());
                if (r.processInstanceKey() == null) ps.setNull(6, Types.BIGINT);
                else ps.setLong(6, r.processInstanceKey());
                ps.setString(7, serializePayload(r.value()));
                ps.setString(8, effectiveReason);
                ps.setString(9, errorClass);
                ps.setString(10, errorMessage);
                ps.setTimestamp(11, java.sql.Timestamp.from(failedAt));
                ps.setInt(12, 0);
              }

              @Override
              public int getBatchSize() {
                return chunk.size();
              }
            });

        from = to;
      }

      LOG.warn(
          "dead_letter_batch_recorded count={} reason={} errorClass={}",
          records.size(),
          effectiveReason,
          errorClass);
    } catch (RuntimeException e) {
      LOG.error(
          "dead_letter_write_failed count={} reason={} error={}",
          records.size(),
          effectiveReason,
          e.getMessage(),
          e);
      throw new RuntimeException(
          "Failed to persist dead letter batch (count=" + records.size() + ")", e);
    }
  }

  private String serializePayload(JsonNode node) {
    if (node == null || node.isMissingNode() || node.isNull()) return "{}";
    try {
      return objectMapper.writeValueAsString(node);
    } catch (JsonProcessingException e) {
      return "{\"serialization_error\":\"" + escapeJson(e.getMessage()) + "\"}";
    }
  }

  private static String escapeJson(String s) {
    return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
  }

  private static String truncate(String v, int max) {
    if (v == null) return null;
    return v.length() > max ? v.substring(0, max) : v;
  }
}
