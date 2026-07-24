package com.reportplatform.core.job.infrastructure.readmodel;

import com.reportplatform.core.job.application.port.out.ReportJobReadModel;
import com.reportplatform.core.job.application.query.ListDeadLettersQuery;
import com.reportplatform.core.job.application.query.ListJobsQuery;
import com.reportplatform.core.job.application.view.DeadLetterView;
import com.reportplatform.core.job.application.view.JobStatusView;
import com.reportplatform.core.job.application.view.JobSummaryView;
import com.reportplatform.core.job.application.view.PageView;
import com.reportplatform.core.job.application.view.StatusHistoryView;
import com.reportplatform.core.job.domain.model.JobChannel;
import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.JobStatus;
import com.reportplatform.core.job.domain.model.OutputFormat;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * §9.2 — READ side: JdbcTemplate + SQL tay. Trả về View DTO.
 */
public final class ReportJobReadModelAdapter implements ReportJobReadModel {

    private static final String SELECT_JOB = """
            SELECT id, tenant_id, consumer_id, definition_id, correlation_id, output_format,
                   channel, status, last_failure_reason, max_retry_attempts,
                   submitted_at, completed_at
              FROM report_job WHERE id = ?
            """;

    private static final String SELECT_HISTORY = """
            SELECT from_status, to_status, note, changed_at
              FROM report_job_status_history WHERE job_id = ? ORDER BY order_index ASC
            """;

    private static final String COUNT_RETRY = """
            SELECT COUNT(*) FROM report_job_retry_attempt WHERE job_id = ?
            """;

    private static final String COUNT_JOBS_BASE = "SELECT COUNT(*) FROM report_job WHERE 1=1 ";
    private static final String SELECT_JOBS_BASE = """
            SELECT id, tenant_id, consumer_id, definition_id, correlation_id,
                   channel, status, submitted_at, completed_at
              FROM report_job WHERE 1=1
            """;

    private static final String COUNT_DLQ_BASE = "SELECT COUNT(*) FROM report_job_dead_letter WHERE 1=1 ";
    private static final String SELECT_DLQ_BASE = """
            SELECT id, job_id, tenant_id, last_failure_reason, total_attempts, resolved, dead_lettered_at
              FROM report_job_dead_letter WHERE 1=1
            """;

    private final JdbcTemplate jdbc;

    public ReportJobReadModelAdapter(JdbcTemplate jdbc) { this.jdbc = Objects.requireNonNull(jdbc); }

    @Override
    public Optional<JobStatusView> findStatus(JobId jobId) {
        List<JobShell> shells = jdbc.query(SELECT_JOB, JOB_SHELL_MAPPER, jobId.value());
        if (shells.isEmpty()) return Optional.empty();
        JobShell s = shells.get(0);

        List<StatusHistoryView> history = jdbc.query(SELECT_HISTORY, HISTORY_MAPPER, jobId.value());
        int attemptsUsed = Optional.ofNullable(
                jdbc.queryForObject(COUNT_RETRY, Integer.class, jobId.value())).orElse(0);

        return Optional.of(new JobStatusView(
                s.id, s.tenantId, s.consumerId, s.definitionId, s.correlationId,
                OutputFormat.valueOf(s.outputFormat), JobChannel.valueOf(s.channel),
                JobStatus.valueOf(s.status), s.lastFailureReason,
                attemptsUsed, s.maxRetryAttempts,
                history, s.submittedAt, s.completedAt
        ));
    }

    @Override
    public PageView<JobSummaryView> searchJobs(ListJobsQuery q) {
        StringBuilder w = new StringBuilder();
        List<Object> args = new ArrayList<>();
        if (q.tenantId() != null) { w.append(" AND tenant_id = ?"); args.add(q.tenantId()); }
        if (q.consumerId() != null) { w.append(" AND consumer_id = ?"); args.add(q.consumerId()); }
        if (q.definitionId() != null) { w.append(" AND definition_id = ?"); args.add(q.definitionId()); }
        if (q.status() != null) { w.append(" AND status = ?"); args.add(q.status().name()); }
        if (q.fromTime() != null) { w.append(" AND submitted_at >= ?"); args.add(Timestamp.from(q.fromTime())); }
        if (q.toTime() != null) { w.append(" AND submitted_at < ?"); args.add(Timestamp.from(q.toTime())); }

        long total = Optional.ofNullable(
                jdbc.queryForObject(COUNT_JOBS_BASE + w, Long.class, args.toArray())).orElse(0L);

        String pageSql = SELECT_JOBS_BASE + w + " ORDER BY submitted_at DESC LIMIT ? OFFSET ?";
        args.add(q.pageSize()); args.add((long) q.page() * q.pageSize());
        List<JobSummaryView> items = jdbc.query(pageSql, JOB_SUMMARY_MAPPER, args.toArray());
        return PageView.of(items, q.page(), q.pageSize(), total);
    }

    @Override
    public PageView<DeadLetterView> searchDeadLetters(ListDeadLettersQuery q) {
        StringBuilder w = new StringBuilder();
        List<Object> args = new ArrayList<>();
        if (q.tenantId() != null) { w.append(" AND tenant_id = ?"); args.add(q.tenantId()); }
        if (q.resolved() != null) { w.append(" AND resolved = ?"); args.add(q.resolved()); }

        long total = Optional.ofNullable(
                jdbc.queryForObject(COUNT_DLQ_BASE + w, Long.class, args.toArray())).orElse(0L);

        String pageSql = SELECT_DLQ_BASE + w + " ORDER BY dead_lettered_at DESC LIMIT ? OFFSET ?";
        args.add(q.pageSize()); args.add((long) q.page() * q.pageSize());
        List<DeadLetterView> items = jdbc.query(pageSql, DLQ_MAPPER, args.toArray());
        return PageView.of(items, q.page(), q.pageSize(), total);
    }

    // ---- Row mappers -------------------------------------------------------

    private record JobShell(UUID id, UUID tenantId, UUID consumerId, UUID definitionId,
                            String correlationId, String outputFormat, String channel,
                            String status, String lastFailureReason, int maxRetryAttempts,
                            Instant submittedAt, Instant completedAt) {}

    private static Instant toInstant(Timestamp ts) { return ts == null ? null : ts.toInstant(); }

    private static final RowMapper<JobShell> JOB_SHELL_MAPPER = (rs, i) -> new JobShell(
            rs.getObject("id", UUID.class),
            rs.getObject("tenant_id", UUID.class),
            rs.getObject("consumer_id", UUID.class),
            rs.getObject("definition_id", UUID.class),
            rs.getString("correlation_id"),
            rs.getString("output_format"),
            rs.getString("channel"),
            rs.getString("status"),
            rs.getString("last_failure_reason"),
            rs.getInt("max_retry_attempts"),
            rs.getTimestamp("submitted_at").toInstant(),
            toInstant(rs.getTimestamp("completed_at"))
    );

    private static final RowMapper<StatusHistoryView> HISTORY_MAPPER = (rs, i) -> new StatusHistoryView(
            rs.getString("from_status") == null ? null : JobStatus.valueOf(rs.getString("from_status")),
            JobStatus.valueOf(rs.getString("to_status")),
            rs.getString("note"),
            rs.getTimestamp("changed_at").toInstant()
    );

    private static final RowMapper<JobSummaryView> JOB_SUMMARY_MAPPER = (rs, i) -> new JobSummaryView(
            rs.getObject("id", UUID.class),
            rs.getObject("tenant_id", UUID.class),
            rs.getObject("consumer_id", UUID.class),
            rs.getObject("definition_id", UUID.class),
            rs.getString("correlation_id"),
            JobChannel.valueOf(rs.getString("channel")),
            JobStatus.valueOf(rs.getString("status")),
            rs.getTimestamp("submitted_at").toInstant(),
            toInstant(rs.getTimestamp("completed_at"))
    );

    private static final RowMapper<DeadLetterView> DLQ_MAPPER = (rs, i) -> new DeadLetterView(
            rs.getObject("id", UUID.class),
            rs.getObject("job_id", UUID.class),
            rs.getObject("tenant_id", UUID.class),
            rs.getString("last_failure_reason"),
            rs.getInt("total_attempts"),
            rs.getBoolean("resolved"),
            rs.getTimestamp("dead_lettered_at").toInstant()
    );
}
