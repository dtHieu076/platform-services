package com.reportplatform.core.dashboard.infrastructure.stats;

import com.reportplatform.core.dashboard.application.port.out.JobStatsPort;
import com.reportplatform.core.dashboard.application.view.JobStatsView;

import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * §8.1 / CQRS BFF — Adapter impl {@link JobStatsPort}.
 *
 * <p><b>Trade-off có chủ đích:</b> Dashboard là read-only BFF. Adapter này truy vấn
 * TRỰC TIẾP bảng projection {@code report_job} bằng JdbcTemplate (count group by status),
 * thay vì gọi qua job.application ReadModel (vốn chưa có API count-by-status).
 *
 * <p>Đây là pattern CQRS chấp nhận được cho dashboard: đọc read-model/projection.
 * Ràng buộc: adapter CHỈ đọc (SELECT COUNT), KHÔNG mutate, KHÔNG import job.domain/
 * job.application. Nếu muốn siết chặt bounded context tuyệt đối → thêm method
 * {@code countByStatus} vào {@code job.application.port.out.ReportJobReadModel} và
 * inject nó vào đây (ghi TODO).
 */
public final class JobStatsAdapter implements JobStatsPort {

    private final JdbcTemplate jdbc;

    public JobStatsAdapter(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc);
    }

    @Override
    public JobStatsView countByStatus(UUID tenantId, Instant fromTime, Instant toTime) {
        StringBuilder sql = new StringBuilder(
                "SELECT status, COUNT(*) AS cnt FROM report_job WHERE submitted_at >= ? AND submitted_at < ?");
        List<Object> args = new ArrayList<>();
        args.add(Timestamp.from(fromTime));
        args.add(Timestamp.from(toTime));
        if (tenantId != null) {
            sql.append(" AND tenant_id = ?");
            args.add(tenantId);
        }
        sql.append(" GROUP BY status");

        Map<String, Long> counts = new HashMap<>();
        jdbc.query(sql.toString(), rs -> {
            counts.put(rs.getString("status"), rs.getLong("cnt"));
        }, args.toArray());

        long submitted = counts.getOrDefault("SUBMITTED", 0L);
        long resolving = counts.getOrDefault("RESOLVING_DATA", 0L);
        long rendering = counts.getOrDefault("RENDERING", 0L);
        long completed = counts.getOrDefault("COMPLETED", 0L);
        long failed = counts.getOrDefault("FAILED", 0L);
        long cancelled = counts.getOrDefault("CANCELLED", 0L);
        long deadLetter = counts.getOrDefault("DEAD_LETTER", 0L);
        long total = submitted + resolving + rendering + completed + failed + cancelled + deadLetter;

        return new JobStatsView(total, submitted, resolving, rendering,
                completed, failed, cancelled, deadLetter);
    }
}
