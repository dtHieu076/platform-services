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

@Component
@RequiredArgsConstructor
public class TimelineBatchWriter {

    private static final Logger LOG = LoggerFactory.getLogger(TimelineBatchWriter.class);

    /** PostgreSQL giới hạn 65,535 parameter / prepared statement — dùng 65,000 cho an toàn. */
    private static final int PG_PARAM_LIMIT = 65_000;

    /** Số cột thực tế của INSERT (khớp SQL bên dưới). */
    private static final int COLUMNS_PER_ROW = 14;

    /** Cận trên mềm — không muốn statement quá dài dù chưa vượt PG_PARAM_LIMIT. */
    private static final int SOFT_ROW_LIMIT = 500;

    /** Min(soft limit, hard limit do param) — tự động co nếu COLUMNS_PER_ROW tăng. */
    private static final int MAX_ROWS_PER_STATEMENT = Math.min(SOFT_ROW_LIMIT, PG_PARAM_LIMIT / COLUMNS_PER_ROW);

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public record WriteResult(
            List<TimelinePendingEntry> written, List<TimelinePendingEntry> skipped) {
        public static WriteResult empty() {
            return new WriteResult(List.of(), List.of());
        }
    }

    public WriteResult writeBatch(List<TimelinePendingEntry> entries) {
        if (entries == null || entries.isEmpty())
            return WriteResult.empty();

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

        if (rows.isEmpty())
            return;

        StringBuilder sql = new StringBuilder(
                "INSERT INTO process_instance_timeline_events ("
                        + "id, process_instance_id, environment_id, occurred_at, zeebe_position, "
                        + "event_type, source, element_id, element_instance_key, job_key, topic_name, "
                        + "error_code, error_message, metadata"
                        + ") VALUES ");
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0)
                sql.append(",");
            sql.append("(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb))");
        }
        sql.append(
                " ON CONFLICT (process_instance_id, zeebe_position) WHERE zeebe_position IS NOT NULL"
                        + " DO NOTHING");

        List<Object> params = new ArrayList<>(rows.size() * COLUMNS_PER_ROW);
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

            Instant occurred = n.hasNonNull("occurredAt") ? Instant.parse(n.path("occurredAt").asText())
                    : Instant.now();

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