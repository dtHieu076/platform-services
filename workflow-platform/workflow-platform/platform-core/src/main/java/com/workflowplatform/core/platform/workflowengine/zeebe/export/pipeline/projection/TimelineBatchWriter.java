package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Multi-row INSERT vào process_instance_timeline_events với ON CONFLICT DO NOTHING. Idempotent nhờ
 * natural key (process_instance_id, zeebe_position).
 *
 * <p>Column {@code environment_id} là NOT NULL trong DB — entry thiếu env sẽ bị skip (trả về trong
 * {@link WriteResult#skipped()}), caller KHÔNG được delete các entry này khỏi pending.
 */
@Component
@RequiredArgsConstructor
public class TimelineBatchWriter {

  private static final Logger LOG = LoggerFactory.getLogger(TimelineBatchWriter.class);
  private static final int MAX_ROWS_PER_STATEMENT = 500;
  private static final int COLUMNS_PER_ROW = 12;

  private final JdbcTemplate jdbc;
  private final ObjectMapper objectMapper;

  /**
   * Kết quả 1 lần writeBatch:
   *
   * <ul>
   *   <li>{@code written} — entry đã được xử lý xong (insert hoặc conflict DO NOTHING). An toàn để
   *       xoá khỏi pending.
   *   <li>{@code skipped} — entry bị bỏ qua vì thiếu environmentId hoặc parse JSON lỗi. Caller phải
   *       GIỮ LẠI trong pending (hoặc đẩy sang dead-letter), không được xoá.
   * </ul>
   */
  public record WriteResult(
      List<TimelinePendingEntry> written, List<TimelinePendingEntry> skipped) {
    public static WriteResult empty() {
      return new WriteResult(List.of(), List.of());
    }
  }

  public WriteResult writeBatch(List<TimelinePendingEntry> entries) {
    if (entries == null || entries.isEmpty()) return WriteResult.empty();

    List<TimelinePendingEntry> written = new ArrayList<>(entries.size());
    List<TimelinePendingEntry> skipped = new ArrayList<>();
    int from = 0;
    while (from < entries.size()) {
      int to = Math.min(from + MAX_ROWS_PER_STATEMENT, entries.size());
      writeChunk(entries.subList(from, to), written, skipped);
      from = to;
    }
    return new WriteResult(written, skipped);
  }

  private void writeChunk(
      List<TimelinePendingEntry> chunk,
      List<TimelinePendingEntry> writtenOut,
      List<TimelinePendingEntry> skippedOut) {

    List<TimelineRow> rows = new ArrayList<>(chunk.size());
    List<TimelinePendingEntry> rowEntries = new ArrayList<>(chunk.size());

    for (TimelinePendingEntry entry : chunk) {
      try {
        JsonNode node = objectMapper.readTree(entry.payloadJson());
        TimelineRow row = TimelineRow.from(node, entry);

        // FIX: environment_id là NOT NULL trong DB. Entry thiếu env KHÔNG được
        // đẩy vào statement (nếu không cả batch fail). Skip + trả lại cho caller.
        if (row.environmentId() == null) {
          skippedOut.add(entry);
          continue;
        }
        rows.add(row);
        rowEntries.add(entry);
      } catch (Exception e) {
        skippedOut.add(entry);
      }
    }

    if (rows.isEmpty()) return;

    StringBuilder sql =
        new StringBuilder(
            "INSERT INTO process_instance_timeline_events ("
                + "id, process_instance_id, environment_id, occurred_at, zeebe_position, "
                + "event_type, source, element_id, element_instance_key, job_key, topic_name, "
                + "error_code, error_message, metadata"
                + ") VALUES ");
    for (int i = 0; i < rows.size(); i++) {
      if (i > 0) sql.append(",");
      sql.append("(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb))");
    }
    sql.append(
        " ON CONFLICT (process_instance_id, zeebe_position) WHERE zeebe_position IS NOT NULL"
            + " DO NOTHING");

    List<Object> params = new ArrayList<>(rows.size() * 14);
    for (TimelineRow r : rows) {
      params.add(r.id);
      params.add(r.processInstanceId);
      params.add(r.environmentId);
      params.add(r.occurredAt);
      params.add(r.zeebePosition);
      params.add(r.eventType);
      params.add(r.source);
      params.add(r.elementId);
      params.add(r.elementInstanceKey);
      params.add(r.jobKey);
      params.add(r.topicName);
      params.add(r.errorCode);
      params.add(r.errorMessage);
      params.add(r.metadataJson);
    }

    jdbc.update(sql.toString(), params.toArray());
    writtenOut.addAll(rowEntries);
  }

  private record TimelineRow(
      UUID id,
      UUID processInstanceId,
      UUID environmentId,
      Timestamp occurredAt,
      Long zeebePosition,
      String eventType,
      String source,
      String elementId,
      Long elementInstanceKey,
      Long jobKey,
      String topicName,
      String errorCode,
      String errorMessage,
      String metadataJson) {

    static TimelineRow from(JsonNode n, TimelinePendingEntry entry) {
      UUID piId = UUID.fromString(n.path("processInstanceId").asText());

      // FIX: parse environmentId từ payload. Producer (chỗ tạo TimelinePendingEntry)
      // PHẢI ghi field "environmentId" vào payload JSON. Nếu không, entry sẽ bị
      // skip ở writeChunk và không bao giờ ghi được vào DB.
      UUID envId = null;
      if (n.hasNonNull("environmentId")) {
        String raw = n.path("environmentId").asText();
        if (!raw.isBlank()) {
          try {
            envId = UUID.fromString(raw);
          } catch (IllegalArgumentException ex) {
            LOG.warn("timeline_env_parse_failed piId={} value={}", piId, raw);
          }
        }
      }

      Instant occurred =
          n.hasNonNull("occurredAt") ? Instant.parse(n.path("occurredAt").asText()) : Instant.now();

      return new TimelineRow(
          UUID.randomUUID(),
          piId,
          envId,
          Timestamp.from(occurred),
          n.hasNonNull("zeebePosition") ? n.path("zeebePosition").asLong() : null,
          n.path("eventType").asText(),
          n.path("source").asText("ZEEBE_EXPORT"),
          n.hasNonNull("elementId") ? n.path("elementId").asText() : null,
          n.hasNonNull("elementInstanceKey") ? n.path("elementInstanceKey").asLong() : null,
          n.hasNonNull("jobKey") ? n.path("jobKey").asLong() : null,
          n.hasNonNull("topicName") ? n.path("topicName").asText() : null,
          n.hasNonNull("errorCode") ? n.path("errorCode").asText() : null,
          n.hasNonNull("errorMessage") ? n.path("errorMessage").asText() : null,
          n.hasNonNull("metadata") ? n.path("metadata").toString() : "{}");
    }
  }
}
