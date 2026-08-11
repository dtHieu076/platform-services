package com.reportplatform.core.job.infrastructure.readmodel;

import com.reportplatform.core.job.application.port.out.JobUsageReadModel;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.util.Objects;
import java.util.UUID;

/**
 * §9.2 READ side. "job đang chạy" = non-terminal (SUBMITTED, RESOLVING_DATA, RENDERING).
 * #1: pinnedConsumers = distinct consumer có explicit_version_pin = true.
 * #3: đếm job theo template_checksum (1 template version).
 * #2: field-usage từ report_job_field_usage (used=resolved true; declared=tổng).
 */
public final class JobUsageReadModelAdapter implements JobUsageReadModel {

    private static final String RUNNING = "'SUBMITTED','RESOLVING_DATA','RENDERING'";

    private static final String SQL_VERSION = """
            SELECT COUNT(*) AS total,
                   COUNT(DISTINCT consumer_id) AS consumers,
                   COUNT(DISTINCT consumer_id) FILTER (WHERE explicit_version_pin = true) AS pinned,
                   COUNT(*) FILTER (WHERE status IN (%s)) AS running,
                   MAX(submitted_at) AS last_at
              FROM report_job WHERE version_id = ?
            """.formatted(RUNNING);

    private static final String SQL_TEMPLATE_CHECKSUM = """
            SELECT COUNT(*) AS total,
                   COUNT(*) FILTER (WHERE status IN (%s)) AS running,
                   MAX(submitted_at) AS last_at
              FROM report_job WHERE template_checksum = ?
            """.formatted(RUNNING);

    // #2 PA C: used = resolved true; declared = tổng record của (version, field).
    private static final String SQL_FIELD = """
            SELECT COUNT(*) FILTER (WHERE resolved = true) AS used,
                   COUNT(*) AS declared,
                   MAX(recorded_at) FILTER (WHERE resolved = true) AS last_used
              FROM report_job_field_usage
             WHERE version_id = ? AND field_name = ?
            """;

    private final JdbcTemplate jdbc;
    public JobUsageReadModelAdapter(JdbcTemplate jdbc) { this.jdbc = Objects.requireNonNull(jdbc); }

    @Override
    public VersionUsage usageByDefinitionVersion(UUID versionId) {
        return jdbc.query(SQL_VERSION, rs -> {
            if (!rs.next()) return new VersionUsage(0, 0, 0, 0, null);
            Timestamp last = rs.getTimestamp("last_at");
            return new VersionUsage(
                    rs.getLong("total"),
                    rs.getLong("consumers"),
                    rs.getLong("pinned"),
                    rs.getLong("running"),
                    last == null ? null : last.toInstant());
        }, versionId);
    }

    @Override
    public TemplateVersionUsage usageByTemplateChecksum(String templateChecksum) {
        return jdbc.query(SQL_TEMPLATE_CHECKSUM, rs -> {
            if (!rs.next()) return new TemplateVersionUsage(0, 0, null);
            Timestamp last = rs.getTimestamp("last_at");
            return new TemplateVersionUsage(
                    rs.getLong("total"),
                    rs.getLong("running"),
                    last == null ? null : last.toInstant());
        }, templateChecksum);
    }

    @Override
    public FieldUsage fieldUsage(UUID versionId, String fieldName) {
        return jdbc.query(SQL_FIELD, rs -> {
            if (!rs.next()) return new FieldUsage(0, 0, null);
            Timestamp lastUsed = rs.getTimestamp("last_used");
            return new FieldUsage(
                    rs.getLong("used"),
                    rs.getLong("declared"),
                    lastUsed == null ? null : lastUsed.toInstant());
        }, versionId, fieldName);
    }
}
